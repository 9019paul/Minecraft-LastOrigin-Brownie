package dev.lastorigin.brownie.client;

import static dev.lastorigin.brownie.client.PixelUi.*;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lastorigin.brownie.T2Brownie;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

final class BrownieHud {
    private static final ResourceLocation PORTRAIT =
        ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "textures/gui/portrait_pixel.png");
    private static final ResourceLocation ARMOR = ResourceLocation.withDefaultNamespace("hud/armor_full");
    private static final ResourceLocation FOOD_OUTLINE = ResourceLocation.withDefaultNamespace("hud/food_empty");
    private static final ResourceLocation HUNGER_OUTLINE = ResourceLocation.withDefaultNamespace("hud/food_empty_hunger");
    private static final ResourceLocation FOOD = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation HUNGER = ResourceLocation.withDefaultNamespace("hud/food_full_hunger");
    private static final int HOTBAR_WIDTH = 130;
    private static final int ROW_HEIGHT = 22;
    private static final int ROWS = 3;
    private static final int HOTBAR_HEIGHT = ROWS * ROW_HEIGHT + 13;
    private static final int MARGIN = 9;
    private final BooleanSupplier enabled;
    private final ReloadProgress reload;
    private final Supplier<Component> reloadKey;

    interface ReloadProgress { float at(float partial); }

    BrownieHud(BooleanSupplier enabled, ReloadProgress reload, Supplier<Component> reloadKey) {
        this.enabled = enabled;
        this.reload = reload;
        this.reloadKey = reloadKey;
    }

    void register(RegisterGuiLayersEvent event) {
        event.wrapLayer(VanillaGuiLayers.HOTBAR, vanilla -> (graphics, delta) -> {
            if (active()) render(graphics, Minecraft.getInstance(), delta.getGameTimeDeltaPartialTick(false));
            else vanilla.render(graphics, delta);
        });
        for (var layer : new ResourceLocation[]{VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL,
                VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL}) {
            event.wrapLayer(layer, vanilla -> (graphics, delta) -> {
                if (!active()) vanilla.render(graphics, delta);
            });
        }
        event.wrapLayer(VanillaGuiLayers.AIR_LEVEL, vanilla -> (graphics, delta) -> {
            if (!active()) {
                vanilla.render(graphics, delta);
                return;
            }
            // Vanilla draws right-to-left from (width / 2 + 91, height - rightHeight).
            // Align the bubbles with the right edge of the HP bar, above the nameplate.
            float scale = scale(graphics);
            int floor = Mth.floor(graphics.guiHeight() / scale) - MARGIN;
            var pose = graphics.pose();
            pose.pushPose();
            pose.scale(scale, scale, 1);
            pose.translate(MARGIN + 164 - (graphics.guiWidth() / 2 + 91),
                floor - 73 - (graphics.guiHeight() - Minecraft.getInstance().gui.rightHeight), 0);
            vanilla.render(graphics, delta);
            pose.popPose();
        });
        for (var layer : new ResourceLocation[]{VanillaGuiLayers.CHAT, VanillaGuiLayers.SUBTITLE_OVERLAY}) {
            event.wrapLayer(layer, vanilla -> (graphics, delta) -> {
                graphics.pose().pushPose();
                if (active()) {
                    // Subtitles sit on the right, above the rifle panel when it shows.
                    int panel = layer == VanillaGuiLayers.SUBTITLE_OVERLAY && AmmoHud.shown(Minecraft.getInstance().player)
                        ? Mth.ceil(AmmoHud.HEIGHT * scale(graphics)) : 0;
                    graphics.pose().translate(0, 32 - clearance(graphics) - panel, 0);
                }
                vanilla.render(graphics, delta);
                graphics.pose().popPose();
            });
        }
    }

    private boolean active() {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        return enabled.getAsBoolean() && player != null && game.gameMode != null && !game.options.hideGui
            && game.getCameraEntity() == player && !player.isSpectator() && player.isAlive()
            && !player.isPassenger() && !player.isSleeping() && !game.gui.getChat().isChatFocused();
    }

    private static float scale(GuiGraphics graphics) {
        // Allow space between the two clusters even with a shield in the off hand.
        float desired = Mth.clamp(graphics.guiWidth() / 660F, .80F, 1.6F);
        return Math.min(desired, Math.min(graphics.guiWidth() / 390F, graphics.guiHeight() / 245F));
    }

    private static int clearance(GuiGraphics graphics) {
        return Mth.ceil((HOTBAR_HEIGHT + MARGIN) * scale(graphics));
    }

    private void render(GuiGraphics graphics, Minecraft game, float partial) {
        float scale = scale(graphics);
        int width = Mth.floor(graphics.guiWidth() / scale);
        int floor = Mth.floor(graphics.guiHeight() / scale) - MARGIN;
        int reserve = clearance(graphics);
        game.gui.leftHeight = Math.max(game.gui.leftHeight, reserve + (game.gameMode.canHurtPlayer() ? 0 : 14));
        game.gui.rightHeight = Math.max(game.gui.rightHeight, reserve);
        var pose = graphics.pose();
        pose.pushPose();
        pose.scale(scale, scale, 1);
        pose.translate(MARGIN, floor - 60, 0);
        RenderSystem.enableBlend();
        status(graphics, game.player);
        pose.popPose();
        pose.pushPose();
        pose.scale(scale, scale, 1);
        pose.translate(width - HOTBAR_WIDTH - MARGIN, floor - HOTBAR_HEIGHT, 0);
        inventory(graphics, game);
        if (AmmoHud.shown(game.player)) AmmoHud.draw(graphics, game.player, reload.at(partial), reloadKey.get());
        pose.popPose();
        RenderSystem.disableBlend();
    }

    private static void status(GuiGraphics graphics, LocalPlayer player) {
        var font = Minecraft.getInstance().font;
        panel(graphics, 0, 0, 174, 60, false);
        bevel(graphics, 3, 3, 50, 54, SHADE, INK, EDGE);
        graphics.fill(4, 4, 52, 6, GOLD);
        RenderSystem.enableBlend();
        graphics.blit(PORTRAIT, 4, 4, 0F, 0F, 48, 52, 48, 52);
        bevel(graphics, 56, 8, 23, 12, GOLD, 0xffffda87, 0xffad6b20);
        graphics.drawString(font, "T-2", 59, 10, INK, false);
        graphics.drawString(font, "BROWNIE", 83, 10, TEXT);
        int shield = Mth.ceil(player.getAbsorptionAmount());
        if (shield > 0) {
            String bonus = "+" + shield;
            graphics.drawString(font, bonus, 167-font.width(bonus), 10, GOLD);
        } else {
            for (int i=0; i<3; i++) graphics.fill(153+i*5, 11, 156+i*5, 17, i==2 ? GOLD : EDGE);
        }
        graphics.fill(56,22,168,23,INK);
        graphics.fill(56,23,168,24,EDGE);
        graphics.drawString(font, "HP", 56, 29, MINT);
        String hp = Mth.ceil(player.getHealth()) + "/" + Mth.ceil(player.getMaxHealth());
        graphics.pose().pushPose();
        graphics.pose().translate(72,29,0);
        graphics.pose().scale(Math.min(1F, 42F/font.width(hp)),1,1);
        graphics.drawString(font, hp, 0, 0, TEXT);
        graphics.pose().popPose();
        RenderSystem.enableBlend();
        graphics.blitSprite(ARMOR, 117, 28, 9, 9);
        graphics.drawString(font, Integer.toString(player.getArmorValue()), 128, 29, TEXT);
        boolean hungry = player.hasEffect(MobEffects.HUNGER);
        graphics.blitSprite(hungry ? HUNGER_OUTLINE : FOOD_OUTLINE, 143, 28, 9, 9);
        graphics.blitSprite(hungry ? HUNGER : FOOD, 143, 28, 9, 9);
        graphics.drawString(font, Integer.toString(player.getFoodData().getFoodLevel()), 154, 29, TEXT);

        int color = MINT;
        float ratio = Mth.clamp(player.getHealth() / player.getMaxHealth(), 0F, 1F);
        if (ratio <= .25F || player.hurtTime > 4) color = 0xffff5941;
        else if (player.hasEffect(MobEffects.POISON)) color = 0xffa8ed4c;
        else if (player.hasEffect(MobEffects.WITHER)) color = 0xffb08ed1;
        meter(graphics,56,41,112,11,ratio,color);
        for (int i=1; i<10; i++) graphics.fill(56+i*11,42,57+i*11,51,INK);
    }

    private static void inventory(GuiGraphics graphics, Minecraft game) {
        LocalPlayer player = game.player;
        int selected = player.getInventory().selected;
        int first = selected / ROWS * ROWS;
        int bottom = ROWS * ROW_HEIGHT;
        for (int row = 0; row < ROWS; row++) {
            int slot = first + row;
            int y = row * ROW_HEIGHT;
            boolean current = slot == selected;
            ItemStack stack = player.getInventory().getItem(slot);
            panel(graphics, 0, y, HOTBAR_WIDTH, 21, current);
            bevel(graphics,3,y+3,13,15,current ? GOLD : SHADE,current ? 0xffffdc88 : INK,current ? 0xffac6c22 : EDGE);
            graphics.drawString(game.font, Integer.toString(slot+1), 7, y+6, current ? INK : TEXT, false);
            RenderSystem.enableBlend();
            if (!stack.isEmpty()) {
                item(graphics, game, stack, 19, y + 2, slot + 1);
                String label = stack.getHoverName().getString();
                if (game.font.width(label) > HOTBAR_WIDTH - 43) {
                    label = game.font.plainSubstrByWidth(label, HOTBAR_WIDTH - 43 - game.font.width("\u2026")) + "\u2026";
                }
                graphics.drawString(game.font, label, 39, y + 6, current ? 0xffffdc8d : 0xffe2f2ed, false);
            }
        }
        if (game.gameMode.hasExperience()) {
            panel(graphics, 0, bottom, HOTBAR_WIDTH, 13, false);
            graphics.drawString(game.font, "LV", 4, bottom+3, MINT, false);
            graphics.drawString(game.font, Integer.toString(player.experienceLevel), 19, bottom+3, TEXT, false);
            int start = 24 + 6 * Integer.toString(player.experienceLevel).length();
            meter(graphics, start, bottom+4, HOTBAR_WIDTH-5-start, 5, player.experienceProgress, MINT);
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            RenderSystem.enableBlend();
            panel(graphics, -26, bottom-31, 22, 31, false);
            graphics.drawString(game.font, "+", -18, bottom-30, MINT, false);
            item(graphics, game, offhand, -23, bottom - 20, 10);
        }
        if (game.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float progress = player.getAttackStrengthScale(0);
            if (progress < 1) {
                graphics.fill(HOTBAR_WIDTH + 2, 0, HOTBAR_WIDTH + 5, bottom, 0xd0112429);
                graphics.fill(HOTBAR_WIDTH + 2, bottom - Math.round(bottom * progress),
                    HOTBAR_WIDTH + 5, bottom, 0xffffba45);
            }
        }
    }

    private static void item(GuiGraphics graphics, Minecraft game, ItemStack stack, int x, int y, int seed) {
        graphics.renderItem(game.player, stack, x, y, seed);
        graphics.renderItemDecorations(game.font, stack, x, y);
    }
}
