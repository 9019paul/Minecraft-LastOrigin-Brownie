package dev.lastorigin.brownie;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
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
            helper.assertTrue(record(kit).getInt("version") == 2 && record(kit).getList("pieces", Tag.TAG_COMPOUND).size() == 6, "all six written down");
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

    private static ChestBlockEntity chest(GameTestHelper helper, Direction door) {
        return (ChestBlockEntity) helper.getLevel().getBlockEntity(TentTests.cell(helper, door, 1, 0, -2));
    }

    private static AbstractFurnaceBlockEntity furnace(GameTestHelper helper, Direction door) {
        return (AbstractFurnaceBlockEntity) helper.getLevel().getBlockEntity(TentTests.cell(helper, door, 1, 0, 0));
    }

    private static CompoundTag fire(GameTestHelper helper, Direction door) {
        return furnace(helper, door).saveCustomOnly(helper.getLevel().registryAccess());
    }

    /** Something with everything an item can carry. */
    private static ItemStack special(GameTestHelper helper, Item item, int number) {
        ItemStack stack = new ItemStack(item);
        if (stack.isDamageableItem()) stack.setDamageValue(number + 1);
        else stack.setCount(Math.min(stack.getMaxStackSize(), number * 2 + 1));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("piece " + number).withStyle(ChatFormatting.GOLD));
        stack.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING), number % 3 + 1);
        return stack;
    }

    private static final List<EquipmentSlot> WORN = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);

    /** Every slot of the furniture, 27 of the chest, 3 of the furnace and 6 of the stand. */
    private static List<ItemStack> contents(GameTestHelper helper, Direction door) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < 27; i++) all.add(chest(helper, door).getItem(i).copy());
        for (int i = 0; i < 3; i++) all.add(furnace(helper, door).getItem(i).copy());
        for (EquipmentSlot slot : WORN) all.add(TentFittingTests.stands(helper).getFirst().getItemBySlot(slot).copy());
        return all;
    }

    /** Puts something else into every slot. */
    private static List<ItemStack> fill(GameTestHelper helper, Direction door) {
        var items = List.of(Items.DIAMOND_PICKAXE, Items.BREAD, Items.POTION, Items.ENDER_PEARL, Ghillie.CAPE.get(), Items.WRITTEN_BOOK, Items.SHULKER_BOX);
        for (int i = 0; i < 27; i++) if (i % 5 != 3) chest(helper, door).setItem(i, special(helper, items.get(i % items.size()), i));
        // Nothing that melts or burns, so that the furnace stays as it is.
        for (int i = 0; i < 3; i++) furnace(helper, door).setItem(i, special(helper, Items.DIAMOND, i));
        var worn = List.of(Ghillie.HOOD.get(), Ghillie.CAPE.get(), Items.NETHERITE_LEGGINGS, Items.IRON_BOOTS, Items.BOW, Items.SHIELD);
        for (int i = 0; i < 6; i++) TentFittingTests.stands(helper).getFirst().setItemSlot(WORN.get(i), special(helper, worn.get(i), i));
        return contents(helper, door);
    }

    private static boolean same(List<ItemStack> a, List<ItemStack> b) {
        return ItemStack.listMatches(a, b);
    }

    @GameTest(template = "plot")
    public static void everythingInsideComesAlong(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        var plan = plan(helper, NORTH);
        var before = fill(helper, NORTH);
        helper.assertValueEqual(before.stream().filter(stack -> !stack.isEmpty()).count(), 31L, "filled slots");
        Direction door = NORTH;
        for (Direction next : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH)) {
            ItemStack kit = fold(helper, player, door);
            helper.assertTrue(TentTests.cloth(helper) == 0 && plan(helper, door).isEmpty() && kit.is(Tent.ITEM.get()), "folded with everything in it");
            helper.assertTrue(dropped(helper).isEmpty(), "nothing dropped: " + dropped(helper));
            helper.assertValueEqual(player.getInventory().items.stream().filter(stack -> !stack.isEmpty()).count(), 1L, "stacks in the bag");
            // To the save file and over to the client.
            ItemStack kept = reloaded(helper, kit);
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            ItemStack.STREAM_CODEC.encode(buffer, kept);
            helper.assertTrue(ItemStack.matches(kit, kept) && ItemStack.matches(kit, ItemStack.STREAM_CODEC.decode(buffer)), "the same after saving and sending");
            helper.assertTrue(pitch(helper, player, kept, next) && plan(helper, next).equals(plan), "pitched");
            helper.assertTrue(same(contents(helper, next), before), "every slot as before with the door to the " + next);
            helper.assertTrue(dropped(helper).isEmpty() && player.getInventory().isEmpty(), "nothing extra");
            door = next;
        }
        // Breaking the chest gives its content once, so it really lies in there.
        player.gameMode.destroyBlock(TentTests.cell(helper, door, 1, 0, -2));
        helper.assertValueEqual(dropped(helper).stream().filter(stack -> stack.has(DataComponents.CUSTOM_NAME)).mapToInt(ItemStack::getCount).sum(),
            before.subList(0, 27).stream().mapToInt(ItemStack::getCount).sum(), "items in the broken chest");
        TentFittingTests.done(helper, player, door);
    }

    @GameTest(template = "plot")
    public static void anUnopenedLootChestIsFilledFirst(GameTestHelper helper) {
        var player = furnished(helper, List.of(Items.CHEST));
        chest(helper, NORTH).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 5);
        ItemStack kit = fold(helper, player, NORTH);
        helper.assertTrue(TentPack.filled(kit) && dropped(helper).isEmpty(), "its treasure is in the tent and nowhere else");
        pitch(helper, player, kit, NORTH);
        helper.assertTrue(!chest(helper, NORTH).isEmpty() && chest(helper, NORTH).getLootTable() == null, "and is not rolled again");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot", timeoutTicks = 700)
    public static void theFurnaceGoesOnWhereItStopped(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = furnished(helper, List.of(Items.FURNACE));
        furnace(helper, NORTH).setItem(0, new ItemStack(Items.RAW_IRON, 3));
        furnace(helper, NORTH).setItem(1, new ItemStack(Items.COAL, 2));
        helper.runAfterDelay(250, () -> {
            var fire = fire(helper, NORTH);
            int burn = fire.getInt("BurnTime"), cook = fire.getInt("CookTime");
            helper.assertTrue(burn > 1300 && burn < 1400 && cook > 40 && cook < 60 && furnace(helper, NORTH).getItem(2).getCount() == 1, "the second of three is in the fire: " + fire);
            ItemStack kit = fold(helper, player, NORTH).copy();
            // The experience of the first one comes out now. The rest follows from the furnace.
            helper.runAfterDelay(60, () -> {
                level.getEntitiesOfClass(ExperienceOrb.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(4)).forEach(ExperienceOrb::discard);
                helper.assertTrue(pitch(helper, player, reloaded(helper, kit), Direction.EAST), "pitched later");
                var again = fire(helper, Direction.EAST);
                helper.assertTrue(again.getInt("BurnTime") == burn && again.getInt("CookTime") == cook && again.getInt("CookTimeTotal") == 200, "nothing burned while it was folded: " + again);
                helper.assertTrue(level.getBlockState(furnace(helper, Direction.EAST).getBlockPos()).getValue(FurnaceBlock.LIT), "it shows its fire");
                float flame = ((AbstractFurnaceMenu) furnace(helper, Direction.EAST).createMenu(1, player.getInventory(), player)).getLitProgress();
                helper.assertTrue(Math.abs(flame - burn / 1600F) < .01F, "flame on the screen " + flame);
                helper.runAfterDelay(200 - cook + 205, () -> {
                    var furnace = furnace(helper, Direction.EAST);
                    helper.assertTrue(furnace.getItem(0).isEmpty() && furnace.getItem(2).is(Items.IRON_INGOT) && furnace.getItem(2).getCount() == 3 && furnace.getItem(1).getCount() == 1, "all three done with one piece of coal");
                    TentFittingTests.done(helper, player, Direction.EAST);
                });
            });
        });
    }

    @GameTest(template = "plot", timeoutTicks = 300)
    public static void aColdFurnaceStillWorks(GameTestHelper helper) {
        var player = furnished(helper, List.of(Items.FURNACE));
        furnace(helper, NORTH).setItem(0, new ItemStack(Items.RAW_IRON));
        pitch(helper, player, fold(helper, player, NORTH).copy(), NORTH);
        helper.assertFalse(helper.getLevel().getBlockState(furnace(helper, NORTH).getBlockPos()).getValue(FurnaceBlock.LIT), "no fire without fuel");
        furnace(helper, NORTH).setItem(1, new ItemStack(Items.COAL));
        helper.runAfterDelay(210, () -> {
            helper.assertTrue(furnace(helper, NORTH).getItem(2).is(Items.IRON_INGOT), "melted once there is fuel");
            // Experience left in the furnace comes out when the tent is folded, as when it is broken.
            var iron = helper.getLevel().getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("iron_ingot_from_smelting_raw_iron")).orElseThrow();
            for (int i = 0; i < 9; i++) furnace(helper, NORTH).setRecipeUsed(iron);
            ItemStack kit = fold(helper, player, NORTH).copy();
            var orbs = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(4));
            helper.assertValueEqual(orbs.stream().mapToInt(ExperienceOrb::getValue).sum(), 7, "experience from the furnace");
            orbs.forEach(ExperienceOrb::discard);
            pitch(helper, player, kit, NORTH);
            helper.assertTrue(fire(helper, NORTH).getCompound("RecipesUsed").isEmpty() && furnace(helper, NORTH).getItem(2).getCount() == 1, "and not a second time");
            TentFittingTests.done(helper, player, NORTH);
        });
    }

    @GameTest(template = "plot")
    public static void tentsAndFilledBoxesStayOut(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        ItemStack furnishedTent = fold(helper, player, NORTH).copy();
        pitch(helper, player, furnishedTent.copy(), NORTH);
        ItemStack box = new ItemStack(Items.RED_SHULKER_BOX), bundle = new ItemStack(Items.BUNDLE), bag = new ItemStack(Items.BUNDLE);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.STONE))));
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStack(Tent.ITEM.get()))));
        bag.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStack(Items.STONE, 9))));
        var plan = plan(helper, NORTH);
        Map<String, Consumer<ItemStack>> places = new LinkedHashMap<>();
        places.put("the chest", stack -> chest(helper, NORTH).setItem(26, stack));
        places.put("the furnace", stack -> furnace(helper, NORTH).setItem(2, stack));
        places.put("the stand", stack -> TentFittingTests.stands(helper).getFirst().setItemSlot(EquipmentSlot.OFFHAND, stack));
        places.forEach((place, put) -> {
            for (ItemStack inside : List.of(new ItemStack(Tent.ITEM.get()), furnishedTent, box, bundle)) {
                put.accept(inside.copy());
                var before = contents(helper, NORTH);
                helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && plan(helper, NORTH).equals(plan), "stays up with " + inside + " in " + place);
                helper.assertTrue(same(contents(helper, NORTH), before) && dropped(helper).isEmpty(), "nothing moved");
            }
            put.accept(ItemStack.EMPTY);
        });
        chest(helper, NORTH).setItem(0, bag.copy());
        chest(helper, NORTH).setItem(1, new ItemStack(Items.RED_SHULKER_BOX));
        var before = contents(helper, NORTH);
        ItemStack kit = fold(helper, player, NORTH).copy();
        helper.assertTrue(TentPack.filled(kit) && pitch(helper, player, kit.copy(), NORTH) && same(contents(helper, NORTH), before), "an empty box and a bundle of stones are fine");
        // The other way round: a filled tent does not go into a shulker box or a bundle, an empty or furnished one does.
        var shulker = new ShulkerBoxBlockEntity(BlockPos.ZERO, Blocks.SHULKER_BOX.defaultBlockState());
        shulker.setLevel(helper.getLevel());
        var menu = new ShulkerBoxMenu(1, player.getInventory(), shulker);
        ItemStack unreadable = kit.copy();
        CompoundTag tag = record(kit);
        tag.putInt("version", 99);
        unreadable.set(TentPack.FURNITURE.get(), CustomData.of(tag));
        for (var tent : Map.of(kit, false, unreadable, false, furnishedTent, true, new ItemStack(Tent.ITEM.get()), true).entrySet()) {
            helper.assertTrue(menu.getSlot(0).mayPlace(tent.getKey()) == tent.getValue() && shulker.canPlaceItemThroughFace(0, tent.getKey(), null) == tent.getValue(), "into a shulker box: " + tent.getValue());
            helper.assertTrue(new BundleContents.Mutable(BundleContents.EMPTY).tryInsert(tent.getKey().copy()) == (tent.getValue() ? 1 : 0), "into a bundle: " + tent.getValue());
        }
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void aDestroyedTentSpillsEverything(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = furnished(helper, TentFittingTests.all());
        var named = new ItemStack(Items.CHEST);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("supplies"));
        chest(helper, NORTH).applyComponentsFromItemStack(named);
        var before = fill(helper, NORTH);
        ItemStack kit = fold(helper, player, NORTH).copy();
        player.getInventory().clearContent();
        for (var source : List.of(level.damageSources().cactus(), level.damageSources().lava(), level.damageSources().explosion(null, null))) {
            var item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), kit.copy());
            level.addFreshEntity(item);
            item.hurt(source, 100);
            item.hurt(source, 100);
            var found = new ArrayList<>(dropped(helper));
            helper.assertTrue(found.stream().noneMatch(stack -> stack.is(Tent.ITEM.get())), "the tent is gone");
            for (ItemStack stack : before) if (!stack.isEmpty()) helper.assertTrue(found.removeIf(other -> ItemStack.matches(other, stack)), "spilled " + stack);
            helper.assertValueEqual(found.size(), 6, "the furniture and nothing else");
            for (Item piece : TentFittingTests.all()) helper.assertTrue(found.stream().filter(stack -> stack.is(piece) && stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() == 0 && !stack.has(DataComponents.BLOCK_ENTITY_DATA)).count() == 1, "one plain " + piece);
            helper.assertTrue(found.stream().filter(stack -> stack.is(Items.CHEST)).findFirst().orElseThrow().getHoverName().getString().equals("supplies"), "the chest keeps its name");
            level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TentTests.MIDDLE)).inflate(9)).forEach(ItemEntity::discard);
        }
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void tooMuchDataStaysInTheWorld(GameTestHelper helper) {
        var player = furnished(helper, List.of(Items.CHEST));
        // A chest full of armor with every enchantment there is stays far below the limit.
        var armor = new ItemStack(Items.NETHERITE_CHESTPLATE);
        helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).holders().forEach(enchantment -> armor.enchant(enchantment, 5));
        for (int i = 0; i < 27; i++) chest(helper, NORTH).setItem(i, armor.copy());
        ItemStack armory = fold(helper, player, NORTH).copy();
        helper.assertTrue(TentPack.filled(armory) && record(armory).sizeInBytes() < 256 * 1024, "size of an armory: " + record(armory).sizeInBytes());
        pitch(helper, player, armory, NORTH);
        chest(helper, NORTH).clearContent();
        var book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 0; i < 40; i++) pages.add(Filterable.passThrough(Component.literal("last origin ".repeat(80) + i)));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("orders"), "T-2", 0, pages, true));
        int fits = 0;
        ItemStack kit = ItemStack.EMPTY;
        for (int i = 0; i < 27; i++) {
            chest(helper, NORTH).setItem(i, book.copy());
            ItemStack next = fold(helper, player, NORTH).copy();
            if (next.isEmpty()) break;
            kit = next;
            fits++;
            pitch(helper, player, kit.copy(), NORTH);
        }
        helper.assertTrue(fits > 2 && fits < 27, "full books that fit: " + fits);
        int full = fits + 1;
        helper.assertTrue(TentTests.cloth(helper) == 56 && dropped(helper).isEmpty() && chest(helper, NORTH).countItem(Items.WRITTEN_BOOK) == full, "one more and the tent stays up with all of them");
        // More than a stack, as another mod may allow, cannot be written down either.
        chest(helper, NORTH).clearContent();
        chest(helper, NORTH).setItem(0, new ItemStack(Items.STONE));
        chest(helper, NORTH).getItem(0).setCount(200);
        helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && chest(helper, NORTH).getItem(0).getCount() == 200, "200 stones in one slot stay");
        // The largest one still reaches the client, which gives up at four times the limit.
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        ItemStack.STREAM_CODEC.encode(buffer, kit);
        helper.assertTrue(ItemStack.matches(kit, ItemStack.STREAM_CODEC.decode(buffer)), "sent to the client");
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
        // A record of the first version had no content.
        ItemStack old = fold(helper, player, NORTH).copy();
        CompoundTag first = record(old);
        first.putInt("version", 1);
        old.set(TentPack.FURNITURE.get(), CustomData.of(first));
        helper.assertTrue(pitch(helper, player, old, NORTH) && plan(helper, NORTH).size() == 7, "a tent from before still works");
        var content = fill(helper, NORTH);
        ItemStack good = fold(helper, player, NORTH).copy();
        Map<String, Consumer<CompoundTag>> damage = new LinkedHashMap<>();
        damage.put("a newer version", tag -> tag.putInt("version", 3));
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
        for (int i : new int[]{2, 4, 5}) {
            damage.put("something of a missing mod in piece " + i, tag -> stored(tag, i).getCompound(0).getCompound("item").putString("id", "gone:gone"));
            damage.put("a slot that does not exist in piece " + i, tag -> stored(tag, i).getCompound(0).putInt("slot", 27));
        }
        damage.put("something in the crafting table", tag -> pieces(tag).getCompound(3).getCompound("item").put("components", pieces(tag).getCompound(2).getCompound("item").getCompound("components").copy()));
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
        helper.assertTrue(pitch(helper, player, good, NORTH) && plan(helper, NORTH).size() == 7 && same(contents(helper, NORTH), content), "the undamaged one works");
        TentFittingTests.done(helper, player, NORTH);
    }

    private static ListTag stored(CompoundTag tag, int piece) {
        return pieces(tag).getCompound(piece).getCompound("item").getCompound("components").getList("minecraft:container", Tag.TAG_COMPOUND);
    }

    private static ListTag pieces(CompoundTag tag) {
        return tag.getList("pieces", Tag.TAG_COMPOUND);
    }

    @GameTest(template = "plot")
    public static void nothingIsDoubledWhenPlacementFails(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        var plan = plan(helper, NORTH);
        var content = fill(helper, NORTH);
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
        helper.assertTrue(pitch(helper, player, kit.copy(), NORTH) && plan(helper, NORTH).equals(plan) && same(contents(helper, NORTH), content), "a pig in the passage does not matter");
        helper.assertTrue(fold(helper, player, NORTH).isEmpty() && TentTests.cloth(helper) == 56 && plan(helper, NORTH).equals(plan), "but it is not folded in");
        pig.discard();
        fold(helper, player, NORTH);
        // A piece that another mod keeps out is handed over.
        Consumer<EntityJoinLevelEvent> noStands = event -> { if (event.getEntity().getType() == EntityType.ARMOR_STAND && event.getLevel() == helper.getLevel()) event.setCanceled(true); };
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, noStands);
        pitch(helper, player, kit.copy(), NORTH);
        NeoForge.EVENT_BUS.unregister(noStands);
        helper.assertTrue(TentTests.cloth(helper) == 56 && plan(helper, NORTH).size() == 6 && player.getInventory().countItem(Items.ARMOR_STAND) == 1, "the stand goes to the player");
        helper.assertTrue(content.subList(30, 36).stream().allMatch(stack -> player.getInventory().contains(stack)) && dropped(helper).isEmpty(), "with everything it wore");
        helper.assertTrue(player.getInventory().items.stream().filter(stack -> !stack.isEmpty()).count() == 7, "and nothing twice");
        TentFittingTests.done(helper, player, NORTH);
    }

    @GameTest(template = "plot")
    public static void repeatedClicksAndCreativeMode(GameTestHelper helper) {
        var player = furnished(helper, TentFittingTests.all());
        var content = fill(helper, NORTH);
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
        helper.assertTrue(plan(helper, NORTH).size() == 7 && dropped(helper).size() == 1 && record(dropped(helper).getFirst()).isEmpty() && same(contents(helper, NORTH), content), "every piece once, with what was in it");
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
