package dev.lastorigin.brownie;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RifleTests {
    private static final BrownieShot AIMED = new BrownieShot(false);
    private static final BrownieShot RUNNING = new BrownieShot(true);

    /** A connected survival player with the rifle drawn. Its tick is driven by the test. */
    static ServerPlayer shooter(GameTestHelper helper, GameType mode) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "brownie-test"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(mode);
        Vec3 spot = helper.absoluteVec(new Vec3(4.5, 2, 1.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        BoundEquipment.select(player, player.getInventory().selected);
        helper.assertTrue(BrownieShot.available(player), "rifle is drawn");
        helper.onEachTick(() -> { if (!player.isRemoved()) player.doTick(); });
        return player;
    }

    private static LivingEntity target(GameTestHelper helper, ServerPlayer player) {
        // Husks do not burn in daylight.
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 6.5));
        aim(player, husk);
        return husk;
    }

    private static void aim(ServerPlayer player, Entity entity) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, entity.getBoundingBox().getCenter());
    }

    private static ItemStack ammo(int count) {
        return new ItemStack(T2Brownie.RIFLE_AMMO.get(), count);
    }

    private static void counts(GameTestHelper helper, ServerPlayer player, int loaded, int reserve) {
        helper.assertValueEqual(RifleAmmo.loaded(player), loaded, "loaded");
        helper.assertValueEqual(RifleAmmo.reserve(player), reserve, "reserve");
    }

    private static int wear(ServerPlayer player) {
        return BoundEquipment.owned(player).getDamageValue();
    }

    static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = "plot", timeoutTicks = 320)
    public static void magazineRunsDry(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        counts(helper, player, RifleAmmo.CAPACITY, 0);
        // Asking every tick must not beat the server's interval.
        helper.onEachTick(() -> AIMED.fire(player));
        helper.runAfterDelay(8 * 10 - 4, () -> counts(helper, player, RifleAmmo.CAPACITY - 10, 0));
        helper.runAfterDelay(8 * 30 + 10, () -> {
            counts(helper, player, 0, 0);
            var husk = target(helper, player);
            int worn = wear(player);
            helper.runAfterDelay(20, () -> {
                helper.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "health after dry fire");
                helper.assertValueEqual(worn, 30, "wear after 30 shots");
                helper.assertValueEqual(wear(player), 30, "wear after dry fire");
                leave(helper, player);
            });
        });
    }

    private static void everyShotCounts(GameTestHelper helper, BrownieShot shot, boolean sprint, int interval) {
        var player = shooter(helper, GameType.SURVIVAL);
        var husk = target(helper, player);
        float[] last = {husk.getHealth()};
        for (int i = 0; i < 5; i++) {
            helper.runAfterDelay(1 + (long) i * interval, () -> {
                player.setSprinting(sprint);
                aim(player, husk);
                shot.fire(player);
                float lost = last[0] - husk.getHealth();
                helper.assertTrue(lost > 2.5F && lost <= 3, "each shot takes about 3 health, took " + lost);
                last[0] = husk.getHealth();
            });
        }
        helper.runAfterDelay(2 + 5L * interval, () -> {
            counts(helper, player, RifleAmmo.CAPACITY - 5, 0);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void everyAimedShotCounts(GameTestHelper helper) {
        everyShotCounts(helper, AIMED, false, 8);
    }

    @GameTest(template = "plot")
    public static void everyRunningShotCounts(GameTestHelper helper) {
        everyShotCounts(helper, RUNNING, true, 5);
    }

    @GameTest(template = "plot")
    public static void clockDriftLosesNoShots(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        for (int i = 0; i < 6; i++) {
            helper.runAfterDelay(3 + i * 8L - i % 2, () -> AIMED.fire(player));
        }
        helper.runAfterDelay(50, () -> {
            counts(helper, player, RifleAmmo.CAPACITY - 6, 0);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void sparesFriendlyMobs(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(4.5, 2, 6.5));
        aim(player, cow);
        AIMED.fire(player);
        helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "cow health");
        leave(helper, player);
    }

    // Alone, because the dragon reaches into the plots beside it. They are swept clean as soon as their own test ends.
    @GameTest(template = "plot", batch = "dragon")
    public static void hurtsEnderDragon(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        var dragon = helper.spawnWithNoFreeWill(EntityType.ENDER_DRAGON, new Vec3(4.5, 2, 6.5));
        helper.runAfterDelay(3, () -> {
            float before = dragon.getHealth();
            aim(player, dragon.getSubEntities()[2]);
            AIMED.fire(player);
            float after = dragon.getHealth();
            dragon.discard();
            helper.assertTrue(after < before, "dragon health " + before + " -> " + after);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void reloadTakesRealRounds(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        RifleAmmo.setLoaded(player, 0);
        player.getInventory().setItem(3, ammo(10));
        player.getInventory().setItem(30, ammo(4));
        player.getInventory().offhand.set(0, ammo(2));
        player.getInventory().setItem(5, new ItemStack(Items.ARROW, 7));
        RifleAmmo.start(player);
        helper.assertTrue(RifleAmmo.reloading(player), "reload started");
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS - 3, () -> {
            counts(helper, player, 0, 16);
            AIMED.fire(player);
            RifleAmmo.start(player);
            helper.assertTrue(RifleAmmo.reloading(player), "still reloading");
        });
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS + 2, () -> {
            helper.assertFalse(RifleAmmo.reloading(player), "reload finished");
            counts(helper, player, 16, 0);
            helper.assertValueEqual(player.getInventory().getItem(5).getCount(), 7, "arrows");
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void topUpTakesOnlyMissingRounds(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        player.getInventory().setItem(9, ammo(64));
        RifleAmmo.start(player);
        helper.assertFalse(RifleAmmo.reloading(player), "a full magazine does not reload");
        RifleAmmo.setLoaded(player, 25);
        RifleAmmo.start(player);
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS + 2, () -> {
            counts(helper, player, 30, 59);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void noReserveNoReload(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        RifleAmmo.setLoaded(player, 4);
        RifleAmmo.start(player);
        helper.assertFalse(RifleAmmo.reloading(player), "nothing to load");
        counts(helper, player, 4, 0);
        leave(helper, player);
    }

    private static void interrupted(GameTestHelper helper, java.util.function.Consumer<ServerPlayer> action, int reserve) {
        var player = shooter(helper, GameType.SURVIVAL);
        RifleAmmo.setLoaded(player, 5);
        player.getInventory().setItem(9, ammo(20));
        RifleAmmo.start(player);
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS / 2, () -> action.accept(player));
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS + 5, () -> {
            helper.assertFalse(RifleAmmo.reloading(player), "reload ended");
            counts(helper, player, 5, reserve);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void changingSlotCancels(GameTestHelper helper) {
        interrupted(helper, player -> player.getInventory().selected = 4, 20);
    }

    @GameTest(template = "plot")
    public static void stowingAndDrawingAgainCancels(GameTestHelper helper) {
        interrupted(helper, player -> {
            BoundEquipment.select(player, -1);
            BoundEquipment.select(player, player.getInventory().selected);
        }, 20);
    }

    @GameTest(template = "plot")
    public static void droppedRoundsAreNotLoaded(GameTestHelper helper) {
        interrupted(helper, player -> player.getInventory().setItem(9, ItemStack.EMPTY), 0);
    }

    @GameTest(template = "plot")
    public static void creativeSpendsNothing(GameTestHelper helper) {
        var player = shooter(helper, GameType.CREATIVE);
        RifleAmmo.setLoaded(player, 0);
        player.getInventory().setItem(9, ammo(3));
        var husk = target(helper, player);
        AIMED.fire(player);
        helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "creative shot hits");
        helper.assertValueEqual(wear(player), 0, "creative wear");
        counts(helper, player, 0, 3);
        RifleAmmo.start(player);
        helper.runAfterDelay(RifleAmmo.RELOAD_TICKS + 2, () -> {
            counts(helper, player, 30, 3);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void countSurvivesSaveAndDeath(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        RifleAmmo.setLoaded(player, 11);
        BoundEquipment.owned(player).setDamageValue(321);
        player.getInventory().setItem(9, ammo(20));
        RifleAmmo.start(player);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        var level = helper.getLevel();
        // A separate profile keeps this unconnected copy away from the live player's advancements.
        var loaded = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "brownie-copy"),
            player.clientInformation());
        loaded.load(saved);
        helper.assertFalse(RifleAmmo.reloading(loaded), "a reload is not saved");
        counts(helper, loaded, 11, 20);
        helper.assertValueEqual(wear(loaded), 321, "wear after loading");

        player.kill();
        var respawned = level.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertFalse(RifleAmmo.reloading(respawned), "death cancels a reload");
        helper.assertValueEqual(RifleAmmo.loaded(respawned), 11, "loaded after death");
        helper.assertValueEqual(wear(respawned), 321, "wear after death");
        helper.assertFalse(BrownieShot.available(respawned), "rifle starts stowed");
        leave(helper, respawned);
    }

    @GameTest(template = "plot")
    public static void wornOutRifleStaysAtHalfDamage(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        var husk = target(helper, player);
        BoundEquipment.owned(player).setDamageValue(RifleAmmo.DURABILITY - 1);
        float[] health = {husk.getHealth(), 0, 0};
        AIMED.fire(player);
        health[1] = husk.getHealth();
        helper.assertValueEqual(wear(player), RifleAmmo.DURABILITY, "worn out by the last full shot");
        helper.runAfterDelay(9, () -> {
            aim(player, husk);
            AIMED.fire(player);
            health[2] = husk.getHealth();
            float full = health[0] - health[1], half = health[1] - health[2];
            helper.assertTrue(full > 2.5F && half > 1.2F && half <= 1.5F, "damage " + full + " then " + half);
            helper.assertTrue(BoundEquipment.owned(player).is(T2Brownie.BOUND_RIFLE.get()), "rifle is kept");
            helper.assertValueEqual(wear(player), RifleAmmo.DURABILITY, "wear stops at the limit");
            counts(helper, player, RifleAmmo.CAPACITY - 2, 0);
            leave(helper, player);
        });
    }

    @GameTest(template = "plot")
    public static void craftingUsesOneOfEach(GameTestHelper helper) {
        var player = shooter(helper, GameType.SURVIVAL);
        var menu = player.inventoryMenu;
        menu.getSlot(1).set(new ItemStack(Items.COPPER_INGOT, 3));
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "copper alone makes nothing");
        menu.getSlot(4).set(new ItemStack(Items.GUNPOWDER, 2));
        ItemStack result = menu.getSlot(0).getItem();
        helper.assertTrue(result.is(T2Brownie.RIFLE_AMMO.get()) && result.getCount() == 16, "result " + result);
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        helper.assertValueEqual(RifleAmmo.reserve(player), 32, "rounds from two crafts");
        helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), 1, "copper left");
        helper.assertTrue(menu.getSlot(4).getItem().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "gunpowder used up");
        leave(helper, player);
    }
}
