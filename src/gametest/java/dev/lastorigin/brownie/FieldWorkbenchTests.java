package dev.lastorigin.brownie;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Crafting and servicing the rifle in the tent. Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FieldWorkbenchTests {
    private static final Direction NORTH = Direction.NORTH;

    private static BlockPos table(GameTestHelper helper, Direction door) {
        return TentTests.cell(helper, door, 1, 0, -1);
    }

    private static int wear(ServerPlayer player) {
        return BoundEquipment.owned(player).getDamageValue();
    }

    private static void wear(ServerPlayer player, int shots) {
        BoundEquipment.owned(player).setDamageValue(shots);
    }

    /** Stands in the passage with this in the main hand. */
    private static void hold(GameTestHelper helper, ServerPlayer player, Direction door, Item item, int count) {
        player.getInventory().clearContent();
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, -1, 0, -1)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
    }

    private static void expect(GameTestHelper helper, ServerPlayer player, int shots, int iron, String message) {
        helper.assertValueEqual(wear(player), shots, "shots of wear");
        helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), iron, "iron left");
        helper.assertValueEqual(TentCampTests.chat(player), message == null ? List.of() : List.of("bar message.lao_t2_brownie." + message), "what the player reads");
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "no screen");
    }

    @GameTest(template = "plot")
    public static void anIngotMendsAQuarter(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        Direction door = NORTH;
        for (Direction next : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH)) {
            wear(player, RifleAmmo.DURABILITY);
            helper.assertTrue(RifleAmmo.wornOut(player), "half damage");
            hold(helper, player, door, Items.IRON_INGOT, 6);
            TentCampTests.chat(player);
            for (int i = 1; i <= 4; i++) {
                TentTests.click(player, table(helper, door), true);
                expect(helper, player, 1500 - i * 375, 6 - i, "serviced");
                helper.assertFalse(RifleAmmo.wornOut(player), "full damage again");
            }
            TentTests.click(player, table(helper, door), true);
            expect(helper, player, 0, 2, "service_intact");
            // A scratch takes a whole ingot and is never mended beyond the limit.
            wear(player, 1);
            TentTests.click(player, table(helper, door), true);
            expect(helper, player, 0, 1, "serviced");
            // The table that was folded and pitched again works the same.
            helper.assertTrue(TentPackTests.pitch(helper, player, TentPackTests.fold(helper, player, door).copy(), next), "pitched to the " + next);
            door = next;
        }
        TentFittingTests.done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void onlyTheTableOfTheTent(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = TentPackTests.furnished(helper, List.of(Items.CRAFTING_TABLE));
        BlockPos outside = TentTests.cell(helper, NORTH, 1, 0, 4);
        level.setBlock(outside, Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
        List<BlockPos> others = new java.util.ArrayList<>(List.of(outside));
        for (Tent.Cell cell : Tent.ROOM) if (!cell.equals(new Tent.Cell(1, 0, -1))) others.add(cell.at(helper.absolutePos(TentTests.MIDDLE), NORTH));
        wear(player, 800);
        hold(helper, player, NORTH, Items.IRON_INGOT, 3);
        for (BlockPos pos : others) {
            var before = level.getBlockState(pos);
            level.setBlock(pos, Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
            TentCampTests.chat(player);
            TentTests.click(player, pos, true);
            expect(helper, player, 800, 3, "service_elsewhere");
            level.setBlock(pos, before, Block.UPDATE_ALL);
        }
        TentTests.click(player, table(helper, NORTH), true);
        expect(helper, player, 425, 2, "serviced");
        // The same table without the tent around it.
        player.gameMode.destroyBlock(TentTests.cell(helper, NORTH, -3, 1, 0));
        TentCampTests.chat(player);
        TentTests.click(player, table(helper, NORTH), true);
        expect(helper, player, 425, 2, "service_elsewhere");
        level.removeBlock(outside, false);
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void onlyCrouchingWithIron(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, List.of(Items.CRAFTING_TABLE));
        wear(player, 1000);
        for (Item item : List.of(Items.GOLD_INGOT, Items.IRON_NUGGET, Items.IRON_BLOCK, Items.RAW_IRON)) {
            hold(helper, player, NORTH, item, 1);
            TentTests.click(player, table(helper, NORTH), true);
            helper.assertValueEqual(wear(player), 1000, "wear after " + item);
            TentFittingTests.clear(helper, NORTH);
            helper.getLevel().setBlock(table(helper, NORTH), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
        }
        hold(helper, player, NORTH, Items.IRON_INGOT, 2);
        TentTests.click(player, table(helper, NORTH), false);
        helper.assertTrue(player.containerMenu instanceof CraftingMenu && wear(player) == 1000 && player.getInventory().countItem(Items.IRON_INGOT) == 2, "standing up it is a crafting table");
        player.closeContainer();
        // From the other hand.
        hold(helper, player, NORTH, Items.AIR, 1);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_INGOT, 2));
        TentCampTests.chat(player);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, player.level(), player.getOffhandItem(), InteractionHand.OFF_HAND,
            new net.minecraft.world.phys.BlockHitResult(table(helper, NORTH).getCenter(), Direction.UP, table(helper, NORTH), false));
        player.setShiftKeyDown(false);
        expect(helper, player, 625, 1, "serviced");
        player.getInventory().clearContent();
        player.setGameMode(GameType.CREATIVE);
        hold(helper, player, NORTH, Items.IRON_INGOT, 1);
        TentCampTests.chat(player);
        TentTests.click(player, table(helper, NORTH), true);
        expect(helper, player, 250, 1, "serviced");
        player.setGameMode(GameType.SPECTATOR);
        TentTests.click(player, table(helper, NORTH), true);
        helper.assertValueEqual(wear(player), 250, "a spectator changes nothing");
        player.setGameMode(GameType.SURVIVAL);
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void itCraftsLikeAnyOther(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        Item n = Items.AIR, i = Items.IRON_INGOT, v = Items.VINE;
        var recipes = java.util.Map.of(
            Ghillie.HOOD.get(), List.of(v, v, v, v, n, v, n, n, n),
            Ghillie.CAPE.get(), List.of(v, n, v, v, v, v, v, v, v),
            T2Brownie.RIFLE_AMMO.get(), List.of(n, n, n, n, Items.COPPER_INGOT, Items.GUNPOWDER, n, n, n),
            Items.IRON_PICKAXE, List.of(i, i, i, n, Items.STICK, n, n, Items.STICK, n));
        for (var recipe : recipes.entrySet()) {
            hold(helper, player, NORTH, Items.AIR, 1);
            TentTests.click(player, table(helper, NORTH), false);
            helper.assertTrue(player.containerMenu instanceof CraftingMenu menu && menu.stillValid(player), "the crafting screen");
            var menu = player.containerMenu;
            for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(new ItemStack(recipe.getValue().get(slot)));
            helper.assertTrue(menu.getSlot(0).getItem().is(recipe.getKey()), "makes " + recipe.getKey() + ", not " + menu.getSlot(0).getItem());
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            for (int slot = 1; slot <= 9; slot++) helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "used up");
            helper.assertValueEqual(player.getInventory().countItem(recipe.getKey()), recipe.getKey() == T2Brownie.RIFLE_AMMO.get() ? 16 : 1, "made of " + recipe.getKey());
            // What is left in the grid comes back when the screen closes.
            menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 5));
            player.closeContainer();
            helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 5, "iron from the grid");
        }
        // Also when the tent is folded by someone else meanwhile.
        hold(helper, player, NORTH, Items.AIR, 1);
        TentTests.click(player, table(helper, NORTH), false);
        player.containerMenu.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 7));
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, 0, 0, 3)));
        var other = RifleTests.shooter(helper, GameType.SURVIVAL);
        helper.assertTrue(TentPackTests.fold(helper, other, NORTH).is(Tent.ITEM.get()), "folded by the other one");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(player.containerMenu == player.inventoryMenu && player.getInventory().countItem(Items.IRON_INGOT) == 7 && TentPackTests.dropped(helper).isEmpty(), "the screen closed and gave everything back");
            helper.getLevel().getServer().getPlayerList().remove(other);
            TentFittingTests.done(helper, player, NORTH);
        });
    }
}
