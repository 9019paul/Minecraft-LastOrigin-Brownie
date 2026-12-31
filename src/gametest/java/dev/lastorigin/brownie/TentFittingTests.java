package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TentFittingTests {
    private static final Vec3 AISLE = new Vec3(0, 0, 0), WALL = new Vec3(-2, 1.4, -.5);

    private static List<Item> all() {
        return List.of(Items.LANTERN, SleepingBag.ITEM.get(), Items.CHEST, Items.CRAFTING_TABLE, Items.FURNACE, Items.ARMOR_STAND);
    }

    private static ServerPlayer inTent(GameTestHelper helper, Direction door) {
        var player = TentTests.camper(helper);
        helper.assertTrue(TentTests.pitch(helper, player, door, 0), "pitched");
        return player;
    }

    /** Carries these items, keeping the selected slot free. */
    private static void carry(ServerPlayer player, List<Item> items) {
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        for (int i = 0; i < items.size(); i++) player.getInventory().setItem(9 + i, new ItemStack(items.get(i)));
    }

    /** Clicks the wall behind the sleeping bag from the passage. */
    private static void fit(GameTestHelper helper, ServerPlayer player, Direction door) {
        helper.assertTrue(TentTests.use(helper, player, door, AISLE, WALL), "the wall is in reach");
    }

    private static BlockState at(GameTestHelper helper, Direction door, int x, int z) {
        return helper.getLevel().getBlockState(TentTests.cell(helper, door, x, 0, z));
    }

    private static List<ArmorStand> stands(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ArmorStand.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(5));
    }

    private static int count(ServerPlayer player) {
        return all().stream().mapToInt(item -> player.getInventory().countItem(item)).sum();
    }

    private static List<BlockState> room(GameTestHelper helper, Direction door) {
        List<BlockState> states = new ArrayList<>();
        for (Tent.Cell cell : Tent.ROOM) states.add(helper.getLevel().getBlockState(cell.at(helper.absolutePos(TentTests.MIDDLE), door)));
        return states;
    }

    private static void clear(GameTestHelper helper, Direction door) {
        stands(helper).forEach(Entity::discard);
        for (Tent.Cell cell : Tent.ROOM) helper.getLevel().setBlock(cell.at(helper.absolutePos(TentTests.MIDDLE), door), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(9)).forEach(ItemEntity::discard);
    }

    private static void done(GameTestHelper helper, ServerPlayer player, Direction door) {
        clear(helper, door);
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void allSixGoToTheirPlaces(GameTestHelper helper) {
        var player = TentTests.camper(helper);
        var level = helper.getLevel();
        for (Direction door : Direction.Plane.HORIZONTAL) {
            TentTests.give(player);
            helper.assertTrue(TentTests.pitch(helper, player, door, 0), "pitched");
            carry(player, all());
            fit(helper, player, door);
            helper.assertValueEqual(count(player), 0, "items left with the door to the " + door);
            Direction passage = door.getClockWise();
            helper.assertTrue(at(helper, door, -2, -2).is(Blocks.LANTERN), "lamp");
            helper.assertTrue(at(helper, door, -2, -1).is(SleepingBag.BLOCK) && at(helper, door, -2, -1).getValue(BedBlock.PART).toString().equals("head")
                && at(helper, door, -2, 0).is(SleepingBag.BLOCK) && at(helper, door, -2, 0).getValue(BedBlock.FACING) == door.getOpposite(), "sleeping bag, head at the back");
            helper.assertTrue(at(helper, door, 1, -2).is(Blocks.CHEST) && at(helper, door, 1, -2).getValue(ChestBlock.FACING) == passage, "chest");
            helper.assertTrue(at(helper, door, 1, -1).is(Blocks.CRAFTING_TABLE), "crafting table");
            helper.assertTrue(at(helper, door, 1, 0).is(Blocks.FURNACE) && at(helper, door, 1, 0).getValue(FurnaceBlock.FACING) == passage, "furnace");
            var stand = stands(helper);
            helper.assertTrue(stand.size() == 1 && stand.getFirst().blockPosition().equals(TentTests.cell(helper, door, 1, 0, 1)), "armor stand");
            // It looks from its corner towards the middle.
            Vec3 look = Vec3.directionFromRotation(0, stand.getFirst().getYRot()), middle = Vec3.atLowerCornerOf(helper.absolutePos(TentTests.MIDDLE)).subtract(stand.getFirst().position()).normalize();
            helper.assertTrue(look.dot(middle) > .99, "the stand faces the room");
            helper.assertFalse(ChestBlock.isChestBlockedAt(level, TentTests.cell(helper, door, 1, 0, -2)), "the chest opens");
            for (int x = -1; x < 1; x++) for (int z = -2; z < 2; z++) for (int y = 0; y < 2; y++) helper.assertTrue(level.isEmptyBlock(TentTests.cell(helper, door, x, y, z)), "the passage is free");
            // Again with a full set: nothing is missing, nothing is used.
            carry(player, all());
            fit(helper, player, door);
            helper.assertTrue(count(player) == 6 && stands(helper).size() == 1, "a second set stays in the bag");
            clear(helper, door);
            player.moveTo(helper.absoluteVec(new Vec3(4, 2, -20)));
            player.gameMode.destroyBlock(TentTests.cell(helper, door, 0, 0, 2));
            clear(helper, door);
        }
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void whatIsMissingCanFollowLater(GameTestHelper helper) {
        Direction door = Direction.NORTH;
        var player = inTent(helper, door);
        carry(player, List.of());
        fit(helper, player, door);
        helper.assertTrue(room(helper, door).stream().allMatch(BlockState::isAir), "nothing without items");
        carry(player, List.of(SleepingBag.ITEM.get(), Items.CHEST, Items.CHEST));
        fit(helper, player, door);
        helper.assertTrue(at(helper, door, -2, 0).is(SleepingBag.BLOCK) && at(helper, door, 1, -2).is(Blocks.CHEST) && at(helper, door, 1, -1).isAir(), "only what was carried");
        helper.assertValueEqual(player.getInventory().countItem(Items.CHEST), 1, "one of two chests used");
        // A furnace that already stands in its place counts, whichever way it looks.
        helper.getLevel().setBlock(TentTests.cell(helper, door, 1, 0, 0), Blocks.FURNACE.defaultBlockState(), Block.UPDATE_ALL);
        carry(player, all());
        fit(helper, player, door);
        helper.assertTrue(at(helper, door, 1, -1).is(Blocks.CRAFTING_TABLE) && at(helper, door, -2, -2).is(Blocks.LANTERN) && stands(helper).size() == 1, "the rest follows");
        helper.assertTrue(player.getInventory().countItem(Items.FURNACE) == 1 && player.getInventory().countItem(Items.CHEST) == 1 && count(player) == 3, "nothing used twice");
        // A piece that was broken can be fitted again.
        player.gameMode.destroyBlock(TentTests.cell(helper, door, 1, 0, -1));
        carry(player, List.of(Items.CRAFTING_TABLE));
        fit(helper, player, door);
        helper.assertTrue(at(helper, door, 1, -1).is(Blocks.CRAFTING_TABLE) && count(player) == 0, "back in place");
        done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void anObstacleStopsEverything(GameTestHelper helper) {
        Direction door = Direction.NORTH;
        var player = inTent(helper, door);
        var level = helper.getLevel();
        for (int[] spot : new int[][]{{-2, 0, -2}, {-2, 0, -1}, {-2, 0, 0}, {1, 0, -2}, {1, 0, -1}, {1, 0, 0}, {1, 0, 1}, {1, 1, 1}}) {
            BlockPos pos = TentTests.cell(helper, door, spot[0], spot[1], spot[2]);
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            var before = room(helper, door);
            carry(player, all());
            fit(helper, player, door);
            helper.assertTrue(room(helper, door).equals(before) && count(player) == 6 && stands(helper).isEmpty(), "nothing happens with a stone at " + pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int[] spot : new int[][]{{1, -1}, {1, 1}}) {
            var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(0, 2, 0));
            pig.setPos(Vec3.atBottomCenterOf(TentTests.cell(helper, door, spot[0], 0, spot[1])));
            carry(player, all());
            fit(helper, player, door);
            helper.assertTrue(count(player) == 6 && stands(helper).isEmpty() && room(helper, door).stream().allMatch(BlockState::isAir), "nothing happens with a pig in the way");
            pig.discard();
        }
        // An obstacle in the place of something that is not carried does not matter.
        level.setBlock(TentTests.cell(helper, door, 1, 0, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        carry(player, List.of(Items.CHEST, Items.LANTERN));
        fit(helper, player, door);
        helper.assertTrue(at(helper, door, 1, -2).is(Blocks.CHEST) && at(helper, door, -2, -2).is(Blocks.LANTERN) && count(player) == 0, "the others go in");
        done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void onlyFromInsideWithEmptyHands(GameTestHelper helper) {
        Direction door = Direction.NORTH;
        var player = inTent(helper, door);
        BlockPos wall = TentTests.cell(helper, door, -3, 1, 0);
        carry(player, all());
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 4)));
        TentTests.click(player, wall, false);
        helper.assertValueEqual(count(player), 6, "from outside");
        player.moveTo(Vec3.atLowerCornerOf(helper.absolutePos(TentTests.MIDDLE)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        TentTests.click(player, wall, false);
        helper.assertValueEqual(count(player), 6, "with something in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        TentTests.click(player, wall, false);
        helper.assertValueEqual(count(player), 6, "with something in the other hand");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        TentTests.click(player, TentTests.cell(helper, door, 1, 1, 2), false);
        helper.assertValueEqual(count(player), 6, "the front only works the door");
        player.setGameMode(GameType.ADVENTURE);
        TentTests.click(player, wall, false);
        helper.assertValueEqual(count(player), 6, "in adventure mode");
        player.setGameMode(GameType.CREATIVE);
        TentTests.click(player, wall, false);
        helper.assertTrue(count(player) == 6 && at(helper, door, 1, -2).is(Blocks.CHEST) && stands(helper).size() == 1, "creative mode uses nothing up");
        done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void aFurnishedTentStaysUp(GameTestHelper helper) {
        Direction door = Direction.NORTH;
        var player = inTent(helper, door);
        BlockPos front = TentTests.cell(helper, door, 0, 1, 2);
        for (Item item : all()) {
            carry(player, List.of(item));
            fit(helper, player, door);
            helper.assertValueEqual(count(player), 0, "fitted " + item);
            player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 5)));
            TentTests.click(player, front, true);
            helper.assertTrue(TentTests.cloth(helper) == 56 && player.getInventory().countItem(Tent.ITEM.get()) == 0, "not folded with " + item);
            clear(helper, door);
        }
        // Tearing the cloth leaves the furniture where it is.
        carry(player, all());
        fit(helper, player, door);
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 5)));
        player.gameMode.destroyBlock(TentTests.cell(helper, door, -3, 1, 0));
        helper.assertTrue(TentTests.cloth(helper) == 0 && TentTests.takeDropped(helper) == 1 && at(helper, door, 1, -2).is(Blocks.CHEST) && at(helper, door, -2, 0).is(SleepingBag.BLOCK)
            && at(helper, door, -2, -2).is(Blocks.LANTERN) && stands(helper).size() == 1, "one tent, and the furniture still stands");
        clear(helper, door);
        // An armor stand somewhere else is not somebody.
        TentTests.give(player);
        helper.assertTrue(TentTests.pitch(helper, player, door, 0), "pitched again");
        var other = EntityType.ARMOR_STAND.create(helper.getLevel());
        other.setPos(Vec3.atBottomCenterOf(TentTests.cell(helper, door, -1, 0, -1)));
        helper.getLevel().addFreshEntity(other);
        TentTests.click(player, front, true);
        helper.assertValueEqual(TentTests.cloth(helper), 0L, "folded around a stand in another place");
        done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void standAndChestWorkAsUsual(GameTestHelper helper) {
        Direction door = Direction.NORTH;
        var player = inTent(helper, door);
        carry(player, List.of(Items.ARMOR_STAND));
        var chest = new ItemStack(Items.CHEST);
        chest.set(DataComponents.CUSTOM_NAME, Component.literal("supplies"));
        player.getInventory().setItem(20, chest);
        fit(helper, player, door);
        helper.assertTrue(helper.getLevel().getBlockEntity(TentTests.cell(helper, door, 1, 0, -2)) instanceof ChestBlockEntity placed
            && placed.getDisplayName().getString().equals("supplies"), "a named chest keeps its name");
        ArmorStand stand = stands(helper).getFirst();
        for (var piece : List.of(Ghillie.HOOD.get(), Ghillie.CAPE.get(), Items.IRON_LEGGINGS, Items.IRON_BOOTS)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(piece));
            stand.interactAt(player, new Vec3(0, 1, 0), InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "hung up " + piece);
        }
        helper.assertTrue(stand.getItemBySlot(EquipmentSlot.HEAD).is(Ghillie.HOOD.get()) && stand.getItemBySlot(EquipmentSlot.CHEST).is(Ghillie.CAPE.get())
            && stand.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS) && stand.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS), "worn by the stand");
        stand.interactAt(player, new Vec3(0, 1.7, 0), InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Ghillie.HOOD.get()) && stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "taken off again");
        done(helper, player, door);
    }
}
