package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The army tent: 56 blocks of cloth around a room of 4 by 4 that stays ordinary free space. A block knows its own cell and
 * the side of the door, which is enough to find all the others, so nothing else is stored. Losing one block folds the whole
 * tent. Only the anchor drops the item, which makes it exactly one. The cloth lets no light through, so the room is as dark
 * as a cave. The anchor also draws the whole tent, see client/TentRenderer.
 */
public final class Tent extends Block implements EntityBlock {
    /** A cell seen with the door towards +z. The middle of the floor is the corner shared by the cells -1 and 0. */
    public record Cell(int x, int y, int z) {
        public BlockPos at(BlockPos middle, Direction facing) {
            return switch (facing) {
                case WEST -> middle.offset(-z - 1, y, x);
                case NORTH -> middle.offset(-x - 1, y, -z - 1);
                case EAST -> middle.offset(z, y, -x - 1);
                default -> middle.offset(x, y, z);
            };
        }

        /** Whether this piece changes with the door: the front below the roof and the roof edge that holds the roll. */
        boolean door() {
            return x >= -2 && x < 2 && z == (y < 2 ? 2 : 1);
        }

        /** Whether this piece is the way in. */
        boolean doorway() {
            return (x == -1 || x == 0) && y < 2 && z == 2;
        }
    }

    /** The cells of cloth, numbered as in PART, and the free cells inside. */
    public static final List<Cell> CELLS, ROOM;

