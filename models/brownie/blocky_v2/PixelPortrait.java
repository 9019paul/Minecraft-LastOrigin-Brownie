import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Packs the existing V2 preview at the HUD's native pixel density. Run from the project root. */
class PixelPortrait {
    public static void main(String[] args) throws Exception {
        var source = ImageIO.read(new File("models/brownie/blocky_v2/previews/hud_v2.png"));
        var sprite = new BufferedImage(48, 52, BufferedImage.TYPE_INT_ARGB);
        if (source.getWidth() != 224 || source.getHeight() != 240) throw new IllegalArgumentException();
        for (int y = 0; y < 52; y++) for (int x = 0; x < 48; x++) {
            int r = 0, g = 0, b = 0, n = 0;
            for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) {
                int v = source.getRGB(16 + x*4+i, 10 + y*4+j);
                if ((v >>> 24) < 128) continue;
                r += v >> 16 & 255; g += v >> 8 & 255; b += v & 255; n++;
            }
            if (n >= 8) sprite.setRGB(x,y,0xff000000 | r/n << 16 | g/n << 8 | b/n);
        }
        ImageIO.write(sprite,"png",new File("src/main/resources/assets/lao_t2_brownie/textures/gui/portrait_pixel.png"));
    }
}
