package dev.lastorigin.brownie;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BrownieShot(boolean running) implements CustomPacketPayload {
    private static final Type<BrownieShot> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "fire"));
    private static final StreamCodec<RegistryFriendlyByteBuf, BrownieShot> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, BrownieShot::running, BrownieShot::new);
    // Tagged bypasses_cooldown: shots land faster than the 10 ticks in which vanilla ignores equal damage.
    private static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "rifle"));
    // R04 balance, listed in SPEC_V0.1.md.
    private static final float DAMAGE = 3;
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
        if (context.player() instanceof ServerPlayer player) shot.fire(player);
    }

    void fire(ServerPlayer player) {
        if (!available(player) || RifleAmmo.reloading(player)) return;
        var level = player.serverLevel();
        long now = level.getGameTime();
        long next = NEXT_SHOT.getOrDefault(player, 0L);
        // Client and server ticks drift by a tick or two. Accept a slightly early shot but keep the average rate.
        if (now < next - 2) return;
        NEXT_SHOT.put(player, Math.max(now, next) + interval(player));
        float damage = RifleAmmo.wornOut(player) ? DAMAGE / 2 : DAMAGE;
        if (!RifleAmmo.spend(player)) {
            RifleAmmo.empty(player);
            return;
        }

        // The client supplies only the playback cadence. Resolve the target in the server world.
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player,
            entity -> entity != player && entity.isPickable() && !entity.isSpectator(), 32);
        if (hit instanceof EntityHitResult target) {
            // The ender dragon is hit through its body parts.
            Entity body = target.getEntity() instanceof PartEntity<?> part ? part.getParent() : target.getEntity();
            if (body instanceof Enemy && !player.isAlliedTo(body)) {
                target.getEntity().hurt(level.damageSources().source(DAMAGE_TYPE, player), damage);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
            SoundSource.PLAYERS, 0.65F, 1.45F);
        if (hit.getType() != HitResult.Type.MISS) {
            var point = hit.getLocation();
            level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 6, .06, .06, .06, .08);
        }
    }
}
