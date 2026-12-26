package dev.lastorigin.brownie.client;

import static dev.lastorigin.brownie.client.PixelUi.*;

import dev.lastorigin.brownie.BoundEquipment;
import dev.lastorigin.brownie.BrownieShot;
import dev.lastorigin.brownie.RifleAmmo;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Rifle panel above the hotbar rows. The origin is the upper left corner of the first row. */
final class AmmoHud {
    /** Height above the hotbar, including the gap. */
    static final int HEIGHT = 42;
    private static final int RED = 0xffff5941, STEEL = 0xffa9c0c9, WELL = 0xff55747a, EMPTY = 0xff1c2d31;
    private static final int BRASS = 0xffe8b44c, BRASS_SHADE = 0xffa87628, TIP = 0xffd58a5c, RED_SHADE = 0xffa8301f;

    private AmmoHud() {}

    static boolean shown(LocalPlayer player) {
        return BrownieShot.available(player);
    }

    /** reload is the progress from 0 to 1, or negative when the rifle is not being reloaded. */
    static void draw(GuiGraphics g, LocalPlayer player, float reload, Component reloadKey) {
        int loaded = RifleAmmo.loaded(player), reserve = RifleAmmo.reserve(player);
        boolean endless = player.hasInfiniteMaterials(), reloading = reload >= 0;
        int tone = endless ? TEXT : loaded <= 5 ? RED : loaded <= 10 ? GOLD : TEXT;
        int y = -HEIGHT;
        panel(g, 0, y, 130, 39, false);
        bevel(g, 3, y+3, 40, 18, WELL, INK, EDGE);
        icon(g, BoundEquipment.owned(player), 23, y+12);
        String count = Integer.toString(loaded);
        text(g, count, 72 - Minecraft.getInstance().font.width(count)*2, y+5, 2, reloading ? DIM : tone);
        g.fill(77, y+4, 78, y+20, EDGE);
        if (reloading) {
            fitted(g, hud("reloading"), 83, y+9, 43, GOLD, false);
        } else {
            fitted(g, hud("reserve"), 83, y+4, 43, DIM, false);
            text(g, endless ? "\u221e" : Integer.toString(reserve), 83, y+13, 1, reserve == 0 && !endless ? RED : TEXT);
        }

        // Reloading counts up from the rounds still loaded to what the reserve can fill.
        int full = endless ? RifleAmmo.CAPACITY : Math.min(RifleAmmo.CAPACITY, loaded + reserve);
        rounds(g, y+23, reloading ? loaded + Mth.floor((full-loaded) * reload) : loaded, !reloading && tone == RED);
        if (loaded == 0 && !endless && !reloading && Util.getMillis()/400%2 == 0) {
            Component hint = reserve == 0 ? hud("no_ammo") : hud("reload", reloadKey);
            fitted(g, hint, 65, y+24, 116, reserve == 0 ? RED : GOLD, true);
        }
        wear(g, y+35, RifleAmmo.condition(player));
    }

    private static Component hud(String id, Object... values) {
        return Component.translatable("hud.lao_t2_brownie."+id, values);
    }

    // One cartridge per round, in tens.
    private static void rounds(GuiGraphics g, int y, int count, boolean low) {
        g.fill(3, y, 127, y+10, INK);
        for (int i=0; i<RifleAmmo.CAPACITY; i++) {
            int x = 4 + i*4 + i/10;
            if (i >= count) {
                g.fill(x, y+2, x+3, y+9, EMPTY);
                continue;
            }
            g.fill(x+1, y, x+2, y+1, TIP);
            g.fill(x, y+1, x+3, y+3, TIP);
            g.fill(x, y+3, x+3, y+9, low ? RED : BRASS);
            g.fill(x+2, y+3, x+3, y+9, low ? RED_SHADE : BRASS_SHADE);
        }
    }

    private static void wear(GuiGraphics g, int y, float condition) {
        // A worn out rifle leaves a dark red track, so it does not read as a missing bar.
        g.fill(3, y, 127, y+2, condition > 0 ? INK : 0xff6b2018);
        int length = condition > 0 ? Math.max(1, Math.round(124*condition)) : 0;
        g.fill(3, y, 3+length, y+2, condition <= .1F ? RED : condition <= .3F ? GOLD : STEEL);
    }

    private static void icon(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(stack, -8, -8);
        g.pose().popPose();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
    }

    private static void text(GuiGraphics g, String text, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(Minecraft.getInstance().font, text, 0, 0, color);
        g.pose().popPose();
    }

    /** Narrows text such as a long key name to the given width. Hints get a backing so the empty slots do not show through. */
    private static void fitted(GuiGraphics g, Component label, int x, int y, int width, int color, boolean hint) {
        var font = Minecraft.getInstance().font;
        String text = label.getString();
        float scale = Math.min(1, width / (float) Math.max(1, font.width(text)));
        float length = font.width(text) * scale;
        float left = hint ? x - length/2 : x;
        if (hint) g.fill(Mth.floor(left)-3, y-1, Mth.ceil(left+length)+2, y+9, INK);
        g.pose().pushPose();
        g.pose().translate(left, y, 0);
        g.pose().scale(scale, 1, 1);
        g.drawString(font, text, 0, 0, color);
        g.pose().popPose();
    }
}
