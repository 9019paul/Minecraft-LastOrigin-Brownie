package dev.lastorigin.brownie;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BrownieShot(boolean running) implements CustomPacketPayload {
    private static final Type<BrownieShot> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "fire"));
    private static final StreamCodec<RegistryFriendlyByteBuf, BrownieShot> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, BrownieShot::running, BrownieShot::new);
    private static final Map<ServerPlayer, Long> NEXT_SHOT = new WeakHashMap<>();

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, BrownieShot::handle);
    }

    @Override
    public Type<BrownieShot> type() {
        return TYPE;
    }

    public int interval(Player player) {
        return running && player.isSprinting() ? 5 : 8;
    }

    public static boolean available(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
            && !player.isPassenger() && !player.isSwimming() && !player.isVisuallySwimming()
            && !(player.isInWater() && !player.onGround())
            && !player.isFallFlying() && !player.isInvisible()
            && !player.isUsingItem() && BoundEquipment.equipped(player);
    }

    private static void handle(BrownieShot shot, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !available(player)) return;
        var level = player.serverLevel();
        long now = level.getGameTime();
        if (now < NEXT_SHOT.getOrDefault(player, 0L)) return;
        NEXT_SHOT.put(player, now + shot.interval(player));

        // The client supplies only the playback cadence. Resolve the target in the server world.
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player,
            entity -> entity != player && entity.isPickable() && !entity.isSpectator(), 32);
        if (hit instanceof EntityHitResult target && target.getEntity() instanceof Enemy
                && !player.isAlliedTo(target.getEntity())) {
            target.getEntity().hurt(level.damageSources().playerAttack(player), 5.0F);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
            SoundSource.PLAYERS, 0.65F, 1.45F);
        if (hit.getType() != HitResult.Type.MISS) {
            var point = hit.getLocation();
            level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 6, .06, .06, .06, .08);
        }
    }
}
