package dev.lastorigin.brownie;

import com.mojang.datafixers.util.Either;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SleepingBagTests {
    private static final String NIGHT = "night";
    // The foot goes here and the head one block further, away from the player.
    private static final BlockPos FOOT = new BlockPos(4, 2, 4), HEAD = FOOT.south();

    @BeforeBatch(batch = NIGHT)
    public static void night(ServerLevel level) {
        level.setDayTime(18000);
    }

    private static ServerPlayer camper(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        Vec3 spot = helper.absoluteVec(new Vec3(4.5, 2, 3));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        return player;
    }

    /** Uses the item on the floor, as a right click does. */
    private static boolean place(GameTestHelper helper, ServerPlayer player, BlockPos foot) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SleepingBag.ITEM.get()));
        var hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(foot)), Direction.UP, helper.absolutePos(foot.below()), false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        boolean placed = player.getMainHandItem().isEmpty();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return placed;
    }

    private static void put(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(place(helper, player, FOOT), "one item is used up");
    }

    private static Either<Player.BedSleepingProblem, Unit> sleep(GameTestHelper helper, ServerPlayer player) {
        return player.startSleepInBed(helper.absolutePos(HEAD));
    }

    private static int dropped(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HEAD)).inflate(4),
            e -> e.getItem().is(SleepingBag.ITEM.get())).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void sweep(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HEAD)).inflate(4)).forEach(ItemEntity::discard);
    }

    private static DimensionTransition respawn(ServerPlayer player) {
        return player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
    }

    private static boolean besideBag(GameTestHelper helper, ServerPlayer player) {
        return respawn(player).pos().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(HEAD))) < 3;
    }

    @GameTest(template = "plot")
    public static void placingNeedsTwoFreeBlocks(GameTestHelper helper) {
        var player = camper(helper);
        helper.setBlock(HEAD, Blocks.STONE);
        helper.assertFalse(place(helper, player, FOOT), "blocked in front");
        helper.assertBlockPresent(Blocks.AIR, FOOT);
        helper.setBlock(HEAD, Blocks.AIR);
        for (Direction way : Direction.Plane.HORIZONTAL) {
            player.setYRot(way.toYRot());
            helper.assertTrue(place(helper, player, FOOT), "placed towards " + way);
            var foot = helper.getBlockState(FOOT);
            var head = helper.getBlockState(FOOT.relative(way));
            helper.assertTrue(foot.is(SleepingBag.BLOCK.get()) && foot.getValue(BedBlock.PART) == BedPart.FOOT
                && foot.getValue(BedBlock.FACING) == way, "foot " + foot);
            helper.assertTrue(head.is(SleepingBag.BLOCK.get()) && head.getValue(BedBlock.PART) == BedPart.HEAD
                && head.getValue(BedBlock.FACING) == way, "head " + head);
            player.gameMode.destroyBlock(helper.absolutePos(FOOT));
            helper.assertBlockPresent(Blocks.AIR, FOOT.relative(way));
        }
        sweep(helper);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void eitherHalfGivesOneBagBack(GameTestHelper helper) {
        var player = camper(helper);
        for (BlockPos half : List.of(FOOT, HEAD)) {
            put(helper, player);
            helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(half)), "picked up by hand");
            helper.assertBlockPresent(Blocks.AIR, FOOT);
            helper.assertBlockPresent(Blocks.AIR, HEAD);
            helper.assertValueEqual(dropped(helper), 1, "bags on the ground");
            sweep(helper);
        }
        player.setGameMode(GameType.CREATIVE);
        for (BlockPos half : List.of(FOOT, HEAD)) {
            helper.setBlock(FOOT, SleepingBag.BLOCK.get().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH));
            helper.setBlock(HEAD, SleepingBag.BLOCK.get().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
            player.gameMode.destroyBlock(helper.absolutePos(half));
            helper.assertBlockPresent(Blocks.AIR, FOOT);
            helper.assertBlockPresent(Blocks.AIR, HEAD);
        }
        helper.assertValueEqual(dropped(helper), 0, "bags in creative mode");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot", batch = NIGHT)
    public static void sleepingSetsTheRespawnPoint(GameTestHelper helper) {
        var player = camper(helper);
        put(helper, player);
        helper.assertTrue(player.getRespawnPosition() == null, "placing alone does nothing");
        sleep(helper, player).ifLeft(problem -> helper.fail("cannot sleep: " + problem));
        helper.assertTrue(player.isSleeping(), "asleep");
        helper.assertTrue(helper.getBlockState(FOOT).getValue(BedBlock.OCCUPIED) && helper.getBlockState(HEAD).getValue(BedBlock.OCCUPIED), "both halves are filled");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(player.isSleeping(), "still asleep");
            player.stopSleepInBed(true, true);
            helper.assertFalse(helper.getBlockState(FOOT).getValue(BedBlock.OCCUPIED) || helper.getBlockState(HEAD).getValue(BedBlock.OCCUPIED), "both halves are empty");
            helper.assertValueEqual(player.getRespawnPosition(), helper.absolutePos(HEAD), "respawn point");
            helper.assertTrue(besideBag(helper, player), "respawns beside the bag");
            RifleTests.leave(helper, player);
        });
    }

    @GameTest(template = "plot", batch = NIGHT)
    public static void pickingUpClearsUntilTheNextSleep(GameTestHelper helper) {
        var player = camper(helper);
        for (BlockPos half : List.of(FOOT, HEAD)) {
            put(helper, player);
            sleep(helper, player).ifLeft(problem -> helper.fail("cannot sleep: " + problem));
            player.stopSleepInBed(true, true);
            helper.assertTrue(besideBag(helper, player), "registered");
            player.gameMode.destroyBlock(helper.absolutePos(half));
            helper.assertTrue(player.getRespawnPosition() == null, "cleared");
            player.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 3)));
            player.setYRot(0);
            put(helper, player);
            helper.assertFalse(besideBag(helper, player), "the same spot does not count without sleeping");
            player.gameMode.destroyBlock(helper.absolutePos(half));
        }
        sweep(helper);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot", batch = NIGHT)
    public static void losingTheBagWakesAndClears(GameTestHelper helper) {
        var player = camper(helper);
        put(helper, player);
        sleep(helper, player);
        helper.getLevel().removeBlock(helper.absolutePos(FOOT), false);
        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(Blocks.AIR, HEAD);
            helper.assertFalse(player.isSleeping(), "awake");
            helper.assertTrue(player.getRespawnPosition() == null, "cleared");
            sweep(helper);
            RifleTests.leave(helper, player);
        });
    }

    @GameTest(template = "plot", batch = NIGHT)
    public static void otherRespawnPointsStay(GameTestHelper helper) {
        var player = camper(helper);
        var level = helper.getLevel();
        put(helper, player);
        BlockPos elsewhere = helper.absolutePos(new BlockPos(1, 2, 1)), head = helper.absolutePos(HEAD);
        player.setRespawnPosition(Level.OVERWORLD, elsewhere, 0, false, false);
        player.gameMode.destroyBlock(head);
        helper.assertValueEqual(player.getRespawnPosition(), elsewhere, "a bed elsewhere");
        player.setYRot(0);
        put(helper, player);
        player.setRespawnPosition(Level.NETHER, head, 0, false, false);
        player.gameMode.destroyBlock(head);
        helper.assertValueEqual(player.getRespawnPosition(), head, "the same spot in another dimension");
        put(helper, player);
        player.setRespawnPosition(Level.OVERWORLD, head, 0, true, false);
        player.gameMode.destroyBlock(head);
        helper.assertValueEqual(player.getRespawnPosition(), head, "a point set by command");
        // An occupied bed changes state without being removed.
        put(helper, player);
        player.setRespawnPosition(Level.OVERWORLD, head, 0, false, false);
        level.setBlock(head, level.getBlockState(head).setValue(BedBlock.OCCUPIED, true), Block.UPDATE_ALL);
        helper.assertValueEqual(player.getRespawnPosition(), head, "while someone lies down");
        player.gameMode.destroyBlock(head);
        sweep(helper);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot", batch = NIGHT)
    public static void vanillaLimitsApply(GameTestHelper helper) {
        var player = camper(helper);
        put(helper, player);
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(7.5, 2, 7.5));
        helper.assertValueEqual(sleep(helper, player).left().orElse(null), Player.BedSleepingProblem.NOT_SAFE, "monster nearby");
        husk.discard();
        helper.setBlock(HEAD.above(), Blocks.STONE);
        helper.assertValueEqual(sleep(helper, player).left().orElse(null), Player.BedSleepingProblem.OBSTRUCTED, "block above");
        helper.setBlock(HEAD.above(), Blocks.AIR);
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 5, 4)));
        helper.assertValueEqual(sleep(helper, player).left().orElse(null), Player.BedSleepingProblem.TOO_FAR_AWAY, "from above");
        helper.assertTrue(BedBlock.canSetSpawn(helper.getLevel()) && !BedBlock.canSetSpawn(helper.getLevel().getServer().getLevel(Level.NETHER)), "nether");
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void noBounceOnTheBag(GameTestHelper helper) {
        var player = camper(helper);
        put(helper, player);
        var falling = helper.spawnItem(Items.STONE, new Vec3(4.5, 5, 4.5));
        falling.setDeltaMovement(Vec3.ZERO);
        helper.onEachTick(() -> helper.assertTrue(falling.getDeltaMovement().y < .01, "bounced"));
        helper.runAfterDelay(30, () -> {
            double height = falling.getY() - helper.absolutePos(FOOT).getY();
            helper.assertTrue(Math.abs(height - .25) < .01, "lies on the bag at " + height);
            falling.discard();
            player.gameMode.destroyBlock(helper.absolutePos(HEAD));
            sweep(helper);
            RifleTests.leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void craftingTakesWoolAndLeather(GameTestHelper helper) {
        var player = camper(helper);
        var menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
        // Any mix of wool colors, in either pair of rows.
        for (int row : new int[]{1, 4}) {
            var wool = List.of(Items.WHITE_WOOL, Items.GREEN_WOOL, Items.BLACK_WOOL);
            for (int i = 0; i < 3; i++) {
                menu.getSlot(row + i).set(new ItemStack(wool.get(i)));
                menu.getSlot(row + 3 + i).set(new ItemStack(Items.LEATHER));
            }
            helper.assertTrue(menu.getSlot(0).getItem().is(SleepingBag.ITEM.get()), "result " + menu.getSlot(0).getItem());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            helper.assertValueEqual(menu.getCarried().getCount(), 1, "one bag");
            for (int slot = 1; slot <= 9; slot++) helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "all used up");
            menu.setCarried(ItemStack.EMPTY);
        }
        RifleTests.leave(helper, player);
    }
}
