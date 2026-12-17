package dev.lastorigin.brownie.client;

import net.minecraft.client.gui.GuiGraphics;

final class PixelUi {
    static final int INK = 0xff081115, FACE = 0xff213337, EDGE = 0xff547375, SHADE = 0xff112125;
    static final int TEXT = 0xfff4f6ed, DIM = 0xffaac3bf, MINT = 0xff84f4cd, GOLD = 0xffffbc49;

    private PixelUi() {}

    /** One GUI pixel per edge, with light from the upper left like the built-in item slots. */
    static void bevel(GuiGraphics g, int x, int y, int w, int h, int face, int light, int shadow) {
        g.fill(x, y, x+w, y+h, shadow);
        g.fill(x, y, x+w-1, y+h-1, light);
        g.fill(x+1, y+1, x+w-1, y+h-1, face);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, boolean selected) {
        g.fill(x, y, x+w, y+h, selected ? GOLD : INK);
        bevel(g,x+1,y+1,w-2,h-2,selected ? 0xff493a21 : FACE,
            selected ? 0xffffdd8a : EDGE, selected ? 0xff845324 : SHADE);
    }

    static void well(GuiGraphics g, int x, int y, int size, boolean selected) {
        bevel(g,x,y,size,size,selected ? 0xff473821 : 0xff152529,
            selected ? GOLD : INK, selected ? GOLD : EDGE);
    }

    static void meter(GuiGraphics g, int x, int y, int width, int height, float ratio, int color) {
        g.fill(x,y,x+width,y+height,INK);
        int n = Math.round(Math.clamp(ratio,0f,1f)*(width-2));
        if (n > 0) {
            g.fill(x+1,y+1,x+1+n,y+height-1,color);
            if (height >= 5) g.fill(x+1,y+height-2,x+1+n,y+height-1,0x50000000);
        }
    }
}
