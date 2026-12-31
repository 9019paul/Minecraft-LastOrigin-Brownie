package dev.lastorigin.brownie;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The furniture folded into a tent item. The item carries it as plain data and nothing checks it before the tent is pitched:
 * the game throws away an item with a component it cannot read, but here a damaged or newer record must stay in the item.
 */
final class TentPack {
    /** 1: furniture. 2: with its content, which the first version would not have put back on the stand. */
    private static final int VERSION = 2;
    /** As counted by the game, which refuses to send an item of 2 MiB and shuts its owner out. */
    private static final int LIMIT = 512 * 1024;

    /** One piece: its place and turn seen with the door towards +z, and the item it goes back to. */
    record Piece(TentFitting fitting, Tent.Cell cell, float turn, ItemStack item) {}

    private static final Codec<Tent.Cell> CELL = Codec.INT.listOf(3, 3)
        .xmap(at -> new Tent.Cell(at.get(0), at.get(1), at.get(2)), cell -> List.of(cell.x(), cell.y(), cell.z()));
    private static final Codec<Piece> PIECE = RecordCodecBuilder.<Piece>create(piece -> piece.group(
        StringRepresentable.fromEnum(TentFitting::values).fieldOf("piece").forGetter(Piece::fitting),
        CELL.fieldOf("cell").forGetter(Piece::cell),
        Codec.FLOAT.fieldOf("turn").forGetter(Piece::turn),
        ItemStack.STRICT_SINGLE_ITEM_CODEC.fieldOf("item").forGetter(Piece::item)
    ).apply(piece, Piece::new)).validate(piece -> piece.fitting.accepts(piece) ? DataResult.success(piece) : DataResult.error(() -> "Not a place in the tent: " + piece));
    private static final Codec<List<Piece>> CODEC = RecordCodecBuilder.create(pack -> pack.group(
        Codec.intRange(1, VERSION).fieldOf("version").forGetter(pieces -> VERSION),
        PIECE.listOf(1, TentFitting.values().length).validate(pieces -> pieces.stream().map(Piece::fitting).distinct().count() == pieces.size()
            ? DataResult.success(pieces) : DataResult.error(() -> "The same piece twice")).fieldOf("pieces").forGetter(pieces -> pieces)
    ).apply(pack, (version, pieces) -> pieces));

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, T2Brownie.MOD_ID);
    static final Supplier<DataComponentType<CustomData>> FURNITURE = COMPONENTS.registerComponentType("tent_furniture", builder -> builder.persistent(CustomData.CODEC));

    private TentPack() {}

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }

    /**
     * A folded tent with these pieces. Without any it is the same item as a new one. Empty if they are too much to write down
     * or would not come back the same.
     */
    static Optional<ItemStack> kit(List<Piece> pieces, HolderLookup.Provider registries) {
        ItemStack kit = new ItemStack(Tent.ITEM.get());
        if (pieces.isEmpty()) return Optional.of(kit);
        return write(pieces, registries).filter(data -> data.sizeInBytes() <= LIMIT).map(data -> {
            kit.set(FURNITURE.get(), CustomData.of(data));
            return kit;
        }).filter(done -> read(done, registries).flatMap(back -> write(back, registries)).filter(record(done)::equals).isPresent());
    }

    private static Optional<CompoundTag> write(List<Piece> pieces, HolderLookup.Provider registries) {
        return CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), pieces).result().map(CompoundTag.class::cast);
    }

    private static CompoundTag record(ItemStack kit) {
        return kit.getOrDefault(FURNITURE.get(), CustomData.EMPTY).copyTag();
    }

    /** Whether anything lies in the furniture. Works without the registries, for a record that cannot be read as well. */
    static boolean filled(ItemStack kit) {
        return record(kit).getList("pieces", Tag.TAG_COMPOUND).stream()
            .anyMatch(piece -> !((CompoundTag) piece).getCompound("item").getCompound("components").getList("minecraft:container", Tag.TAG_COMPOUND).isEmpty());
    }

    /** The pieces in this tent, or empty if any part of the record is not understood. */
    static Optional<List<Piece>> read(ItemStack kit, HolderLookup.Provider registries) {
        if (!kit.has(FURNITURE.get())) return Optional.of(List.of());
        return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), record(kit)).result();
    }
}
