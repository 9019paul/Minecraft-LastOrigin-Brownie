package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The furniture with a fixed place in the tent. A piece counts as fitted while it really stands in its place, so there is
 * no second record that could disagree with the world.
 */
enum TentFitting {
    LAMP(() -> Items.LANTERN, new Tent.Cell(-2, 0, -2)),
    /** Foot first, as the item places it. The head is under the lamp. */
    BAG(SleepingBag.ITEM, new Tent.Cell(-2, 0, 0), new Tent.Cell(-2, 0, -1)),
    CHEST(() -> Items.CHEST, new Tent.Cell(1, 0, -2)),
    TABLE(() -> Items.CRAFTING_TABLE, new Tent.Cell(1, 0, -1)),
    FURNACE(() -> Items.FURNACE, new Tent.Cell(1, 0, 0)),
    /** An entity, two blocks high. */
    STAND(() -> Items.ARMOR_STAND, new Tent.Cell(1, 0, 1), new Tent.Cell(1, 1, 1));

    private final Supplier<? extends Item> item;
    private final List<Tent.Cell> cells;

    TentFitting(Supplier<? extends Item> item, Tent.Cell... cells) {
        this.item = item;
        this.cells = List.of(cells);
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
            case STAND -> !level.getEntitiesOfClass(ArmorStand.class, new AABB(place), stand -> stand.blockPosition().equals(place)).isEmpty();
            case BAG -> {
                BlockState head = level.getBlockState(cells.getLast().at(middle, facing));
                yield state.is(SleepingBag.BLOCK) && state.getValue(BedBlock.PART) == BedPart.FOOT
                    && head.is(SleepingBag.BLOCK) && head.getValue(BedBlock.PART) == BedPart.HEAD;
            }
            default -> state.is(((BlockItem) item.get()).getBlock());
        };
    }

    /** What goes on the first cell. Everything on the right looks at the passage. */
    private BlockState state(Direction facing) {
        BlockState state = ((BlockItem) item.get()).getBlock().defaultBlockState();
        return switch (this) {
            case BAG -> state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getOpposite());
            case CHEST, FURNACE -> state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getClockWise());
            default -> state;
        };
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
        BlockPos place = cells.getFirst().at(middle, facing);
        boolean free;
        if (this == STAND) {
            AABB box = EntityType.ARMOR_STAND.getDimensions().makeBoundingBox(place.getBottomCenter());
            free = level.noCollision(null, box) && level.getEntities(null, box).isEmpty();
        } else {
            free = cells.stream().allMatch(cell -> level.isUnobstructed(state(facing), cell.at(middle, facing), CollisionContext.of(player)));
        }
        return free ? null : Component.translatable("message.lao_t2_brownie.tent_fit_someone", label());
    }

    private void place(ServerLevel level, Player player, ItemStack stack, BlockPos middle, Direction facing) {
        BlockPos pos = cells.getFirst().at(middle, facing);
        if (this == STAND) {
            var stand = EntityType.ARMOR_STAND.create(level, EntityType.createDefaultStackConfig(level, stack, player), pos, MobSpawnType.SPAWN_EGG, true, true);
            if (stand == null) return;
            // Turned from its corner towards the middle of the room.
            stand.moveTo(stand.getX(), stand.getY(), stand.getZ(), facing.toYRot() + 135, 0);
            level.addFreshEntityWithPassengers(stand);
            level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, .75F, .8F);
            stand.gameEvent(GameEvent.ENTITY_PLACE, player);
        } else {
            BlockState state = state(facing);
            level.setBlock(pos, state, Block.UPDATE_ALL);
            // A name or other data of the item stays with the block, as when it is placed by hand.
            BlockItem.updateCustomBlockEntityTag(level, player, pos, stack);
            var entity = level.getBlockEntity(pos);
            if (entity != null) {
                entity.applyComponentsFromItemStack(stack);
                entity.setChanged();
            }
            state.getBlock().setPlacedBy(level, pos, state, player, stack);
            var sound = state.getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
        }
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
                fitting.place(level, player, stack, middle, facing);
                stack.consume(1, player);
                break;
            }
        }
        missing.removeAll(carried);
        tell(player, missing.isEmpty() ? Component.translatable("message.lao_t2_brownie.tent_fitted", labels(carried))
            : Component.translatable("message.lao_t2_brownie.tent_fitted_partly", labels(carried), labels(missing)));
    }

    private static void tell(Player player, Component message) {
        player.displayClientMessage(message, true);
    }
}
