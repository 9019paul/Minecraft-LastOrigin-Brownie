package dev.lastorigin.brownie;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A bed that lies flat on the ground. Placing, sleeping, skipping the night and respawning are vanilla bed behavior.
 * Unlike a bed, one that was picked up has to be slept in again, even when it returns to the same spot.
 */
public final class SleepingBag extends BedBlock {
    private static final MapCodec<BedBlock> CODEC = simpleCodec(SleepingBag::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(T2Brownie.MOD_ID);
    static final DeferredBlock<SleepingBag> BLOCK = BLOCKS.registerBlock("sleeping_bag", SleepingBag::new,
        Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.WOOL).strength(.2F).noOcclusion()
            .ignitedByLava().pushReaction(PushReaction.DESTROY));
    static final DeferredItem<Item> ITEM = T2Brownie.ITEMS.register("sleeping_bag",
        () -> new BedItem(BLOCK.get(), new Item.Properties().stacksTo(1)));

    private SleepingBag(Properties properties) {
        super(DyeColor.GREEN, properties);
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    @Override
    public MapCodec<BedBlock> codec() {
        return CODEC;
    }

    // Vanilla beds are drawn by a block entity. This one is an ordinary block model.
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // No springs: falls hurt as on the ground, and nobody bounces.
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 1, entity.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (next.is(this) || state.getValue(PART) != BedPart.HEAD || !(level instanceof ServerLevel server)) return;
        clearSpawn(server, pos, Component.translatable("message.lao_t2_brownie.spawn_lost"));
    }

    /** Takes the respawn point back from everyone who slept with their head here, and tells them. */
    static void clearSpawn(ServerLevel level, BlockPos head, Component message) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            // A point set by command does not depend on the bag.
            if (head.equals(player.getRespawnPosition()) && level.dimension() == player.getRespawnDimension()
                    && !player.isRespawnForced()) {
                player.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
                player.sendSystemMessage(message);
            }
        }
    }
}
