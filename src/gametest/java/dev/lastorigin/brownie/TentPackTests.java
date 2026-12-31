package dev.lastorigin.brownie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Folding a tent with its furniture and pitching it again. Run with {@code gradlew runGameTestServer}. Not part of the mod JAR. */
@GameTestHolder(T2Brownie.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TentPackTests {
    private static final Direction NORTH = Direction.NORTH;

    /** A pitched tent with these pieces and a player in front of it with empty hands. */
    private static ServerPlayer furnished(GameTestHelper helper, List<Item> items) {
        var player = TentFittingTests.inTent(helper, NORTH);
        TentFittingTests.carry(player, items);
        TentFittingTests.fit(helper, player, NORTH);
        helper.assertValueEqual(TentFittingTests.count(player), 0, "fitted");
        return player;
    }

    /** Sneaks and clicks the front from outside. Returns the tent the player holds then. */
    private static ItemStack fold(GameTestHelper helper, ServerPlayer player, Direction door) {
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        player.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, door, 0, 0, 5)));
        TentTests.click(player, TentTests.cell(helper, door, 0, 1, 2), true);
        return player.getMainHandItem();
    }

    private static List<ItemStack> dropped(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(9)).stream().map(ItemEntity::getItem).toList();
    }

    /** The furniture that stands in its places, seen with the door towards +z. */
    private static Map<String, String> plan(GameTestHelper helper, Direction door) {
        Map<String, String> plan = new LinkedHashMap<>();
        for (Tent.Cell cell : Tent.ROOM) {
            BlockState state = helper.getLevel().getBlockState(cell.at(helper.absolutePos(TentTests.MIDDLE), door));
            if (state.isAir()) continue;
            var facing = state.getOptionalValue(ChestBlock.FACING).map(way -> (way.get2DDataValue() - door.get2DDataValue() + 4) % 4 + "").orElse("-");
            plan.put(cell.toString(), state.getBlock() + " " + facing + (state.hasProperty(BedBlock.PART) ? state.getValue(BedBlock.PART) : ""));
        }
        for (var stand : TentFittingTests.stands(helper)) {
            Vec3 at = stand.position().subtract(Vec3.atLowerCornerOf(helper.absolutePos(TentTests.MIDDLE))).yRot((float) Math.toRadians(door.toYRot()));
            plan.put("stand", String.format("%.2f %.2f %.2f turned %.0f", at.x, at.y, at.z, Mth.positiveModulo(stand.getYRot() - door.toYRot(), 360)));
        }
        return plan;
    }

    private static CompoundTag record(ItemStack kit) {
        return kit.getOrDefault(TentPack.FURNITURE.get(), CustomData.EMPTY).copyTag();
    }

    /** Through the save file and back. */
    private static ItemStack reloaded(GameTestHelper helper, ItemStack stack) {
        var registries = helper.getLevel().registryAccess();
        return ItemStack.parseOptional(registries, (CompoundTag) stack.save(registries));
    }

    private static boolean pitch(GameTestHelper helper, ServerPlayer player, ItemStack kit, Direction door) {
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        return TentTests.pitch(helper, player, door, 0);
    }

    @GameTest(template = "plot")
    public static void everythingComesAlongInEveryDirection(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        var plan = plan(helper, NORTH);
        helper.assertValueEqual(plan.size(), 7, "six pieces, the bag in two halves");
        Direction door = NORTH;
        ItemStack first = null;
        for (Direction next : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.SOUTH)) {
            ItemStack kit = fold(helper, player, door);
            helper.assertTrue(kit.is(Tent.ITEM.get()) && kit.getCount() == 1 && TentTests.cloth(helper) == 0, "folded with the door to the " + door);
            helper.assertTrue(plan(helper, door).isEmpty() && dropped(helper).isEmpty() && TentFittingTests.count(player) == 0, "nothing left behind and nothing dropped");
            helper.assertTrue(record(kit).getInt("version") == 1 && record(kit).getList("pieces", Tag.TAG_COMPOUND).size() == 6, "all six written down");
            if (first == null) first = kit.copy();
            helper.assertTrue(ItemStack.matches(first, kit), "the record does not depend on the direction");
            kit = reloaded(helper, kit);
            helper.assertTrue(ItemStack.matches(first, kit), "the record survives saving");
            helper.assertTrue(pitch(helper, player, kit, next), "pitched with the door to the " + next);
            helper.assertTrue(plan(helper, next).equals(plan), "the same room with the door to the " + next + ": " + plan(helper, next));
            helper.assertTrue(TentTests.cloth(helper) == 56 && dropped(helper).isEmpty() && player.getInventory().isEmpty(), "one tent, nothing extra");
            door = next;
        }
        // The head of the bag is a real one: it is linked to its foot.
        player.gameMode.destroyBlock(TentTests.cell(helper, door, -2, 0, 0));
        helper.assertTrue(TentFittingTests.at(helper, door, -2, -1).isAir() && dropped(helper).size() == 1, "the bag is one piece");
        TentFittingTests.done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void onlyWhatStandsInItsPlace(GameTestHelper helper) {
        var level = helper.getLevel();
        for (Item item : TentFittingTests.all()) {
            var player = furnished(helper, List.of(item));
            var plan = plan(helper, NORTH);
            ItemStack kit = fold(helper, player, NORTH);
            helper.assertTrue(TentTests.cloth(helper) == 0 && record(kit).getList("pieces", Tag.TAG_COMPOUND).size() == 1 && dropped(helper).isEmpty(), "folded with only " + item);
            helper.assertTrue(pitch(helper, player, kit, NORTH) && plan(helper, NORTH).equals(plan), "only " + item + " comes back");
            TentFittingTests.clear(helper, NORTH);
            // An empty tent is the same item as a new one, so older tents and folded ones do not differ.
            helper.assertTrue(ItemStack.matches(fold(helper, player, NORTH), new ItemStack(Tent.ITEM.get())), "an empty tent carries no record");
            RifleTests.leave(helper, player);
        }
        // Blocks and stands in other places are not part of the tent.
        var player = furnished(helper, List.of(Items.CHEST, Items.ARMOR_STAND));
        BlockPos other = TentTests.cell(helper, NORTH, -1, 0, -2), wrong = TentTests.cell(helper, NORTH, 1, 0, 0);
        level.setBlock(other, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(wrong, Blocks.SMOKER.defaultBlockState(), Block.UPDATE_ALL);
        ((ChestBlockEntity) level.getBlockEntity(other)).setItem(3, new ItemStack(Items.DIAMOND, 5));
        var guest = EntityType.ARMOR_STAND.create(level);
        guest.setPos(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, -2, 0, 1)));
        guest.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        level.addFreshEntity(guest);
        ItemStack kit = fold(helper, player, NORTH);
        helper.assertValueEqual(record(kit).getList("pieces", Tag.TAG_COMPOUND).size(), 2, "pieces in the tent");
        helper.assertTrue(level.getBlockEntity(other) instanceof ChestBlockEntity kept && kept.getItem(3).getCount() == 5 && level.getBlockState(wrong).is(Blocks.SMOKER), "the other blocks stay");
        helper.assertTrue(TentFittingTests.stands(helper).equals(List.of(guest)) && guest.hasItemInSlot(EquipmentSlot.HEAD) && dropped(helper).isEmpty(), "the other stand stays");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void namesAndTurnsAreKept(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = furnished(helper, List.of(Items.ARMOR_STAND));
        // Placed by hand in the right places, but looking another way.
        level.setBlock(TentTests.cell(helper, NORTH, 1, 0, -2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(TentTests.cell(helper, NORTH, 1, 0, 0), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH).setValue(FurnaceBlock.LIT, true), Block.UPDATE_ALL);
        var named = new ItemStack(Items.CHEST);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("supplies"));
        level.getBlockEntity(TentTests.cell(helper, NORTH, 1, 0, -2)).applyComponentsFromItemStack(named);
        var stand = TentFittingTests.stands(helper).getFirst();
        stand.setCustomName(Component.literal("Leona"));
        stand.setYRot(-50);
        ItemStack kit = reloaded(helper, fold(helper, player, NORTH));
        helper.assertTrue(pitch(helper, player, kit, Direction.EAST), "pitched to another side");
        BlockPos chest = TentTests.cell(helper, Direction.EAST, 1, 0, -2);
        helper.assertTrue(level.getBlockState(chest).getValue(ChestBlock.FACING) == Direction.EAST && level.getBlockState(chest).getValue(ChestBlock.TYPE) == ChestType.SINGLE, "the chest looks at the door");
        helper.assertValueEqual(((ChestBlockEntity) level.getBlockEntity(chest)).getDisplayName().getString(), "supplies", "name of the chest");
        BlockState furnace = level.getBlockState(TentTests.cell(helper, Direction.EAST, 1, 0, 0));
        helper.assertTrue(furnace.getValue(FurnaceBlock.FACING) == Direction.WEST && !furnace.getValue(FurnaceBlock.LIT), "the furnace looks away from the door, without fire");
        stand = TentFittingTests.stands(helper).getFirst();
        helper.assertTrue(stand.getCustomName().getString().equals("Leona") && Math.abs(Mth.wrapDegrees(stand.getYRot() - 40)) < .1F, "the stand keeps its name and turn " + stand.getYRot());
        TentFittingTests.done(helper, player, Direction.EAST);
    }

    @GameTest(template = "plot")
    public static void filledFurnitureKeepsTheTentUp(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = furnished(helper, TentFittingTests.all());
        var chest = (ChestBlockEntity) level.getBlockEntity(TentTests.cell(helper, NORTH, 1, 0, -2));
        var furnace = (AbstractFurnaceBlockEntity) level.getBlockEntity(TentTests.cell(helper, NORTH, 1, 0, 0));
        var stand = TentFittingTests.stands(helper).getFirst();
        var plan = plan(helper, NORTH);
        Map<String, Consumer<ItemStack>> places = new LinkedHashMap<>();
        for (int slot : new int[]{0, 13, 26}) places.put("chest " + slot, stack -> chest.setItem(slot, stack));
        for (int slot = 0; slot < 3; slot++) { int s = slot; places.put("furnace " + slot, stack -> furnace.setItem(s, stack)); }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            places.put("stand " + slot, stack -> stand.setItemSlot(slot, stack));
        }
        places.forEach((place, put) -> {
            put.accept(new ItemStack(Items.DIAMOND_HELMET));
            helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && plan(helper, NORTH).equals(plan), "stays up with something in " + place);
            helper.assertTrue(dropped(helper).isEmpty(), "nothing dropped from " + place);
            put.accept(ItemStack.EMPTY);
        });
        helper.assertTrue(chest.isEmpty() && furnace.isEmpty(), "emptied again");
        // Experience left in the furnace comes out, as when it is broken.
        var iron = level.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("iron_ingot_from_smelting_raw_iron")).orElseThrow();
        for (int i = 0; i < 10; i++) furnace.setRecipeUsed(iron);
        helper.assertTrue(record(fold(helper, player, NORTH)).getList("pieces", Tag.TAG_COMPOUND).size() == 6 && TentTests.cloth(helper) == 0, "folds once everything is empty");
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(4));
        helper.assertValueEqual(orbs.stream().mapToInt(ExperienceOrb::getValue).sum(), 7, "experience from the furnace");
        orbs.forEach(ExperienceOrb::discard);
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void openFurnitureKeepsTheTentUp(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = furnished(helper, List.of(Items.CHEST, Items.FURNACE, Items.CRAFTING_TABLE));
        var guest = RifleTests.shooter(helper, GameType.SURVIVAL);
        guest.moveTo(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, 0, 0, 4)));
        BlockPos chest = TentTests.cell(helper, NORTH, 1, 0, -2);
        for (BlockPos pos : List.of(chest, TentTests.cell(helper, NORTH, 1, 0, 0))) {
            guest.openMenu((MenuProvider) level.getBlockEntity(pos));
            helper.assertTrue(guest.containerMenu != guest.inventoryMenu, "opened");
            helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56, "stays up while " + level.getBlockState(pos).getBlock() + " is open");
            guest.closeContainer();
        }
        // One half of a double chest that reaches out of its place.
        BlockPos half = TentTests.cell(helper, NORTH, 0, 0, -2);
        Direction towards = Direction.getNearest(Vec3.atLowerCornerOf(half.subtract(chest)));
        for (var part : Map.of(chest, ChestType.LEFT, half, ChestType.RIGHT).entrySet()) {
            level.setBlock(part.getKey(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, towards.getCounterClockWise()).setValue(ChestBlock.TYPE, part.getValue()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        guest.openMenu(level.getBlockState(half).getMenuProvider(level, half));
        helper.assertValueEqual(guest.containerMenu.slots.size(), 90, "slots of a double chest");
        helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56, "stays up while the double chest is open");
        guest.closeContainer();
        ((ChestBlockEntity) level.getBlockEntity(half)).setItem(0, new ItemStack(Items.DIAMOND, 7));
        ItemStack kit = fold(helper, player, NORTH);
        helper.assertTrue(TentTests.cloth(helper) == 0 && record(kit).getList("pieces", Tag.TAG_COMPOUND).size() == 3, "folded");
        helper.assertTrue(level.getBlockState(half).getValue(ChestBlock.TYPE) == ChestType.SINGLE && ((ChestBlockEntity) level.getBlockEntity(half)).getItem(0).getCount() == 7, "the other half stays with its content");
        helper.assertTrue(dropped(helper).isEmpty(), "nothing dropped");
        TentFittingTests.clear(helper, NORTH);
        RifleTests.leave(helper, guest);
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void unreadableRecordsStayInTheItem(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        ItemStack good = fold(helper, player, NORTH).copy();
        Map<String, Consumer<CompoundTag>> damage = new LinkedHashMap<>();
        damage.put("a newer version", tag -> tag.putInt("version", 2));
        damage.put("no version", tag -> tag.remove("version"));
        damage.put("no pieces", tag -> tag.remove("pieces"));
        damage.put("an empty list", tag -> tag.put("pieces", new ListTag()));
        damage.put("text instead of pieces", tag -> tag.putString("pieces", "chest"));
        damage.put("the same piece twice", tag -> pieces(tag).set(1, pieces(tag).getCompound(0).copy()));
        damage.put("a seventh piece", tag -> pieces(tag).add(pieces(tag).getCompound(0).copy()));
        for (int i = 0; i < 6; i++) {
            int n = i;
            damage.put("an unknown piece " + i, tag -> pieces(tag).getCompound(n).putString("piece", "cannon"));
            damage.put("no kind of piece " + i, tag -> pieces(tag).getCompound(n).remove("piece"));
            damage.put("another place " + i, tag -> pieces(tag).getCompound(n).getIntArray("cell")[1] = 5);
            damage.put("half a place " + i, tag -> pieces(tag).getCompound(n).putIntArray("cell", new int[]{1, 0}));
            damage.put("no place " + i, tag -> pieces(tag).getCompound(n).remove("cell"));
            damage.put("a turn that does not exist " + i, tag -> pieces(tag).getCompound(n).put("turn", FloatTag.valueOf(n == 5 ? 400 : 45)));
            damage.put("text as turn " + i, tag -> pieces(tag).getCompound(n).put("turn", StringTag.valueOf("left")));
            damage.put("no item " + i, tag -> pieces(tag).getCompound(n).remove("item"));
            damage.put("another item " + i, tag -> pieces(tag).getCompound(n).getCompound("item").putString("id", "minecraft:tnt"));
            damage.put("an item of a missing mod " + i, tag -> pieces(tag).getCompound(n).getCompound("item").putString("id", "gone:gone"));
        }
        damage.forEach((what, change) -> {
            CompoundTag tag = record(good);
            change.accept(tag);
            helper.assertFalse(tag.equals(record(good)), "changed: " + what);
            ItemStack bad = good.copy();
            bad.set(TentPack.FURNITURE.get(), CustomData.of(tag));
            helper.assertTrue(ItemStack.matches(bad, reloaded(helper, bad)), "the game keeps an item with " + what);
            helper.assertFalse(pitch(helper, player, bad, NORTH), "pitched with " + what);
            helper.assertTrue(TentTests.cloth(helper) == 0 && plan(helper, NORTH).isEmpty() && record(player.getMainHandItem()).equals(tag), "nothing happens with " + what);
            List<Component> lines = new ArrayList<>();
            bad.getItem().appendHoverText(bad, Item.TooltipContext.of(helper.getLevel()), lines, net.minecraft.world.item.TooltipFlag.NORMAL);
            helper.assertValueEqual(lines.size(), 1, "lines about " + what);
        });
        helper.assertTrue(pitch(helper, player, good, NORTH) && plan(helper, NORTH).size() == 7, "the undamaged one works");
        TentFittingTests.done(helper, player, NORTH);
    }

    private static ListTag pieces(CompoundTag tag) {
        return tag.getList("pieces", Tag.TAG_COMPOUND);
    }

    @GameTest(template = "plot")
    public static void nothingIsDoubledWhenPlacementFails(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        var plan = plan(helper, NORTH);
        ItemStack kit = fold(helper, player, NORTH).copy();
        Consumer<BlockEvent.EntityMultiPlaceEvent> protection = event -> { if (event.getEntity() == player) event.setCanceled(true); };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, protection);
        boolean pitched = pitch(helper, player, kit.copy(), NORTH);
        NeoForge.EVENT_BUS.unregister(protection);
        helper.assertTrue(!pitched && TentTests.cloth(helper) == 0 && plan(helper, NORTH).isEmpty() && dropped(helper).isEmpty(), "another mod forbids it: nothing appears");
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), kit), "the tent keeps its furniture");
        // Someone in the place of a piece, and someone who is not in the way.
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(0, 2, 0));
        for (int[] spot : new int[][]{{1, -1}, {1, 1}}) {
            pig.setPos(Vec3.atBottomCenterOf(TentTests.cell(helper, NORTH, spot[0], 0, spot[1])));
            helper.assertFalse(pitch(helper, player, kit.copy(), NORTH), "a pig in the way");
            helper.assertTrue(TentTests.cloth(helper) == 0 && plan(helper, NORTH).isEmpty() && ItemStack.matches(player.getMainHandItem(), kit), "nothing happens");
        }
        pig.setPos(Vec3.atLowerCornerOf(helper.absolutePos(TentTests.MIDDLE)));
        helper.assertTrue(pitch(helper, player, kit.copy(), NORTH) && plan(helper, NORTH).equals(plan), "a pig in the passage does not matter");
        helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && plan(helper, NORTH).equals(plan), "but it is not folded in");
        pig.discard();
        fold(helper, player, NORTH);
        // A piece that another mod keeps out is handed over.
        Consumer<EntityJoinLevelEvent> noStands = event -> { if (event.getEntity().getType() == EntityType.ARMOR_STAND && event.getLevel() == helper.getLevel()) event.setCanceled(true); };
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, noStands);
        pitch(helper, player, kit.copy(), NORTH);
        NeoForge.EVENT_BUS.unregister(noStands);
        helper.assertTrue(TentTests.cloth(helper) == 56 && plan(helper, NORTH).size() == 6 && player.getInventory().countItem(Items.ARMOR_STAND) == 1, "the stand goes to the player");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void repeatedClicksAndCreativeMode(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        ItemStack kit = fold(helper, player, NORTH).copy();
        // The same click once more, with the tent in hand and with an empty one.
        TentTests.click(player, TentTests.cell(helper, NORTH, 0, 1, 2), true);
        player.getInventory().selected = 1;
        TentTests.click(player, TentTests.cell(helper, NORTH, 0, 1, 2), true);
        helper.assertTrue(player.getInventory().countItem(Tent.ITEM.get()) == 1 && dropped(helper).isEmpty(), "one tent");
        player.getInventory().selected = 0;
        pitch(helper, player, kit.copy(), NORTH);
        helper.assertTrue(player.getInventory().isEmpty(), "used up");
        // Taken apart by a break right after pitching: the furniture is in the world, the tent is empty.
        player.gameMode.destroyBlock(TentTests.cell(helper, NORTH, -3, 1, 0));
        helper.assertTrue(plan(helper, NORTH).size() == 7 && dropped(helper).size() == 1 && record(dropped(helper).getFirst()).isEmpty(), "every piece once");
        TentFittingTests.clear(helper, NORTH);
        // A creative player keeps the tent, as with any block, and does not collect a second one like it.
        player.setGameMode(GameType.CREATIVE);
        pitch(helper, player, kit.copy(), NORTH);
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), kit) && plan(helper, NORTH).size() == 7, "pitched in creative mode");
        player.getInventory().setItem(5, player.getMainHandItem().copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        TentTests.click(player, TentTests.cell(helper, NORTH, 0, 1, 2), true);
        helper.assertTrue(TentTests.cloth(helper) == 0 && plan(helper, NORTH).isEmpty() && player.getInventory().countItem(Tent.ITEM.get()) == 1, "folded in creative mode");
        // An empty tent in the bag is not like a furnished one.
        pitch(helper, player, kit.copy(), NORTH);
        player.getInventory().setItem(5, new ItemStack(Tent.ITEM.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        TentTests.click(player, TentTests.cell(helper, NORTH, 0, 1, 2), true);
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), kit), "the furnished one is not thrown away");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void bagsLyingAcrossAreNotFurniture(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = TentFittingTests.inTent(helper, NORTH);
        // One foot in the place of a foot and another head in the place of a head, each belonging to a bag across the passage.
        Direction out = Direction.getNearest(Vec3.atLowerCornerOf(TentTests.cell(helper, NORTH, -1, 0, 0).subtract(TentTests.cell(helper, NORTH, -2, 0, 0))));
        BlockState bag = SleepingBag.BLOCK.get().defaultBlockState();
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(TentTests.cell(helper, NORTH, -2, 0, 0), bag.setValue(BedBlock.FACING, out).setValue(BedBlock.PART, BedPart.FOOT), quiet);
        level.setBlock(TentTests.cell(helper, NORTH, -1, 0, 0), bag.setValue(BedBlock.FACING, out).setValue(BedBlock.PART, BedPart.HEAD), quiet);
        level.setBlock(TentTests.cell(helper, NORTH, -2, 0, -1), bag.setValue(BedBlock.FACING, out.getOpposite()).setValue(BedBlock.PART, BedPart.HEAD), quiet);
        level.setBlock(TentTests.cell(helper, NORTH, -1, 0, -1), bag.setValue(BedBlock.FACING, out.getOpposite()).setValue(BedBlock.PART, BedPart.FOOT), quiet);
        var before = TentFittingTests.room(helper, NORTH);
        ItemStack kit = fold(helper, player, NORTH);
        helper.assertTrue(TentTests.cloth(helper) == 0 && ItemStack.matches(kit, new ItemStack(Tent.ITEM.get())), "an empty tent");
        helper.assertTrue(TentFittingTests.room(helper, NORTH).equals(before) && dropped(helper).isEmpty(), "both bags stay whole");
        TentFittingTests.done(helper, player, NORTH);
    }
}
