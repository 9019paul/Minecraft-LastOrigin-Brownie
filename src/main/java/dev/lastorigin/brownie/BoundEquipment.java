package dev.lastorigin.brownie;

import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The server owns one stack per player. Neither inventory slots nor drop lists ever hold it. */
public final class BoundEquipment {
    private static final DeferredRegister<AttachmentType<?>> DATA =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, T2Brownie.MOD_ID);
    private static final Supplier<AttachmentType<ItemStack>> OWNED = DATA.register("bound_rifle", () ->
        AttachmentType.builder(() -> new ItemStack(T2Brownie.BOUND_RIFLE.get()))
            .serialize(ItemStack.CODEC).copyOnDeath()
            .sync((holder, to) -> holder == to, ItemStack.STREAM_CODEC).build());
    // A selection is temporary. Remembering the current slot only lets us cancel on a hotbar change.
    private static final Supplier<AttachmentType<Integer>> SELECTED = DATA.register("selection", () ->
        AttachmentType.builder(() -> -1).build());

    static void register(IEventBus bus) {
        DATA.register(bus);
        bus.addListener(BoundEquipment::packets);
        NeoForge.EVENT_BUS.addListener(BoundEquipment::login);
        NeoForge.EVENT_BUS.addListener(BoundEquipment::tick);
        NeoForge.EVENT_BUS.addListener(BoundEquipment::changedDimension);
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) player.getData(OWNED);
    }

    // The client rebuilds its player here and forgets the selection. Stow on the server too.
    private static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.setData(SELECTED, -1);
            RifleAmmo.cancel(player);
        }
    }

    /** The bound rifle. Only the server may change it. */
    public static ItemStack owned(Player player) {
        return player.getData(OWNED);
    }

    /** Saves a changed stack and sends it to its owner. */
    static void store(ServerPlayer player, ItemStack stack) {
        player.setData(OWNED, stack);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getData(SELECTED) >= 0
                && (!selected(player) || !player.isAlive() || player.isSpectator())) {
            player.setData(SELECTED, -1);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Selection(-1));
        }
    }

    public static boolean selected(Player player) {
        return player.getData(SELECTED) == player.getInventory().selected;
    }

    public static boolean legacyCard(Player player) {
        return player.getMainHandItem().is(T2Brownie.TEST_CARD.get());
    }

    static boolean equipped(Player player) {
        return (selected(player) || legacyCard(player))
            && (player.level().isClientSide || player.getData(OWNED).is(T2Brownie.BOUND_RIFLE.get()));
    }

    private static void packets(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(Selection.TYPE, Selection.CODEC, BoundEquipment::receive);
    }

    public record Selection(int slot) implements CustomPacketPayload {
        static final Type<Selection> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "selection"));
        static final StreamCodec<RegistryFriendlyByteBuf, Selection> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Selection::slot, Selection::new);
        @Override public Type<Selection> type() { return TYPE; }
    }

    private static void receive(Selection request, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            context.reply(new Selection(select(player, request.slot())));
        } else {
            context.player().setData(SELECTED, request.slot());
        }
    }

    /** Draws the rifle for the current hotbar slot. Anything else stows it. Returns the accepted slot or -1. */
    static int select(ServerPlayer player, int slot) {
        if (slot != player.getInventory().selected || !player.isAlive() || player.isSpectator()
                || !player.getData(OWNED).is(T2Brownie.BOUND_RIFLE.get())) slot = -1;
        RifleAmmo.cancel(player);
        player.setData(SELECTED, slot);
        return slot;
    }
}