    static {
        List<Cell> cells = new ArrayList<>(), room = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int z = -3; z < 3; z++) {
                for (int x = -3; x < 3; x++) {
                    boolean inside = x >= -2 && x < 2 && z >= -2 && z < 2;
                    // The roof only covers the room. Beside it the walls have already closed in.
                    if (y < 2) (inside ? room : cells).add(new Cell(x, y, z));
                    else if (inside) cells.add(new Cell(x, y, z));
                }
            }
        }
        CELLS = List.copyOf(cells);
        ROOM = List.copyOf(room);
    }

    /** On the ground in the doorway. */
    static final Cell ANCHOR = new Cell(0, 0, 2);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, CELLS.size() - 1);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    static final int REMOVE = UPDATE_ALL | UPDATE_SUPPRESS_DROPS;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(T2Brownie.MOD_ID);
    static final DeferredBlock<Tent> BLOCK = BLOCKS.registerBlock("tent", Tent::new,
        Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.WOOL).strength(.8F).noOcclusion().forceSolidOn()
            .isValidSpawn(Blocks::never).pushReaction(PushReaction.BLOCK));
    static final DeferredItem<Item> ITEM = T2Brownie.ITEMS.register("tent",
        () -> new TentItem(BLOCK.get(), new Item.Properties().stacksTo(1)));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, T2Brownie.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Entity>> ENTITY = ENTITIES.register("tent",
        () -> BlockEntityType.Builder.of(Entity::new, BLOCK.get()).build(null));

    /** Stands at the anchor so that something draws the tent. The furniture is in the world, so there is nothing to save. */
    public static final class Entity extends BlockEntity {
        /** Sets up the furniture that came with the tent. Only waiting while the tent is being pitched. */
        private Runnable furnish;

        Entity(BlockPos pos, BlockState state) {
            super(ENTITY.get(), pos, state);
        }

        public BlockPos middle() {
            return Tent.middle(getBlockPos(), getBlockState());
        }

        private void furnish() {
            Runnable waiting = furnish;
            furnish = null;
            if (waiting != null) waiting.run();
        }
    }

    private final VoxelShape[] shapes = new VoxelShape[CELLS.size() * 8];

    private Tent(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(OPEN, false));
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        TentPack.register(bus);
        NeoForge.EVENT_BUS.addListener(Tent::keepMonstersOut);
    }

    // Nothing may appear in the dark room of a tent that was left alone. Walking in through the open door stays possible.
    private static void keepMonstersOut(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && covers(event.getLevel(), BlockPos.containing(event.getX(), event.getY(), event.getZ()))) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /** Whether this position is in the room of a tent. */
    static boolean covers(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos.above()).getBlock() instanceof Tent || level.getBlockState(pos.above(2)).getBlock() instanceof Tent;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return cell(state).equals(ANCHOR) ? new Entity(pos, state) : null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(OPEN) && cell(state).doorway() ? 0 : 15;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, OPEN);
    }

    public static Cell cell(BlockState state) {
        return CELLS.get(state.getValue(PART));
    }

    private static BlockPos middle(BlockPos pos, BlockState state) {
        return pos.subtract(cell(state).at(BlockPos.ZERO, state.getValue(FACING)));
    }

    /** Whether the given piece of this very tent is still standing. */
    private boolean stands(BlockGetter level, BlockPos middle, Direction facing, Cell cell) {
        BlockState state = level.getBlockState(cell.at(middle, facing));
        return state.is(this) && state.getValue(FACING) == facing && cell(state).equals(cell);
    }

    void pitch(Level level, BlockPos middle, Direction facing, Runnable furnish) {
        // Grass inside would grow through the floor.
        for (Cell cell : ROOM) level.setBlock(cell.at(middle, facing), Blocks.AIR.defaultBlockState(), UPDATE_ALL);
        for (int i = 0; i < CELLS.size(); i++) {
            level.setBlock(CELLS.get(i).at(middle, facing), defaultBlockState().setValue(FACING, facing).setValue(PART, i), UPDATE_ALL);
        }
        if (level.getBlockEntity(ANCHOR.at(middle, facing)) instanceof Entity tent) {
            tent.furnish = furnish;
            // While an item is used, another mod may still take the blocks back. See onPlace.
            if (!level.captureBlockSnapshots) tent.furnish();
        }
    }

    // NeoForge calls this once the placement is final. Furniture set up any earlier would stay behind when it is cancelled.
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        if (level.getBlockEntity(pos) instanceof Entity tent) tent.furnish();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Cell cell = cell(state);
        BlockPos middle = middle(pos, state);
        Direction facing = state.getValue(FACING);
        // The other walls take the furniture, from inside and with empty hands. Anything held is placed as usual.
        boolean inside = ROOM.stream().anyMatch(free -> free.at(middle, facing).equals(player.blockPosition()));
        if (!cell.door() && (cell.y == 2 || !inside || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (!cell.door()) {
                if (player.mayBuild()) TentFitting.fit(server, player, middle, facing);
            } else if (player.isSecondaryUseActive()) {
                fold(server, middle, facing, (ServerPlayer) player);
            } else {
                turn(server, middle, facing, !state.getValue(OPEN));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void turn(ServerLevel level, BlockPos middle, Direction facing, boolean open) {
        for (Cell cell : CELLS) {
            BlockPos pos = cell.at(middle, facing);
            if (cell.door() && stands(level, middle, facing, cell)) {
                level.setBlock(pos, level.getBlockState(pos).setValue(OPEN, open), UPDATE_ALL);
            }
        }
        level.playSound(null, ANCHOR.at(middle, facing), open ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.WOOL_PLACE,
            SoundSource.BLOCKS, 1, .9F);
    }

    private void fold(ServerLevel level, BlockPos middle, Direction facing, ServerPlayer player) {
        if (!player.mayBuild() || !stands(level, middle, facing, ANCHOR)) return;
        AABB room = AABB.encapsulatingFullBlocks(ROOM.getFirst().at(middle, facing), ROOM.getLast().at(middle, facing));
        if (!level.getEntitiesOfClass(LivingEntity.class, room, someone -> !someone.isSpectator() && !(someone instanceof ArmorStand)).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.lao_t2_brownie.tent_occupied"), true);
            return;
        }
        // The furniture goes along. Everything is checked and written down before the first block is touched.
        var furniture = TentFitting.standing(level, middle, facing);
        Component problem = TentFitting.unready(level, furniture, middle, facing);
        ItemStack kit = problem != null ? ItemStack.EMPTY
            : TentPack.kit(furniture.stream().map(fitting -> fitting.pack(level, middle, facing)).toList(), level.registryAccess()).orElse(ItemStack.EMPTY);
        if (kit.isEmpty()) {
            player.displayClientMessage(problem != null ? problem : Component.translatable("message.lao_t2_brownie.tent_unpackable"), true);
            return;
        }
        boolean home = player.getRespawnPosition() != null;
        furniture.forEach(fitting -> fitting.take(level, middle, facing));
        home &= player.getRespawnPosition() == null;
        BlockPos anchor = ANCHOR.at(middle, facing);
        level.setBlock(anchor, Blocks.AIR.defaultBlockState(), REMOVE);
        level.playSound(null, anchor, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1, .8F);
        // Someone who loses the respawn point reads in the chat that the camp is packed up. Both lines would cover each other.
        if (!furniture.isEmpty() && !home) player.displayClientMessage(Component.translatable("message.lao_t2_brownie.tent_packed", TentFitting.labels(furniture)), true);
        // Like a bucket, a creative player does not collect more of them. A full inventory leaves it at the player's feet.
        if (!player.hasInfiniteMaterials() || !player.getInventory().contains(kit)) player.getInventory().placeItemBackInInventory(kit);
        if (!furniture.isEmpty()) saveBag(level.getServer());
    }

    // The game writes the ground within seconds but what players carry only every five minutes. A crash in between would take the
    // whole camp. In single player the bag is part of the world file, so that needs the same save as those every five minutes.
    private static void saveBag(MinecraftServer server) {
        if (server.isSingleplayer()) server.saveEverything(true, false, false);
        else server.getPlayerList().saveAll();
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos middle = middle(pos, state);
        if (!level.isClientSide && player.isCreative() && stands(level, middle, state.getValue(FACING), ANCHOR)) {
            level.setBlock(ANCHOR.at(middle, state.getValue(FACING)), Blocks.AIR.defaultBlockState(), REMOVE);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        // NeoForge takes a cancelled placement back block by block. That is not a loss.
        if (next.is(this) || level.isClientSide || level.restoringBlockSnapshots) return;
        BlockPos middle = middle(pos, state);
        Direction facing = state.getValue(FACING);
        for (Cell cell : CELLS) {
            if (!stands(level, middle, facing, cell)) continue;
            if (cell.equals(ANCHOR)) level.destroyBlock(cell.at(middle, facing), true);
            else level.setBlock(cell.at(middle, facing), Blocks.AIR.defaultBlockState(), REMOVE);
        }
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return shape(state).isEmpty();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }

    private VoxelShape shape(BlockState state) {
        int key = (state.getValue(PART) * 4 + state.getValue(FACING).get2DDataValue()) * 2 + (state.getValue(OPEN) ? 1 : 0);
        if (shapes[key] == null) shapes[key] = shape(cell(state), state.getValue(FACING), state.getValue(OPEN));
        return shapes[key];
    }

    /** Walls of full blocks towards the room, cut off at the cloth outside, and a stepped roof. In blocks around the middle of the floor. */
    private static VoxelShape shape(Cell cell, Direction facing, boolean open) {
        VoxelShape shape = Shapes.empty();
        if (cell.y == 2) {
            for (double x = cell.x; x < cell.x + 1; x += .5) {
                for (double z = cell.z; z < cell.z + 1; z += .5) {
                    double edge = Math.max(Math.abs(x + .25), Math.abs(z + .25));
                    double low = edge > 1.5 ? 2 : edge > 1 ? 2.3 : edge > .5 ? 2.6 : 2.8, high = edge > 1.5 ? 2.3 : edge > 1 ? 2.62 : edge > .5 ? 2.85 : 2.97;
                    shape = Shapes.or(shape, cut(cell, facing, x, low, z, x + .5, high, z + .5));
                }
            }
            return shape.optimize();
        }
        double in = 2, out = cell.y == 0 ? 2.92 : 2.6, gap = cell.y == 0 ? 1.2 : 1;
        int y = cell.y;
        shape = Shapes.or(cut(cell, facing, -out, y, -out, -in, y + 1, out), cut(cell, facing, in, y, -out, out, y + 1, out),
            cut(cell, facing, -out, y, -out, out, y + 1, -in));
        if (open) shape = Shapes.or(shape, cut(cell, facing, -out, y, in, -gap, y + 1, out), cut(cell, facing, gap, y, in, out, y + 1, out));
        else shape = Shapes.or(shape, cut(cell, facing, -out, y, in, out, y + 1, out));
        return shape.optimize();
    }

    /** The part of a box that lies in this cell, turned with the tent. */
    private static VoxelShape cut(Cell cell, Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        double a = Math.max(0, x0 - cell.x), b = Math.min(1, x1 - cell.x), c = Math.max(0, z0 - cell.z), d = Math.min(1, z1 - cell.z);
        if (b - a < 1e-6 || d - c < 1e-6) return Shapes.empty();
        y0 -= cell.y;
        y1 -= cell.y;
        return switch (facing) {
            case WEST -> Shapes.box(1 - d, y0, a, 1 - c, y1, b);
            case NORTH -> Shapes.box(1 - b, y0, 1 - d, 1 - a, y1, 1 - c);
            case EAST -> Shapes.box(c, y0, 1 - b, d, y1, 1 - a);
            default -> Shapes.box(a, y0, c, b, y1, d);
        };
    }
}
