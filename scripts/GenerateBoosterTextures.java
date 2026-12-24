import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Makes the item textures and HUD badges of the SAP, Night and Nano Booster by recoloring those of the Diaper
 * Cellulose Booster. The colors match the diaper tints in DiaperType, only a bit clearer.
 * Usage: java scripts/GenerateBoosterTextures.java <assets/littlehorizons/textures folder>
 */
public class GenerateBoosterTextures {

    public static void main(String[] a) throws Exception {
        File root = new File(a[0]);
        make(root, "sap", 0xB4DEFF, 0.575F, 0.45F);
        make(root, "night", 0xD6C4FF, 0.715F, 0.40F);
        make(root, "nano", 0xB2F5DA, 0.445F, 0.40F);
    }

    /** {@code color}: multiplied with the item; {@code hue}, {@code saturation}: color of the HUD badge. */
    static void make(File root, String name, int color, float hue, float saturation) throws Exception {
        BufferedImage item = read(root, "items/diaper_booster.png");
        BufferedImage badge = read(root, "gui/hud/badges/booster.png");
        for (int y = 0; y < item.getHeight(); y++) for (int x = 0; x < item.getWidth(); x++) {
            int c = item.getRGB(x, y);
            if (c >>> 24 == 0) continue;
            int rgb = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                rgb |= Math.round((c >> shift & 255) * (color >> shift & 255) / 255F) << shift;
            }
            item.setRGB(x, y, c & 0xFF000000 | rgb);
        }
        for (int y = 0; y < badge.getHeight(); y++) for (int x = 0; x < badge.getWidth(); x++) {
            int c = badge.getRGB(x, y);
            if (c >>> 24 == 0) continue;
            float[] hsb = Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
            // The dark outline stays dark, the green parts become the soft booster color.
            if (hsb[2] > 0.35F) {
                c = c & 0xFF000000 | Color.HSBtoRGB(hue, saturation, Math.min(1, hsb[2] * 1.17F)) & 0xFFFFFF;
            }
            badge.setRGB(x, y, c);
        }
        ImageIO.write(item, "png", new File(root, "items/" + name + "_booster.png"));
        ImageIO.write(badge, "png", new File(root, "gui/hud/badges/booster_" + name + ".png"));
    }

    static BufferedImage read(File root, String path) throws Exception {
        BufferedImage in = ImageIO.read(new File(root, path));
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(in, 0, 0, null);
        return out;
    }
}
