package dev.lastorigin.brownie;

import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The tent as a camp: the respawn point (R09-E) and everything mixed (R09-F). Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TentCampTests {
    private static final Direction NORTH = Direction.NORTH;

    private static BlockPos head(GameTestHelper helper, Direction door) {
        return TentTests.cell(helper, door, -2, 0, -1);
    }

    /** Lies down from the passage and gets up again. */
    private static void sleep(GameTestHelper helper, ServerPlayer player, Direction door) {
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, -1, 0, -1)));
        player.startSleepInBed(head(helper, door)).ifLeft(problem -> helper.fail("cannot sleep: " + problem));
        helper.assertTrue(player.isSleeping(), "asleep");
        player.stopSleepInBed(true, true);
        helper.assertValueEqual(player.getRespawnPosition(), head(helper, door), "respawn point");
    }

    private static boolean wakesInTent(GameTestHelper helper, ServerPlayer player, Direction door) {
        BlockPos at = BlockPos.containing(SleepingBagTests.respawn(player).pos());
        return Tent.ROOM.stream().anyMatch(cell -> cell.at(helper.absolutePos(TentTests.MIDDLE), door).equals(at));
    }

    /** What this player has read since the last call, in the chat or as "bar" in the middle of the screen. */
    private static List<String> chat(ServerPlayer player) {
        var channel = (EmbeddedChannel) player.connection.getConnection().channel();
        channel.runPendingTasks();
        List<String> keys = new ArrayList<>();
        for (Object packet; (packet = channel.readOutbound()) != null; ) {
            if (packet instanceof ClientboundSystemChatPacket line && line.content().getContents() instanceof TranslatableContents text) keys.add((line.overlay() ? "bar " : "") + text.getKey());
        }
        return keys;
    }

    @GameTest(template = "plot", batch = SleepingBagTests.NIGHT)
    public static void sleepingInTheTentSetsTheRespawnPoint(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        Direction door = NORTH;
        for (Direction next : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH)) {
            helper.assertTrue(player.getRespawnPosition() == null, "pitching alone does nothing");
            sleep(helper, player, door);
            // Behind the lowered door, and with it rolled up.
            for (int i = 0; i < 2; i++) {
                helper.assertTrue(wakesInTent(helper, player, door), "respawns in the tent with the door to the " + door);
                player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 5)));
                TentTests.click(player, TentTests.cell(helper, door, 0, 1, 2), false);
            }
            chat(player);
            ItemStack kit = TentPackTests.fold(helper, player, door).copy();
            helper.assertTrue(kit.is(Tent.ITEM.get()) && player.getRespawnPosition() == null, "cleared with the camp");
            helper.assertValueEqual(chat(player), List.of("message.lao_t2_brownie.spawn_packed"), "lines in the chat");
            helper.assertTrue(TentPackTests.pitch(helper, player, kit, next), "pitched again");
            door = next;
        }
        helper.assertTrue(player.getRespawnPosition() == null, "back in the first place, but nobody has slept yet");
        TentFittingTests.done(helper, player, door);
    }

    @GameTest(template = "plot", batch = SleepingBagTests.NIGHT)
    public static void onlyThePointInThisTentIsCleared(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        BlockPos head = head(helper, NORTH), elsewhere = head.offset(40, 0, 0);
        List<ServerPlayer> guests = new ArrayList<>();
        for (int i = 0; i < 4; i++) guests.add(RifleTests.shooter(helper, GameType.SURVIVAL));
        guests.forEach(guest -> guest.moveTo(helper.absoluteVec(new Vec3(4.5, 2, -3))));
        guests.get(0).setRespawnPosition(Level.OVERWORLD, elsewhere, 0, false, false);
        guests.get(1).setRespawnPosition(Level.OVERWORLD, head, 0, true, false);
        guests.get(2).setRespawnPosition(Level.NETHER, head, 0, false, false);
        guests.get(3).setRespawnPosition(Level.OVERWORLD, head, 0, false, false);
        guests.forEach(TentCampTests::chat);
        // Someone in the bag keeps the tent up.
        guests.get(3).moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, -1, 0, -1)));
        guests.get(3).startSleepInBed(head).ifLeft(problem -> helper.fail("cannot sleep: " + problem));
        helper.assertTrue(TentPackTests.fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && guests.get(3).isSleeping(), "not while someone sleeps in it");
        guests.get(3).stopSleepInBed(true, true);
        guests.get(3).moveTo(helper.absoluteVec(new Vec3(4.5, 2, -3)));
        guests.forEach(TentCampTests::chat);
        chat(player);
        TentPackTests.fold(helper, player, NORTH);
        helper.assertValueEqual(chat(player), List.of("bar message.lao_t2_brownie.tent_packed"), "read by the one who folds");
        helper.assertValueEqual(guests.get(0).getRespawnPosition(), elsewhere, "a bed elsewhere");
        helper.assertValueEqual(guests.get(1).getRespawnPosition(), head, "a point set by command");
        helper.assertValueEqual(guests.get(2).getRespawnPosition(), head, "another dimension");
        helper.assertTrue(guests.get(3).getRespawnPosition() == null, "the guest who slept here");
        for (int i = 0; i < 4; i++) helper.assertValueEqual(chat(guests.get(i)).size(), i == 3 ? 1 : 0, "lines for guest " + i);
        guests.forEach(guest -> helper.getLevel().getServer().getPlayerList().remove(guest));
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot", batch = SleepingBagTests.NIGHT)
    public static void tornClothLeavesTheRespawnPoint(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        sleep(helper, player, NORTH);
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, 0, 0, 5)));
        player.gameMode.destroyBlock(TentTests.cell(helper, NORTH, 2, 1, 0));
        helper.assertTrue(TentTests.cloth(helper) == 0 && head(helper, NORTH).equals(player.getRespawnPosition()), "the bag is still there");
        chat(player);
        player.gameMode.destroyBlock(head(helper, NORTH));
        helper.assertTrue(player.getRespawnPosition() == null && chat(player).equals(List.of("message.lao_t2_brownie.spawn_lost")), "until it is picked up");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void theBagIsSavedAtOnce(GameTestHelper helper) throws IOException {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        ItemStack kit = TentPackTests.fold(helper, player, NORTH);
        var file = helper.getLevel().getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
        var saved = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getList("Inventory", Tag.TAG_COMPOUND);
        helper.assertTrue(saved.size() == 1 && ItemStack.matches(ItemStack.parseOptional(helper.getLevel().registryAccess(), saved.getCompound(0)), kit), "the tent is in the file of the player: " + saved);
        TentFittingTests.done(helper, player, NORTH);
    }

    // ---- Everything mixed

    private static void add(GameTestHelper helper, Map<String, Integer> all, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (stack.is(Tent.ITEM.get())) {
            all.merge("tent", stack.getCount(), Integer::sum);
            TentPack.read(stack, helper.getLevel().registryAccess()).orElseThrow().stream().flatMap(TentFitting::loose).forEach(inside -> add(helper, all, inside));
            return;
        }
        var name = stack.get(DataComponents.CUSTOM_NAME);
        all.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()) + (name == null ? "" : " " + name.getString()) + " " + stack.getDamageValue(), stack.getCount(), Integer::sum);
    }

    /** Everything there is on this plot: carried, lying around, set up, hung up, stored and folded into tents. */
    private static Map<String, Integer> tally(GameTestHelper helper, ServerPlayer player) {
        Map<String, Integer> all = new TreeMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) add(helper, all, player.getInventory().getItem(i));
        TentPackTests.dropped(helper).forEach(stack -> add(helper, all, stack));
        for (var stand : TentFittingTests.stands(helper)) {
            add(helper, all, new ItemStack(Items.ARMOR_STAND));
            for (EquipmentSlot slot : TentPackTests.WORN) add(helper, all, stand.getItemBySlot(slot));
        }
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 8, 5, 8)) {
            BlockPos at = helper.absolutePos(pos);
            BlockState state = helper.getLevel().getBlockState(at);
            if (state.is(Tent.BLOCK.get())) {
                if (Tent.cell(state).equals(Tent.ANCHOR)) add(helper, all, new ItemStack(Tent.ITEM.get()));
            } else if (!state.isAir() && !(state.hasProperty(BedBlock.PART) && state.getValue(BedBlock.PART) == BedPart.FOOT)) {
                add(helper, all, new ItemStack(state.getBlock()));
            }
            if (helper.getLevel().getBlockEntity(at) instanceof net.minecraft.world.Container container) {
                for (int i = 0; i < container.getContainerSize(); i++) add(helper, all, container.getItem(i));
            }
        }
        return all;
    }

    /** What a player can do with a tent, in any order. */
    private static final class Camp {
        final GameTestHelper helper;
        final ServerPlayer player;
        final Random random;
        final int[] done = new int[16];
        Direction door = NORTH;

        Camp(GameTestHelper helper, int seed) {
            this.helper = helper;
            random = new Random(seed);
            player = TentTests.camper(helper);
            var bag = player.getInventory();
            bag.clearContent();
            for (Item item : TentFittingTests.all()) for (int i = 0; i < 2; i++) bag.add(new ItemStack(item));
            bag.add(new ItemStack(Tent.ITEM.get()));
            bag.add(new ItemStack(Tent.ITEM.get()));
            for (Item item : List.of(Items.DIAMOND_PICKAXE, Ghillie.HOOD.get(), Ghillie.CAPE.get(), Items.IRON_BOOTS, Items.GOLDEN_APPLE, Items.DIAMOND)) bag.add(TentPackTests.special(helper, item, random.nextInt(9)));
            bag.add(new ItemStack(Items.BLUE_SHULKER_BOX));
            var full = new ItemStack(Items.RED_SHULKER_BOX);
            bag.add(full);
        }

        boolean pitched() {
            return TentTests.cloth(helper) > 0;
        }

        void outside() {
            player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 5)));
        }

        /** Selects a hotbar slot with this item, or an empty one. */
        boolean hold(boolean tent) {
            var bag = player.getInventory();
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < 36; i++) if (tent ? bag.getItem(i).is(Tent.ITEM.get()) : bag.getItem(i).isEmpty()) slots.add(i);
            if (slots.isEmpty()) return false;
            int slot = slots.get(random.nextInt(slots.size()));
            bag.selected = random.nextInt(9);
            ItemStack held = bag.getItem(bag.selected);
            bag.setItem(bag.selected, bag.getItem(slot));
            bag.setItem(slot, held);
            return true;
        }

        void pitch() {
            if (!hold(true)) return;
            Direction next = Direction.from2DDataValue(random.nextInt(4));
            boolean before = pitched();
            // Mostly on free ground.
            if (!before && random.nextInt(4) > 0) {
                for (Tent.Cell cell : Tent.ROOM) helper.getLevel().destroyBlock(cell.at(helper.absolutePos(TentTests.MIDDLE), door), true, player);
                TentFittingTests.stands(helper).forEach(this::breakStand);
                pickUp();
                if (!hold(true)) return;
            }
            TentTests.pitch(helper, player, next, -random.nextInt(2));
            if (!before && pitched()) door = next;
        }

        void cancelledPitch() {
            Consumer<BlockEvent.EntityMultiPlaceEvent> protection = event -> { if (event.getEntity() == player) event.setCanceled(true); };
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, protection);
            pitch();
            NeoForge.EVENT_BUS.unregister(protection);
        }

        void fold() {
            if (!pitched() || !hold(false)) return;
            // Mostly without the things that have to stay out.
            if (random.nextInt(4) > 0) {
                fit();
                for (int i = 0; i < 12; i++) swap();
                takeOut();
                if (!hold(false)) return;
            }
            outside();
            TentTests.click(player, TentTests.cell(helper, door, random.nextInt(4) - 2, random.nextInt(2), 2), true);
            // Impatient players click again.
            TentTests.click(player, TentTests.cell(helper, door, 0, 1, 2), true);
        }

        void fit() {
            if (pitched() && hold(false)) TentTests.use(helper, player, door, new Vec3(0, 0, 0), new Vec3(-2, 1.4, -.5));
        }

        void tear() {
            if (!pitched()) return;
            outside();
            player.gameMode.destroyBlock(Tent.CELLS.get(random.nextInt(56)).at(helper.absolutePos(TentTests.MIDDLE), door));
        }

        BlockPos cell() {
            return Tent.ROOM.get(random.nextInt(16)).at(helper.absolutePos(TentTests.MIDDLE), door);
        }

        void breakSomething() {
            outside();
            hold(false);
            BlockPos pos = cell();
            // Without asking for the right tool: a furnace gives nothing to bare hands.
            if (!helper.getLevel().isEmptyBlock(pos)) helper.getLevel().destroyBlock(pos, true, player);
            var stands = TentFittingTests.stands(helper);
            if (!stands.isEmpty() && random.nextInt(4) == 0) breakStand(stands.get(random.nextInt(stands.size())));
        }

        void breakStand(ArmorStand stand) {
            // It takes a second hit within a quarter of a second.
            stand.lastHit = helper.getLevel().getGameTime();
            stand.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
        }

        void takeOut() {
            for (Tent.Cell cell : Tent.ROOM) {
                if (!(helper.getLevel().getBlockEntity(cell.at(helper.absolutePos(TentTests.MIDDLE), door)) instanceof net.minecraft.world.Container container)) continue;
                for (int i = 0; i < container.getContainerSize(); i++) if (container.getItem(i).is(Tent.ITEM.get()) || container.getItem(i).is(Items.RED_SHULKER_BOX)) player.getInventory().placeItemBackInInventory(container.removeItemNoUpdate(i));
            }
            for (var stand : TentFittingTests.stands(helper)) for (EquipmentSlot slot : TentPackTests.WORN) {
                ItemStack worn = stand.getItemBySlot(slot);
                if (!worn.is(Tent.ITEM.get()) && !worn.is(Items.RED_SHULKER_BOX)) continue;
                stand.setItemSlot(slot, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(worn);
            }
        }

        /** Puts a chest, a furnace or a table somewhere by hand, looking any way. */
        void placeByHand() {
            BlockPos pos = cell();
            if (!helper.getLevel().isEmptyBlock(pos)) return;
            for (ItemStack stack : player.getInventory().items) {
                if (!stack.is(Items.CHEST) && !stack.is(Items.FURNACE) && !stack.is(Items.CRAFTING_TABLE) || random.nextInt(3) > 0) continue;
                helper.getLevel().setBlock(pos, ((BlockItem) stack.getItem()).getBlock().defaultBlockState()
                    .trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(random.nextInt(4))), Block.UPDATE_ALL);
                stack.shrink(1);
                return;
            }
        }

        /** Swaps a carried stack with one in a chest, a furnace or a stand. */
        void swap() {
            int slot = random.nextInt(36);
            ItemStack mine = player.getInventory().getItem(slot);
            var stands = TentFittingTests.stands(helper);
            if (!stands.isEmpty() && random.nextInt(3) == 0) {
                if (mine.getCount() > 1) return;
                var stand = stands.get(random.nextInt(stands.size()));
                EquipmentSlot place = TentPackTests.WORN.get(random.nextInt(6));
                player.getInventory().setItem(slot, stand.getItemBySlot(place));
                stand.setItemSlot(place, mine);
            } else {
                var containers = Tent.ROOM.stream().map(cell -> helper.getLevel().getBlockEntity(cell.at(helper.absolutePos(TentTests.MIDDLE), door)))
                    .filter(net.minecraft.world.Container.class::isInstance).map(net.minecraft.world.Container.class::cast).toList();
                if (containers.isEmpty()) return;
                var container = containers.get(random.nextInt(containers.size()));
                int place = random.nextInt(container.getContainerSize());
                player.getInventory().setItem(slot, container.getItem(place));
                container.setItem(place, mine);
            }
        }

        void pickUp() {
            for (var item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(9))) {
                ItemStack rest = item.getItem().copy();
                player.getInventory().add(rest);
                if (rest.isEmpty()) item.discard();
                else item.setItem(rest);
            }
        }

        void saveAndLoad() {
            for (int i = 0; i < 36; i++) if (!player.getInventory().getItem(i).isEmpty()) player.getInventory().setItem(i, TentPackTests.reloaded(helper, player.getInventory().getItem(i)));
        }

        void door() {
            if (pitched() && hold(false)) {
                outside();
                TentTests.click(player, TentTests.cell(helper, door, 0, 1, 2), false);
            }
        }

        /** A filled shulker box, to be refused in the tent. */
        void box() {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(Items.RED_SHULKER_BOX)) stack.set(DataComponents.CONTAINER, stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() == 0
                    ? ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE))) : ItemContainerContents.EMPTY);
            }
        }

        /** Throws a tent on a cactus. That is the only thing that may take one away. */
        boolean cactus() {
            if (random.nextInt(4) > 0 || !hold(true)) return false;
            var item = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), player.getMainHandItem());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.getLevel().addFreshEntity(item);
            item.hurt(helper.getLevel().damageSources().cactus(), 9);
            player.getInventory().placeItemBackInInventory(new ItemStack(Tent.ITEM.get()));
            return true;
        }

        void step(int what) {
            boolean before = pitched();
            switch (what) {
                case 0, 1 -> pitch();
                case 2, 3 -> fold();
                case 4 -> fit();
                case 5 -> tear();
                case 6 -> breakSomething();
                case 7 -> placeByHand();
                case 8, 9, 10 -> swap();
                case 11 -> pickUp();
                case 12 -> saveAndLoad();
                case 13 -> cancelledPitch();
                case 14 -> { door(); box(); }
                default -> cactus();
            }
            if (before != pitched() || what > 3) done[what]++;
        }
    }

    private static void mixed(GameTestHelper helper, int seed) {
        var camp = new Camp(helper, seed);
        var before = tally(helper, camp.player);
        int filled = 0;
        for (int i = 0; i < 1000; i++) {
            int what = camp.random.nextInt(16), folded = camp.done[2] + camp.done[3];
            camp.step(what);
            if (camp.done[2] + camp.done[3] > folded && TentPack.filled(camp.player.getMainHandItem())) filled++;
            var now = tally(helper, camp.player);
            helper.assertTrue(now.equals(before), "seed " + seed + " step " + i + " action " + what + ": " + before + " became " + now);
            helper.assertTrue(TentTests.cloth(helper) % 56 == 0, "half a tent after step " + i);
        }
        helper.assertTrue(camp.done[0] + camp.done[1] > 15 && camp.done[2] + camp.done[3] > 10 && filled > 2, "enough happened: " + java.util.Arrays.toString(camp.done) + " filled " + filled);
        TentFittingTests.clear(helper, camp.door);
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 8, 5, 8)) helper.getLevel().setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        TentFittingTests.clear(helper, camp.door);
        helper.getLevel().getServer().getPlayerList().remove(camp.player);
    }

    @GameTest(template = "plot")
    public static void nothingIsLostOrDoubledFirst(GameTestHelper helper) {
        mixed(helper, 1);
        helper.succeed();
    }

    @GameTest(template = "plot")
    public static void nothingIsLostOrDoubledSecond(GameTestHelper helper) {
        mixed(helper, 2);
        helper.succeed();
    }

    @GameTest(template = "plot")
    public static void nothingIsLostOrDoubledThird(GameTestHelper helper) {
        mixed(helper, 3);
        helper.succeed();
    }

    @GameTest(template = "plot", batch = "explosion")
    public static void anExplosionLosesNothingInside(GameTestHelper helper) {
        var player = TentPackTests.furnished(helper, TentFittingTests.all());
        TentPackTests.fill(helper, NORTH);
        player.getInventory().clearContent();
        player.moveTo(helper.absoluteVec(new Vec3(4, 2, -20)));
        var before = tally(helper, player);
        // As in vanilla, the stand itself does not survive, but what it wears does.
        before.computeIfPresent("minecraft:armor_stand 0", (key, count) -> count > 1 ? count - 1 : null);
        Vec3 middle = Vec3.atLowerCornerOf(helper.absolutePos(TentTests.MIDDLE)).add(0, .5, 0);
        helper.getLevel().explode(null, middle.x, middle.y, middle.z, 6, Level.ExplosionInteraction.TNT);
        var after = tally(helper, player);
        // From the floor.
        after.remove("minecraft:cobblestone 0");
        helper.assertTrue(TentTests.cloth(helper) == 0 && after.equals(before), before + " became " + after);
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        TentFittingTests.done(helper, player, NORTH);
    }
}
