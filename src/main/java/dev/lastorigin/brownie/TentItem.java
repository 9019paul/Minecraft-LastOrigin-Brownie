package dev.lastorigin.brownie;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The folded tent, with the furniture that was inside. It is pitched away from the player with the door at the clicked block,
 * after checking every cell.
 */
final class TentItem extends BlockItem {
    TentItem(Tent tent, Properties properties) {
        super(tent, properties);
    }

    @Override
    public void appendHoverText(ItemStack kit, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(kit, context, lines, flag);
        if (context.registries() == null) return;
        TentPack.read(kit, context.registries()).ifPresentOrElse(furniture -> {
            if (furniture.isEmpty()) return;
            lines.add(Component.translatable("tooltip.lao_t2_brownie.tent").withStyle(ChatFormatting.GRAY));
            for (TentPack.Piece piece : furniture) {
                int items = piece.item().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().mapToInt(ItemStack::getCount).sum();
                Component label = piece.fitting().label();
                lines.add(Component.literal(" ").append(items == 0 ? label : Component.translatable("tooltip.lao_t2_brownie.tent_filled", label, items)).withStyle(ChatFormatting.GRAY));
            }
        }, () -> lines.add(Component.translatable("tooltip.lao_t2_brownie.tent_unreadable").withStyle(ChatFormatting.RED)));
    }

    // The same rules as for a shulker box: not inside another one, and what it holds falls out when it is destroyed.
    @Override
    public boolean canFitInsideContainerItems(ItemStack kit) {
        return !TentPack.filled(kit);
    }

    @Override
    public void onDestroyed(ItemEntity dropped) {
        ItemStack kit = dropped.getItem();
        var furniture = TentPack.read(kit, dropped.registryAccess()).orElse(List.of());
        kit.remove(TentPack.FURNITURE.get());
        ItemUtils.onContainerDestroyed(dropped, furniture.stream().flatMap(TentFitting::loose).toList());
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
        var furniture = TentPack.read(context.getItemInHand(), level.registryAccess()).orElse(null);
        Component problem = furniture == null ? Component.translatable("message.lao_t2_brownie.tent_unreadable") : problem(context, player, middle, facing, furniture);
        if (problem != null) {
            if (!level.isClientSide) player.displayClientMessage(problem, true);
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            ((Tent) getBlock()).pitch(level, middle, facing, furniture.isEmpty() ? null : () -> TentFitting.unpack(server, player, furniture, middle, facing));
            level.playSound(null, clicked, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, .7F);
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Why the tent does not fit here, or null. Nothing is changed. */
    private Component problem(BlockPlaceContext context, Player player, BlockPos middle, Direction facing, List<TentPack.Piece> furniture) {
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
        for (TentPack.Piece piece : furniture) {
            if (!piece.fitting().free(level, player, middle, facing)) {
                return Component.translatable("message.lao_t2_brownie.tent_furniture_someone", piece.fitting().label());
            }
        }
        return null;
    }
}
