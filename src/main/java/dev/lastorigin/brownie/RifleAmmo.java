package dev.lastorigin.brownie;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Magazine, reload and wear rules. Only the server changes the counts; the owner's client reads synced copies. */
public final class RifleAmmo {
    // R04, R05 and R10 balance, listed in SPEC_V0.1.md.
    public static final int CAPACITY = 30;
    public static final int RELOAD_TICKS = 40;
    public static final int DURABILITY = 1500;
    /** Shots mended by one iron ingot. */
    static final int SERVICE = DURABILITY / 4;

    private static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, T2Brownie.MOD_ID);
    private static final Supplier<DataComponentType<Integer>> LOADED = COMPONENTS.registerComponentType("loaded",
        builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private static final DeferredRegister<AttachmentType<?>> DATA =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, T2Brownie.MOD_ID);
    // Game time at which the current reload finishes. Present only while reloading and never saved,
    // so leaving the world cancels it.
    private static final Supplier<AttachmentType<Long>> RELOAD = DATA.register("reload", () ->
        AttachmentType.builder(() -> 0L).sync((holder, to) -> holder == to, ByteBufCodecs.VAR_LONG).build());

    private RifleAmmo() {}

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        DATA.register(bus);
        bus.addListener(RifleAmmo::packets);
        NeoForge.EVENT_BUS.addListener(RifleAmmo::tick);
    }

    /** A rifle that has never been fired carries a full magazine. */
    public static int loaded(Player player) {
        return Math.min(CAPACITY, BoundEquipment.owned(player).getOrDefault(LOADED.get(), CAPACITY));
    }

    static void setLoaded(ServerPlayer player, int count) {
        ItemStack rifle = BoundEquipment.owned(player);
        rifle.set(LOADED.get(), count);
        BoundEquipment.store(player, rifle);
    }

    /** Remaining durability from 1 to 0. */
    public static float condition(Player player) {
        ItemStack rifle = BoundEquipment.owned(player);
        return 1 - rifle.getDamageValue() / (float) rifle.getMaxDamage();
    }

    /** At zero durability the bound rifle stays usable at half damage, because it cannot be replaced. */
    static boolean wornOut(Player player) {
        ItemStack rifle = BoundEquipment.owned(player);
        return rifle.getDamageValue() >= rifle.getMaxDamage();
    }

    /** Mends a quarter of the full durability. Returns false if there is nothing to mend. */
    static boolean service(ServerPlayer player) {
        ItemStack rifle = BoundEquipment.owned(player);
        if (rifle.getDamageValue() == 0) return false;
        rifle.setDamageValue(Math.max(0, rifle.getDamageValue() - SERVICE));
        BoundEquipment.store(player, rifle);
        return true;
    }

    public static boolean reloading(Player player) {
        return player.hasData(RELOAD);
    }

    /** Spends one loaded round and one point of durability. Creative players lose neither, as with vanilla bows. */
    static boolean spend(ServerPlayer player) {
        if (player.hasInfiniteMaterials()) return true;
        int count = loaded(player);
        if (count == 0) return false;
        ItemStack rifle = BoundEquipment.owned(player);
        if (!wornOut(player)) {
            // Not hurtAndBreak, which would destroy the only rifle the player can have.
            rifle.setDamageValue(rifle.getDamageValue() + 1);
            if (wornOut(player)) tell(player, "worn_out");
        }
        setLoaded(player, count - 1);
        return true;
    }

    /** Rounds in the 36 inventory slots and the off hand. One item is one round. */
    public static int reserve(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (isAmmo(stack)) count += stack.getCount();
        for (ItemStack stack : player.getInventory().offhand) if (isAmmo(stack)) count += stack.getCount();
        return count;
    }

    private static boolean isAmmo(ItemStack stack) {
        return stack.is(T2Brownie.RIFLE_AMMO.get());
    }

    private static int take(ServerPlayer player, int wanted) {
        int left = wanted;
        for (var slots : java.util.List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : slots) {
                if (left == 0 || !isAmmo(stack)) continue;
                int part = Math.min(left, stack.getCount());
                stack.shrink(part);
                left -= part;
            }
        }
        player.getInventory().setChanged();
        return wanted - left;
    }

    static void start(ServerPlayer player) {
        if (!BrownieShot.available(player) || reloading(player)) return;
        if (loaded(player) >= CAPACITY) {
            tell(player, "full");
        } else if (!player.hasInfiniteMaterials() && reserve(player) == 0) {
            tell(player, "no_ammo");
        } else {
            player.setData(RELOAD, player.level().getGameTime() + RELOAD_TICKS);
            sound(player, SoundEvents.CROSSBOW_LOADING_START.value(), 1);
        }
    }

    static void cancel(ServerPlayer player) {
        if (reloading(player)) player.removeData(RELOAD);
    }

    static void empty(ServerPlayer player) {
        sound(player, SoundEvents.DISPENSER_FAIL, 1.6F);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !reloading(player)) return;
        if (!BrownieShot.available(player)) {
            cancel(player);
        } else if (player.level().getGameTime() >= player.getData(RELOAD)) {
            finish(player);
        }
    }

    // Rounds leave the inventory and enter the magazine in the same tick, so a cancelled reload costs nothing.
    private static void finish(ServerPlayer player) {
        cancel(player);
        int missing = CAPACITY - loaded(player);
        int added = player.hasInfiniteMaterials() ? missing : take(player, missing);
        if (added == 0) {
            tell(player, "no_ammo");
            return;
        }
        setLoaded(player, loaded(player) + added);
        sound(player, SoundEvents.CROSSBOW_LOADING_END.value(), 1);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, .7F, pitch);
    }

    private static void tell(ServerPlayer player, String id) {
        player.displayClientMessage(Component.translatable("message.lao_t2_brownie." + id), true);
    }

    private static void packets(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Reload.TYPE, Reload.CODEC, RifleAmmo::receive);
    }

    private static void receive(Reload request, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) start(player);
    }

    public record Reload() implements CustomPacketPayload {
        static final Type<Reload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "reload"));
        static final StreamCodec<RegistryFriendlyByteBuf, Reload> CODEC = StreamCodec.unit(new Reload());
        @Override public Type<Reload> type() { return TYPE; }
    }
}
