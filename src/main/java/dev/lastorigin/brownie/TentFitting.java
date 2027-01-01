package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Clearable;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The furniture with a fixed place in the tent. A piece counts as fitted while it really stands in its place, so there is
 * no second record that could disagree with the world. A folded tent keeps its pieces as in TentPack.
 */
enum TentFitting implements StringRepresentable {
    LAMP(() -> Items.LANTERN, 0, new Tent.Cell(-2, 0, -2)),
    /** Foot first, as the item places it. The head is under the lamp. */
    BAG(SleepingBag.ITEM, 180, new Tent.Cell(-2, 0, 0), new Tent.Cell(-2, 0, -1)),
    /** Everything on the right looks at the passage. */
    CHEST(() -> Items.CHEST, 90, new Tent.Cell(1, 0, -2)),
    TABLE(() -> Items.CRAFTING_TABLE, 0, new Tent.Cell(1, 0, -1)),
    FURNACE(() -> Items.FURNACE, 90, new Tent.Cell(1, 0, 0)),
    /** An entity, two blocks high. Turned from its corner towards the middle of the room. */
    STAND(() -> Items.ARMOR_STAND, 135, new Tent.Cell(1, 0, 1), new Tent.Cell(1, 1, 1));

    /** What the stand wears, in the order of its record. */
    private static final List<EquipmentSlot> WORN = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
    /** The state of a furnace besides its items. */
    private static final List<String> FIRE = List.of("BurnTime", "CookTime", "CookTimeTotal");

    private final Supplier<? extends Item> item;
    /** Degrees clockwise from the side of the door. */
    private final float turn;
    private final List<Tent.Cell> cells;

    TentFitting(Supplier<? extends Item> item, float turn, Tent.Cell... cells) {
        this.item = item;
        this.turn = turn;
        this.cells = List.of(cells);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    Component label() {
        return item.get().getDescription();
    }

    static Component labels(List<TentFitting> fittings) {
        return ComponentUtils.formatList(fittings, TentFitting::label);
    }

    static List<TentFitting> standing(ServerLevel level, BlockPos middle, Direction facing) {
        return List.of(values()).stream().filter(fitting -> fitting.stands(level, middle, facing)).toList();
    }

    private boolean stands(ServerLevel level, BlockPos middle, Direction facing) {
        BlockPos place = cells.getFirst().at(middle, facing);
        BlockState state = level.getBlockState(place);
        return switch (this) {
            case STAND -> stand(level, middle, facing) != null;
            // Both halves of the same bag, not of two that lie across the places.
            case BAG -> half(state, BedPart.FOOT, facing) && half(level.getBlockState(cells.getLast().at(middle, facing)), BedPart.HEAD, facing);
            default -> state.is(((BlockItem) item.get()).getBlock());
        };
    }

    private static boolean half(BlockState state, BedPart part, Direction facing) {
        return state.is(SleepingBag.BLOCK) && state.getValue(BedBlock.PART) == part && state.getValue(BedBlock.FACING) == facing.getOpposite();
    }

    /** Whether this is the place of the crafting table in a standing tent. The roof is right above it. */
    static boolean isWorkbench(Level level, BlockPos pos) {
        BlockState roof = level.getBlockState(pos.above(2));
        return roof.getBlock() instanceof Tent && TABLE.cells.getFirst().at(Tent.middle(pos.above(2), roof), roof.getValue(Tent.FACING)).equals(pos);
    }

    private ArmorStand stand(ServerLevel level, BlockPos middle, Direction facing) {
        BlockPos place = cells.getFirst().at(middle, facing);
        return level.getEntitiesOfClass(ArmorStand.class, new AABB(place), stand -> stand.blockPosition().equals(place)).stream().findFirst().orElse(null);
    }

    /** What goes on the first cell. */
    private BlockState state(Direction facing, float turn) {
        return ((BlockItem) item.get()).getBlock().defaultBlockState()
            .trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.fromYRot(facing.toYRot() + turn));
    }

    /** Whether nobody is in the way of this piece. */
    boolean free(Level level, Player player, BlockPos middle, Direction facing) {
        if (this != STAND) return cells.stream().allMatch(cell -> level.isUnobstructed(state(facing, turn), cell.at(middle, facing), CollisionContext.of(player)));
        AABB box = EntityType.ARMOR_STAND.getDimensions().makeBoundingBox(cells.getFirst().at(middle, facing).getBottomCenter());
        return level.noCollision(null, box) && level.getEntities(null, box).isEmpty();
    }

