package dev.lastorigin.brownie;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The crafting table in its place in the tent. It stays the ordinary block and opens the ordinary screen. Crouching with an
 * iron ingot in hand, which does nothing on a crafting table otherwise, services the rifle.
 */
public final class FieldWorkbench {
    private FieldWorkbench() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(FieldWorkbench::use);
    }

    /** Whether a click on this block asks for service, here or at a table that cannot give it. */
    public static boolean asked(Player player, BlockPos pos) {
        return player.isSecondaryUseActive() && !player.isSpectator() && player.level().getBlockState(pos).is(Blocks.CRAFTING_TABLE)
            && (isIron(player.getMainHandItem()) || isIron(player.getOffhandItem()));
    }

    private static boolean isIron(ItemStack stack) {
        return stack.is(Tags.Items.INGOTS_IRON);
    }

    private static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!isIron(event.getItemStack()) || !asked(event.getEntity(), event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!TentFitting.isWorkbench(event.getLevel(), event.getPos())) {
            tell(player, Component.translatable("message.lao_t2_brownie.service_elsewhere"));
        } else if (!RifleAmmo.service(player)) {
            tell(player, Component.translatable("message.lao_t2_brownie.service_intact"));
        } else {
            event.getItemStack().consume(1, player);
            event.getLevel().playSound(null, event.getPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, .8F, 1.2F);
            tell(player, Component.translatable("message.lao_t2_brownie.serviced", (int) (RifleAmmo.condition(player) * 100)));
        }
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }
}
