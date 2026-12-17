import java.awt.Polygon;
import java.io.File;
import javax.imageio.ImageIO;

// Bake the model render into the existing four-pixels-per-GUI-unit portrait slot.
// Run from the project root. No Java game code or runtime dependencies required.
class PackPortrait {
    public static void main(String[] args) throws Exception {
        var base = ImageIO.read(new File("backups/blocky_v2/final/tactical.png"));
        var portrait = ImageIO.read(new File("models/brownie/blocky_v2/previews/hud_v2.png"));
        if (base.getWidth()!=1024 || base.getHeight()!=720 ||
            portrait.getWidth()!=224 || portrait.getHeight()!=240) throw new IllegalArgumentException();
        var mask = new Polygon(new int[]{16,16,40,203,208,198,168,124,65,16},
                               new int[]{69,53,24,24,81,180,180,224,224,188},10);
        for (int y=0; y<224; ++y) for (int x=16; x<209; ++x) {
            boolean crown = y<24 && x>=60 && x<192;
            if (!crown && !mask.contains(x+.5,y+.5)) continue;
            int pixel = portrait.getRGB(x,y);
            if ((pixel>>>24)==0) pixel = crown ? 0 : (y<28 ? 0xff071419 : 0xff15252a);
            base.setRGB(x,y,pixel);
        }
        ImageIO.write(base,"png",new File("src/main/resources/assets/lao_t2_brownie/textures/gui/tactical.png"));
    }
}