    /** Why this piece cannot go to its place, or null. */
    private Component obstacle(ServerLevel level, Player player, BlockPos middle, Direction facing) {
        for (Tent.Cell cell : cells) {
            BlockPos pos = cell.at(middle, facing);
            BlockState there = level.getBlockState(pos);
            if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
                return Component.translatable("message.lao_t2_brownie.tent_fit_blocked", there.getBlock().getName(), pos.toShortString());
            }
        }
        return free(level, player, middle, facing) ? null : Component.translatable("message.lao_t2_brownie.tent_fit_someone", label());
    }

    /** Puts this piece in its place like the item by hand. Returns whether it stands there now. */
    private boolean place(ServerLevel level, Player player, ItemStack stack, BlockPos middle, Direction facing, float turn) {
        BlockPos pos = cells.getFirst().at(middle, facing);
        if (this == STAND) {
            var stand = EntityType.ARMOR_STAND.create(level, EntityType.createDefaultStackConfig(level, stack, player), pos, MobSpawnType.SPAWN_EGG, true, true);
            if (stand == null) return false;
            stand.moveTo(stand.getX(), stand.getY(), stand.getZ(), facing.toYRot() + turn, 0);
            var worn = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            for (int i = 0; i < Math.min(worn.getSlots(), WORN.size()); i++) stand.setItemSlot(WORN.get(i), worn.getStackInSlot(i));
            if (!level.addFreshEntity(stand)) return false;
            level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, .75F, .8F);
            stand.gameEvent(GameEvent.ENTITY_PLACE, player);
        } else {
            // The game only corrects the light of a furnace when its fire starts or ends.
            boolean lit = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag().getInt(FIRE.getFirst()) > 0;
            BlockState state = state(facing, turn).trySetValue(BlockStateProperties.LIT, lit);
            if (!level.setBlock(pos, state, Block.UPDATE_ALL)) return false;
            // A name or other data of the item stays with the block, as when it is placed by hand.
            BlockItem.updateCustomBlockEntityTag(level, player, pos, stack);
            var entity = level.getBlockEntity(pos);
            if (entity != null) {
                entity.applyComponentsFromItemStack(stack);
                // Read once more with the fuel in it, which gives the flame on the screen its size.
                if (lit) entity.loadCustomOnly(entity.saveCustomOnly(level.registryAccess()), level.registryAccess());
                entity.setChanged();
            }
            state.getBlock().setPlacedBy(level, pos, state, player, stack);
            var sound = state.getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
        }
        return true;
    }

    /** Puts every missing piece the player carries into its place, or none at all. */
    static void fit(ServerLevel level, Player player, BlockPos middle, Direction facing) {
        List<TentFitting> missing = new ArrayList<>(List.of(values()));
        missing.removeAll(standing(level, middle, facing));
        if (missing.isEmpty()) {
            tell(player, Component.translatable("message.lao_t2_brownie.tent_fit_full"));
            return;
        }
        List<TentFitting> carried = missing.stream().filter(fitting -> player.getInventory().contains(stack -> stack.is(fitting.item.get()))).toList();
        if (carried.isEmpty()) {
            tell(player, Component.translatable("message.lao_t2_brownie.tent_fit_none", labels(missing)));
            return;
        }
        for (TentFitting fitting : carried) {
            Component obstacle = fitting.obstacle(level, player, middle, facing);
            if (obstacle != null) {
                tell(player, obstacle);
                return;
            }
        }
        for (TentFitting fitting : carried) {
            for (ItemStack stack : player.getInventory().items) {
                if (!stack.is(fitting.item.get())) continue;
                if (fitting.place(level, player, stack, middle, facing, fitting.turn)) stack.consume(1, player);
                break;
            }
        }
        missing.removeAll(carried);
        tell(player, missing.isEmpty() ? Component.translatable("message.lao_t2_brownie.tent_fitted", labels(carried))
            : Component.translatable("message.lao_t2_brownie.tent_fitted_partly", labels(carried), labels(missing)));
    }

    /** Whether a folded piece can stand like this. Anything else is not a record of this tent. */
    boolean accepts(TentPack.Piece piece) {
        int slots = switch (this) {
            case CHEST -> 27;
            case FURNACE -> 3;
            case STAND -> WORN.size();
            default -> 0;
        };
        return piece.cell().equals(cells.getFirst()) && piece.item().is(item.get())
            && piece.item().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() <= slots && switch (this) {
            case STAND -> piece.turn() >= 0 && piece.turn() < 360;
            case CHEST, FURNACE -> piece.turn() == 0 || piece.turn() == 90 || piece.turn() == 180 || piece.turn() == 270;
            default -> piece.turn() == turn;
        };
    }

    /** Why these pieces cannot be folded yet, or null. */
    static Component unready(ServerLevel level, List<TentFitting> fittings, BlockPos middle, Direction facing) {
        List<TentFitting> used = fittings.stream().filter(fitting -> fitting.used(level, middle, facing)).toList();
        if (!used.isEmpty()) return Component.translatable("message.lao_t2_brownie.tent_used", labels(used));
        List<TentFitting> nested = fittings.stream().filter(fitting -> fitting.contents(level, middle, facing).stream().anyMatch(TentFitting::holds)).toList();
        return nested.isEmpty() ? null : Component.translatable("message.lao_t2_brownie.tent_nested", labels(nested));
    }

    /** Whether somebody has it open. What lies on a crafting table goes back to its user anyway. */
    private boolean used(ServerLevel level, BlockPos middle, Direction facing) {
        return level.getBlockEntity(cells.getFirst().at(middle, facing)) instanceof Container container && level.players().stream()
            .flatMap(player -> player.containerMenu.slots.stream())
            .anyMatch(slot -> slot.container == container || slot.container instanceof CompoundContainer both && both.contains(container));
    }

    /** Whether this item carries others itself. Tents in tents would grow without end, as shulker boxes in shulker boxes. */
    private static boolean holds(ItemStack stack) {
        return stack.is(Tent.ITEM) || stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().findAny().isPresent()
            || stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).itemCopyStream().anyMatch(TentFitting::holds);
    }

    /** The items in this piece, slot by slot. */
    private List<ItemStack> contents(ServerLevel level, BlockPos middle, Direction facing) {
        if (this == STAND) return WORN.stream().map(stand(level, middle, facing)::getItemBySlot).toList();
        return level.getBlockEntity(cells.getFirst().at(middle, facing)) instanceof Container container
            ? IntStream.range(0, container.getContainerSize()).mapToObj(container::getItem).toList() : List.of();
    }

    /** A standing piece as it goes into the folded tent. Nothing is changed yet. */
    TentPack.Piece pack(ServerLevel level, BlockPos middle, Direction facing) {
        ItemStack stack = new ItemStack(item.get());
        List<ItemStack> contents = contents(level, middle, facing);
        boolean empty = contents.stream().allMatch(ItemStack::isEmpty);
        float yaw = facing.toYRot() + turn;
        if (this == STAND) {
            ArmorStand stand = stand(level, middle, facing);
            stack.set(DataComponents.CUSTOM_NAME, stand.getCustomName());
            yaw = stand.getYRot();
        } else {
            BlockPos pos = cells.getFirst().at(middle, facing);
            var entity = level.getBlockEntity(pos);
            if (entity != null) stack.applyComponents(entity.collectComponents());
            if (this == FURNACE && entity != null) {
                CompoundTag all = entity.saveCustomOnly(level.registryAccess()), fire = new CompoundTag();
                for (String key : FIRE) fire.putInt(key, all.getInt(key));
                // The total time belongs to whatever lies in it: without it a furnace never finishes.
                if (fire.getInt(FIRE.getFirst()) > 0 || !empty) BlockItem.setBlockEntityData(stack, entity.getType(), fire);
            }
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        }
        if (!empty) stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        return new TentPack.Piece(this, cells.getFirst(), Mth.positiveModulo(yaw - facing.toYRot(), 360), stack);
    }

    /** Takes a packed piece away without dropping it. */
    void take(ServerLevel level, BlockPos middle, Direction facing) {
        if (this == STAND) {
            stand(level, middle, facing).discard();
            return;
        }
        if (this == BAG) SleepingBag.clearSpawn(level, cells.getLast().at(middle, facing), Component.translatable("message.lao_t2_brownie.spawn_packed"));
        // The content is in the record now. A block that is taken away with content would drop it.
        Clearable.tryClear(level.getBlockEntity(cells.getFirst().at(middle, facing)));
        // The head of the bag first: the foot follows it and never drops anything.
        for (Tent.Cell cell : cells.reversed()) level.setBlock(cell.at(middle, facing), Blocks.AIR.defaultBlockState(), Tent.REMOVE);
    }

    /** A folded piece as separate ordinary items: itself and what was in it. */
    static Stream<ItemStack> loose(TentPack.Piece piece) {
        ItemStack plain = new ItemStack(piece.item().getItem());
        plain.set(DataComponents.CUSTOM_NAME, piece.item().get(DataComponents.CUSTOM_NAME));
        return Stream.concat(Stream.of(plain), piece.item().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream());
    }

    /** Sets up what came with the tent. A piece that is refused goes to the player instead. */
    static void unpack(ServerLevel level, Player player, List<TentPack.Piece> pieces, BlockPos middle, Direction facing) {
        for (TentPack.Piece piece : pieces) {
            if (!piece.fitting().place(level, player, piece.item(), middle, facing, piece.turn())) loose(piece).forEach(player.getInventory()::placeItemBackInInventory);
        }
        tell(player, Component.translatable("message.lao_t2_brownie.tent_fitted", labels(pieces.stream().map(TentPack.Piece::fitting).toList())));
    }

    private static void tell(Player player, Component message) {
        player.displayClientMessage(message, true);
    }
}
