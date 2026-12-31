package dev.lastorigin.brownie;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GhillieTests {
    private static void wear(ServerPlayer player, boolean hood, boolean cape) {
        player.setItemSlot(EquipmentSlot.HEAD, hood ? new ItemStack(Ghillie.HOOD.get()) : ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, cape ? new ItemStack(Ghillie.CAPE.get()) : ItemStack.EMPTY);
    }

    /** Farthest distance in quarter blocks at which the mob accepts the player as a new target. Walls are ignored. */
    private static double notices(LivingEntity mob, ServerPlayer player, double range) {
        var search = TargetingConditions.forCombat().range(range).ignoreLineOfSight();
        double farthest = 0;
        for (double d = .25; d <= range + 1; d += .25) {
            mob.setPos(player.getX() + d, player.getY(), player.getZ());
            if (search.test(mob, player)) farthest = d;
        }
        return farthest;
    }

    @GameTest(template = "plot")
    public static void bothPiecesHalveTheRange(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        for (EntityType<? extends Mob> type : java.util.List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER,
                EntityType.SPIDER, EntityType.PIGLIN, EntityType.PILLAGER)) {
            Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(4.5, 2, 5.5));
            double range = mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE);
            String name = type.toShortString();
            wear(player, false, false);
            helper.assertValueEqual(notices(mob, player, range), range, name + " without");
            wear(player, true, false);
            helper.assertValueEqual(notices(mob, player, range), range, name + " hood only");
            wear(player, false, true);
            helper.assertValueEqual(notices(mob, player, range), range, name + " cape only");
            wear(player, true, true);
            helper.assertValueEqual(notices(mob, player, range), range * .5, name + " both");
            player.setShiftKeyDown(true);
            helper.assertValueEqual(notices(mob, player, range), Math.floor(range * .4 * 4) / 4, name + " both, sneaking");
            wear(player, false, false);
            helper.assertValueEqual(notices(mob, player, range), Math.floor(range * .8 * 4) / 4, name + " sneaking");
            player.setShiftKeyDown(false);
            mob.discard();
        }
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot")
    public static void othersAreNotFooled(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        wear(player, true, true);
        for (var type : java.util.List.of(EntityType.WOLF, EntityType.IRON_GOLEM, EntityType.WITHER)) {
            Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(4.5, 2, 5.5));
            helper.assertValueEqual(player.getVisibilityPercent(mob), 1D, type.toShortString() + " visibility");
            mob.discard();
        }
        RifleTests.leave(helper, player);
    }

    @GameTest(template = "plot", timeoutTicks = 300)
    public static void chasingMobsDoNotForget(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        Vec3 spot = helper.absoluteVec(new Vec3(4.5, 2, .7));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setShiftKeyDown(true);
        Mob chaser = stationaryCreeper(helper, 4.5);
        // A mob looks around at random, about four times a second.
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(chaser.getTarget() == player, "noticed without the suit");
            wear(player, true, true);
        });
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(chaser.getTarget() == player, "still chasing after dressing up");
            Mob newcomer = stationaryCreeper(helper, 3.5);
            helper.runAfterDelay(100, () -> {
                helper.assertTrue(newcomer.getTarget() == null, "a newcomer does not notice the suit");
                RifleTests.leave(helper, player);
            });
        });
    }

    // Creepers look 16 blocks far: 12.8 for a sneaking player and 6.4 for a sneaking suit. This one waits at 7.6.
    private static Mob stationaryCreeper(GameTestHelper helper, double x) {
        Mob creeper = helper.spawn(EntityType.CREEPER, new Vec3(x, 2, 8.3));
        creeper.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return creeper;
    }

    @GameTest(template = "plot")
    public static void craftingTakesFiveAndEightVines(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        craft(helper, player, new int[]{1, 2, 3, 4, 6}, Ghillie.HOOD.get());
        craft(helper, player, new int[]{1, 3, 4, 5, 6, 7, 8, 9}, Ghillie.CAPE.get());
        RifleTests.leave(helper, player);
    }

    private static void craft(GameTestHelper helper, ServerPlayer player, int[] slots, Item expected) {
        var menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
        for (int slot : slots) menu.getSlot(slot).set(new ItemStack(Items.VINE, 2));
        helper.assertTrue(menu.getSlot(0).getItem().is(expected), "result " + menu.getSlot(0).getItem());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "one piece in hand");
        int left = 0;
        for (int slot = 1; slot <= 9; slot++) left += menu.getSlot(slot).getItem().getCount();
        helper.assertValueEqual(left, slots.length, "vines left of " + slots.length * 2);
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 1; slot <= 9; slot++) menu.getSlot(slot).set(ItemStack.EMPTY);
    }

    @GameTest(template = "plot")
    public static void armorAndRepair(GameTestHelper helper) {
        var player = RifleTests.shooter(helper, GameType.SURVIVAL);
        wear(player, true, true);
        // Players cannot be hurt for three seconds after joining.
        helper.runAfterDelay(65, () -> {
            helper.assertValueEqual(player.getArmorValue(), 3, "armor points");
            ItemStack hood = player.getItemBySlot(EquipmentSlot.HEAD), cape = player.getItemBySlot(EquipmentSlot.CHEST);
            helper.assertValueEqual(hood.getMaxDamage(), 55, "hood durability");
            helper.assertValueEqual(cape.getMaxDamage(), 80, "cape durability");
            helper.assertTrue(hood.getItem().isValidRepairItem(hood, new ItemStack(Items.VINE)), "vines repair it");
            player.hurt(player.damageSources().mobAttack(helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 5.5))), 4);
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 1, "a hit wears the cape");
            RifleTests.leave(helper, player);
        });
    }
}
