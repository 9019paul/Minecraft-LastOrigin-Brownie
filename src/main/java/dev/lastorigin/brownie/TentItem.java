package dev.lastorigin.brownie;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/** The folded tent. It is pitched away from the player with the door at the clicked block, after checking every cell. */
final class TentItem extends BlockItem {
    TentItem(Tent tent, Properties properties) {
        super(tent, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.FAIL;
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos clicked = context.getClickedPos();
        // The door is two blocks wide. Its middle goes to the edge of the clicked block nearest to the crosshair.
        Direction right = facing.getCounterClockWise();
        var hit = context.getClickLocation().subtract(clicked.getCenter());
        var doorway = new Tent.Cell(hit.x * right.getStepX() + hit.z * right.getStepZ() > 0 ? -1 : 0, 0, 2);
        BlockPos middle = clicked.subtract(doorway.at(BlockPos.ZERO, facing));
        Component problem = problem(context, player, middle, facing);
        if (problem != null) {
            if (!level.isClientSide) player.displayClientMessage(problem, true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            ((Tent) getBlock()).pitch(level, middle, facing);
            level.playSound(null, clicked, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, .7F);
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Why the tent does not fit here, or null. Nothing is changed. */
    private Component problem(BlockPlaceContext context, Player player, BlockPos middle, Direction facing) {
        Level level = context.getLevel();
        for (var cells : List.of(Tent.CELLS, Tent.ROOM)) {
            for (Tent.Cell cell : cells) {
                BlockPos pos = cell.at(middle, facing);
                if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
                        || !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())) {
                    return Component.translatable("message.lao_t2_brownie.tent_border");
                }
                BlockState state = level.getBlockState(pos);
                if (!state.canBeReplaced() || !state.getFluidState().isEmpty()) {
                    return Component.translatable("message.lao_t2_brownie.tent_blocked", state.getBlock().getName(), pos.toShortString());
                }
            }
        }
        for (int x = -3; x < 3; x++) {
            for (int z = -3; z < 3; z++) {
                BlockPos ground = new Tent.Cell(x, -1, z).at(middle, facing);
                if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
                    return Component.translatable("message.lao_t2_brownie.tent_ground", ground.toShortString());
                }
            }
        }
        for (int i = 0; i < Tent.CELLS.size(); i++) {
            BlockState cloth = getBlock().defaultBlockState().setValue(Tent.FACING, facing).setValue(Tent.PART, i);
            if (!level.isUnobstructed(cloth, Tent.CELLS.get(i).at(middle, facing), CollisionContext.of(player))) {
                return Component.translatable("message.lao_t2_brownie.tent_someone");
            }
        }
        return null;
    }
}
