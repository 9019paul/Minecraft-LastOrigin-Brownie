package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TentTests {
    // The corner in the middle of the floor. The tent covers 1 to 6 either way.
    private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

    private static ServerPlayer camper(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tent.ITEM.get()));
        return player;
    }

    /** Stands three blocks outside the door that faces the given way, looking at the tent. */
    private static void stand(GameTestHelper helper, ServerPlayer player, Direction door) {
        Vec3 out = Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)).add(-.5, 0, -.5).relative(door, 4);
        player.moveTo(out.x, out.y, out.z, door.getOpposite().toYRot(), 0);
    }

    /** Clicks the floor of the doorway on one side of its middle, as a right click does. */
    private static boolean pitch(GameTestHelper helper, ServerPlayer player, Direction door, int side) {
        stand(helper, player, door);
        BlockPos middle = helper.absolutePos(MIDDLE), front = new Tent.Cell(side, 0, 2).at(middle, door);
        Vec3 inward = Vec3.atLowerCornerOf(door.getCounterClockWise().getNormal()).scale(side < 0 ? .4 : -.4);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(front).add(inward), Direction.UP, front.below(), false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        return player.getMainHandItem().isEmpty();
    }

    private static void click(ServerPlayer player, BlockPos pos, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        player.setShiftKeyDown(false);
    }

    private static BlockPos cell(GameTestHelper helper, Direction door, int x, int y, int z) {
        return new Tent.Cell(x, y, z).at(helper.absolutePos(MIDDLE), door);
    }

    private static List<BlockState> area(GameTestHelper helper) {
        List<BlockState> all = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 5, 8)) all.add(helper.getBlockState(pos.immutable()));
        return all;
    }

    private static long cloth(GameTestHelper helper) {
        return area(helper).stream().filter(state -> state.is(Tent.BLOCK.get())).count();
    }

    private static List<ItemEntity> kits(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(9),
            e -> e.getItem().is(Tent.ITEM.get()));
    }

    private static int takeDropped(GameTestHelper helper) {
        int count = kits(helper).stream().mapToInt(e -> e.getItem().getCount()).sum();
        kits(helper).forEach(ItemEntity::discard);
        return count;
    }

    private static int carried(ServerPlayer player) {
        return player.getInventory().countItem(Tent.ITEM.get());
    }

    private static void give(ServerPlayer player) {
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tent.ITEM.get()));
    }

    @GameTest(template = "plot")
    public static void pitchAndFoldInEveryDirection(GameTestHelper helper) {
        var player = camper(helper);
        var before = area(helper);
        for (Direction door : Direction.Plane.HORIZONTAL) {
            for (int side : new int[]{-1, 0}) {
                helper.assertTrue(pitch(helper, player, door, side), "pitched with the door to the " + door);
                helper.assertValueEqual(cloth(helper), 56L, "blocks of cloth");
                for (Tent.Cell cell : Tent.CELLS) {
                    BlockState state = helper.getLevel().getBlockState(cell.at(helper.absolutePos(MIDDLE), door));
                    helper.assertTrue(state.is(Tent.BLOCK.get()) && state.getValue(Tent.FACING) == door && Tent.cell(state).equals(cell), "cell " + cell);
                }
                for (Tent.Cell cell : Tent.ROOM) helper.assertTrue(helper.getLevel().isEmptyBlock(cell.at(helper.absolutePos(MIDDLE), door)), "free room at " + cell);
                click(player, cell(helper, door, 1, 1, 2), true);
                helper.assertValueEqual(carried(player), 1, "tents carried after folding");
                helper.assertTrue(area(helper).equals(before), "the ground is as before");
                player.getInventory().selected = 0;
            }
        }
        helper.assertValueEqual(takeDropped(helper), 0, "tents on the ground");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void nothingChangesWhereItDoesNotFit(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        Direction door = Direction.NORTH;
        List<BlockPos> spots = List.of(cell(helper, door, -3, 0, -3), cell(helper, door, 0, 0, 2), cell(helper, door, 1, 1, 0),
            cell(helper, door, -2, 2, -2), cell(helper, door, 2, 1, 1));
        for (BlockPos spot : spots) {
            for (var block : List.of(Blocks.STONE, Blocks.OAK_LEAVES, Blocks.POPPY, Blocks.WATER, Blocks.TORCH)) {
                level.setBlock(spot, block.defaultBlockState(), 2);
                var before = area(helper);
                helper.assertFalse(pitch(helper, player, door, 0), block + " in the way at " + spot);
                helper.assertTrue(area(helper).equals(before) && carried(player) == 1, "nothing changed around " + block);
                level.setBlock(spot, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (var ground : List.of(Blocks.AIR, Blocks.DIRT_PATH, Blocks.OAK_SLAB)) {
            BlockPos hole = cell(helper, door, 1, -1, -3);
            BlockState floor = level.getBlockState(hole);
            level.setBlock(hole, ground.defaultBlockState(), 2);
            var before = area(helper);
            helper.assertFalse(pitch(helper, player, door, 0), "uneven ground: " + ground);
            helper.assertTrue(area(helper).equals(before) && carried(player) == 1, "nothing changed above " + ground);
            level.setBlock(hole, floor, 2);
        }
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(0, 2, 0));
        husk.setPos(Vec3.atBottomCenterOf(cell(helper, door, -3, 0, 0)));
        helper.assertFalse(pitch(helper, player, door, 0), "someone where the wall goes");
        husk.discard();
        helper.assertTrue(pitch(helper, player, door, 0), "fits once everything is clear");
        give(player);
        helper.assertFalse(pitch(helper, player, door, 0), "a second tent in the same place");
        helper.assertValueEqual(cloth(helper), 56L, "blocks of cloth");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertTrue(cloth(helper) == 0 && carried(player) == 1, "the first one folds");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void grassInsideMakesWay(GameTestHelper helper) {
        var player = camper(helper);
        Direction door = Direction.NORTH;
        for (var spot : List.of(cell(helper, door, 0, 0, 0), cell(helper, door, -3, 0, 1))) helper.getLevel().setBlock(spot, Blocks.SHORT_GRASS.defaultBlockState(), 2);
        helper.assertTrue(pitch(helper, player, door, 0), "pitched over grass");
        helper.assertTrue(helper.getLevel().isEmptyBlock(cell(helper, door, 0, 0, 0)), "no grass on the floor");
        click(player, cell(helper, door, 0, 1, 2), true);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void losingAnyPieceGivesExactlyOne(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        Direction door = Direction.NORTH;
        Consumer<BlockPos> byHand = pos -> player.gameMode.destroyBlock(pos);
        Consumer<BlockPos> byMob = pos -> level.destroyBlock(pos, true);
        for (var way : List.of(byHand, byMob)) {
            for (Tent.Cell cell : Tent.CELLS) {
                give(player);
                helper.assertTrue(pitch(helper, player, door, 0), "pitched");
                way.accept(cell.at(helper.absolutePos(MIDDLE), door));
                helper.assertValueEqual(cloth(helper), 0L, "cloth left after losing " + cell);
                helper.assertValueEqual(takeDropped(helper) + carried(player), 1, "tents after losing " + cell);
            }
        }
        player.setGameMode(GameType.CREATIVE);
        for (Tent.Cell cell : List.of(Tent.ANCHOR, new Tent.Cell(-3, 1, 0), new Tent.Cell(0, 2, 0))) {
            give(player);
            pitch(helper, player, door, 0);
            helper.assertValueEqual(cloth(helper), 56L, "pitched in creative mode");
            player.gameMode.destroyBlock(cell.at(helper.absolutePos(MIDDLE), door));
            helper.assertValueEqual(cloth(helper), 0L, "cloth left in creative mode");
            helper.assertValueEqual(takeDropped(helper), 0, "tents dropped in creative mode");
        }
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot", batch = "explosion")
    public static void explosionsGiveExactlyOne(GameTestHelper helper) {
        var player = camper(helper);
        Direction door = Direction.NORTH;
        for (var spot : List.of(new Vec3(4, 3, 4), new Vec3(4, 2.5, 1.5), new Vec3(1.2, 3.5, 6))) {
            give(player);
            helper.assertTrue(pitch(helper, player, door, 0), "pitched");
            player.moveTo(helper.absoluteVec(new Vec3(4, 2, -20)));
            Vec3 at = helper.absoluteVec(spot);
            // Mob explosions decay drops, TNT does not. The floor is replaced afterwards.
            helper.getLevel().explode(null, at.x, at.y, at.z, 2, Level.ExplosionInteraction.MOB);
            helper.assertValueEqual(cloth(helper), 0L, "cloth left");
            helper.assertValueEqual(takeDropped(helper), 1, "tents after an explosion at " + spot);
            for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void doorOpensTheWayIn(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        for (Direction door : Direction.Plane.HORIZONTAL) {
            give(player);
            helper.assertTrue(pitch(helper, player, door, 0), "pitched");
            helper.assertTrue(stopped(helper, player, door, 0), "the lowered door blocks the way");
            // Any piece of the front works, the roof edge with the roll included.
            for (Tent.Cell cell : Tent.CELLS.stream().filter(Tent.Cell::door).toList()) {
                click(player, cell.at(helper.absolutePos(MIDDLE), door), false);
                helper.assertTrue(inside(helper, player, door, 0) && inside(helper, player, door, .65) && inside(helper, player, door, -.65), "the way is free");
                helper.assertTrue(stopped(helper, player, door, 1.6) && stopped(helper, player, door, -1.6), "not through the wall beside it");
                for (Direction other : Direction.Plane.HORIZONTAL) if (other != door) helper.assertTrue(stopped(helper, player, other, 0), "not through the other walls");
                click(player, cell.at(helper.absolutePos(MIDDLE), door), false);
                helper.assertTrue(stopped(helper, player, door, 0), "closed again");
            }
            click(player, cell(helper, door, -3, 0, 0), false);
            helper.assertTrue(stopped(helper, player, door, 0), "the side wall is not a door");
            helper.assertValueEqual(cloth(helper), 56L, "blocks of cloth");
            level.removeBlock(cell(helper, door, 0, 0, 2), false);
            takeDropped(helper);
        }
        RifleTests.leave(helper, player);
    }

    /** How far a standing player gets from outside towards the far end of the room, as the distance from its middle. */
    private static double walk(GameTestHelper helper, ServerPlayer player, Direction door, double aside) {
        Vec3 middle = Vec3.atLowerCornerOf(helper.absolutePos(MIDDLE)), side = Vec3.atLowerCornerOf(door.getClockWise().getNormal()).scale(aside);
        double free = 9;
        for (double d = 3.6; d > -1.7; d -= .1) {
            if (!helper.getLevel().noBlockCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(middle.add(side).relative(door, d)))) return free;
            free = d;
        }
        return free;
    }

    private static boolean stopped(GameTestHelper helper, ServerPlayer player, Direction door, double aside) {
        double at = walk(helper, player, door, aside);
        return at > 3.2 && at < 3.4;
    }

    private static boolean inside(GameTestHelper helper, ServerPlayer player, Direction door, double aside) {
        return walk(helper, player, door, aside) < -1.5;
    }

    @GameTest(template = "plot")
    public static void theWholeRoomCanBeUsed(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        Direction door = Direction.NORTH;
        pitch(helper, player, door, 0);
        for (double x = -1.7; x <= 1.7; x += .2) {
            for (double z = -1.7; z <= 1.7; z += .2) {
                Vec3 at = Vec3.atLowerCornerOf(helper.absolutePos(MIDDLE)).add(x, 0, z);
                helper.assertTrue(level.noBlockCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(at)), "standing room at " + x + ", " + z);
            }
        }
        for (Tent.Cell cell : Tent.ROOM) {
            if (cell.y() > 0) continue;
            BlockPos pos = cell.at(helper.absolutePos(MIDDLE), door);
            level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
            helper.assertFalse(ChestBlock.isChestBlockedAt(level, pos), "a chest opens at " + cell);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            helper.assertTrue(Blocks.LANTERN.defaultBlockState().canSurvive(level, pos), "a lantern stands at " + cell);
            if (cell.x() == 1) {
                Direction inward = door.getCounterClockWise().getOpposite();
                helper.assertTrue(Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, inward).canSurvive(level, pos.above()), "a torch holds on the wall at " + cell);
            }
        }
        // Folding leaves what the player put inside.
        BlockPos chest = cell(helper, door, 1, 0, -2);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 5));
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertValueEqual(cloth(helper), 0L, "cloth left");
        helper.assertTrue(level.getBlockEntity(chest) instanceof ChestBlockEntity kept && kept.getItem(0).getCount() == 5, "the chest keeps its content");
        level.setBlock(chest, Blocks.AIR.defaultBlockState(), 2);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(chest).inflate(3)).forEach(ItemEntity::discard);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void theRoomIsDark(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        Direction door = Direction.NORTH;
        pitch(helper, player, door, 0);
        BlockPos middle = cell(helper, door, 0, 0, 0), front = cell(helper, door, 0, 1, 3), anchor = cell(helper, door, 0, 0, 2);
        helper.assertTrue(level.getBlockEntity(anchor) instanceof Tent.Entity, "the anchor draws the tent");
        helper.assertTrue(level.getBlockEntity(cell(helper, door, 1, 0, 2)) == null, "no other piece does");
        helper.assertTrue(Tent.covers(level, middle) && Tent.covers(level, middle.above()) && !Tent.covers(level, front), "monsters appear outside only");
        // The light engine works between ticks.
        helper.runAfterDelay(10, () -> {
            for (Tent.Cell cell : Tent.ROOM) helper.assertValueEqual(level.getBrightness(LightLayer.SKY, cell.at(helper.absolutePos(MIDDLE), door)), 0, "daylight behind the lowered door at " + cell);
            int outside = level.getBrightness(LightLayer.SKY, front);
            helper.assertTrue(outside > 10, "daylight in front of the door: " + outside);
            click(player, cell(helper, door, 1, 1, 2), false);
            helper.assertTrue(level.getBlockEntity(anchor) instanceof Tent.Entity, "the anchor still draws it");
            helper.runAfterDelay(10, () -> {
                int inside = level.getBrightness(LightLayer.SKY, middle);
                helper.assertTrue(inside > 5 && inside < outside, "some daylight through the open door: " + inside);
                RifleTests.leave(helper, player);
            });
        });
    }

    @GameTest(template = "plot")
    public static void theDoorWorksFromInside(GameTestHelper helper) {
        var player = camper(helper);
        for (Direction door : Direction.Plane.HORIZONTAL) {
            give(player);
            helper.assertTrue(pitch(helper, player, door, 0), "pitched");
            for (Vec3 stand : List.of(new Vec3(0, 0, 0), new Vec3(-1.2, 0, -1.5), new Vec3(1.5, 0, 1), new Vec3(-.8, 0, 1.2))) {
                // The lowered door, then the cord, the rolled up door and the walls beside the doorway.
                for (Vec3 spot : List.of(new Vec3(-1.27, 1.7, 2), new Vec3(-1.27, 1.17, 2), new Vec3(0, 2.18, 1.9), new Vec3(.8, 2.1, 1.9), new Vec3(1.3, 1.2, 2), new Vec3(-1.3, .5, 2))) {
                    helper.assertTrue(use(helper, player, door, stand, new Vec3(.3, 1.2, 2)), "opened from " + stand);
                    helper.assertTrue(doorIsOpen(helper, door), "open from " + stand);
                    helper.assertFalse(use(helper, player, door, stand, new Vec3(0, 1.2, 2.9)), "nothing to click in the open doorway from " + stand);
                    helper.assertTrue(use(helper, player, door, stand, spot), "reached " + spot + " from " + stand);
                    helper.assertFalse(doorIsOpen(helper, door), "closed at " + spot + " from " + stand);
                }
            }
            player.moveTo(helper.absoluteVec(new Vec3(4, 2, -20)));
            player.gameMode.destroyBlock(cell(helper, door, 0, 0, 2));
            takeDropped(helper);
        }
        RifleTests.leave(helper, player);
    }

    private static boolean doorIsOpen(GameTestHelper helper, Direction door) {
        return helper.getLevel().getBlockState(cell(helper, door, 0, 0, 2)).getValue(Tent.OPEN);
    }

    /** Looks from one point of the tent to another and right clicks. Returns whether a piece of the tent was in reach there. */
    private static boolean use(GameTestHelper helper, ServerPlayer player, Direction door, Vec3 stand, Vec3 look) {
        Vec3 middle = Vec3.atLowerCornerOf(helper.absolutePos(MIDDLE));
        float turn = (float) Math.toRadians(-door.toYRot());
        Vec3 feet = middle.add(stand.yRot(turn));
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, middle.add(look.yRot(turn)));
        if (!(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS
                || !helper.getLevel().getBlockState(hit.getBlockPos()).is(Tent.BLOCK.get())) return false;
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        return true;
    }

    @GameTest(template = "plot")
    public static void nobodyIsFoldedIn(GameTestHelper helper) {
        var player = camper(helper);
        Direction door = Direction.NORTH;
        pitch(helper, player, door, 0);
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4, 2, 4));
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertTrue(cloth(helper) == 56 && carried(player) == 0, "stays with a pig inside");
        pig.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 2, 0))));
        player.moveTo(Vec3.atLowerCornerOf(helper.absolutePos(MIDDLE)));
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertTrue(cloth(helper) == 56 && carried(player) == 0, "stays with the player inside");
        stand(helper, player, door);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertValueEqual(cloth(helper), 56L, "an item in hand does not fold it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertTrue(cloth(helper) == 0 && carried(player) == 1, "folds with nobody inside");
        pig.discard();
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void fullInventoryAndCreativeMode(GameTestHelper helper) {
        var player = camper(helper);
        Direction door = Direction.NORTH;
        pitch(helper, player, door, 0);
        // Folding needs an empty hand, so that slot is always free for the tent.
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().selected = 0;
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertValueEqual(carried(player), 1, "into the empty hand");
        helper.assertTrue(pitch(helper, player, door, 0), "pitched again");
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().setItem(5, new ItemStack(Tent.ITEM.get()));
        click(player, cell(helper, door, 0, 1, 2), true);
        helper.assertTrue(cloth(helper) == 0 && carried(player) == 1 && takeDropped(helper) == 0, "no second one in creative mode");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void cancelledPlacementIsUndone(GameTestHelper helper) {
        var player = camper(helper);
        Direction door = Direction.NORTH;
        helper.getLevel().setBlock(cell(helper, door, 0, 0, 0), Blocks.SHORT_GRASS.defaultBlockState(), 2);
        var before = area(helper);
        Consumer<BlockEvent.EntityMultiPlaceEvent> protection = event -> { if (event.getEntity() == player) event.setCanceled(true); };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, protection);
        boolean pitched = pitch(helper, player, door, 0);
        NeoForge.EVENT_BUS.unregister(protection);
        helper.assertFalse(pitched, "another mod forbids it");
        helper.assertTrue(area(helper).equals(before), "the ground is as before");
        helper.assertTrue(carried(player) == 1 && takeDropped(helper) == 0, "one tent, still in hand");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void craftingTakesWoolLeatherAndSticks(GameTestHelper helper) {
        var player = camper(helper);
        var menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
        var grid = List.of(Items.LEATHER, Items.WHITE_WOOL, Items.LEATHER, Items.GREEN_WOOL, Items.WHITE_WOOL, Items.BLACK_WOOL, Items.STICK, Items.AIR, Items.STICK);
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(new ItemStack(grid.get(i)));
        helper.assertTrue(menu.getSlot(0).getItem().is(Tent.ITEM.get()), "result " + menu.getSlot(0).getItem());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 1, "one tent");
        for (int slot = 1; slot <= 9; slot++) helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "all used up");
        menu.setCarried(ItemStack.EMPTY);
        RifleTests.leave(helper, player);
    }
}
