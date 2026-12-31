import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Draws the icons of the Potion of Shrinking (arrow down) and the Potion of Growth (arrow up).
 * Usage: java scripts/GenerateSizePotions.java [textures/items folder] [only draw the guide icon to this file]
 */
public class GenerateSizePotions {

    // c, C = cork (light, dark), g, G = glass (light, dark), h = shine, l, m, d = liquid (light, normal, dark),
    // . = see-through
    static final String[] BOTTLE = { "................", "......cCC.......", "......cCC.......", ".....gGGGG......",
        "......g.G.......", "......g.G.......", ".....gg.GG......", "....g.....G.....", "...glllllllG....",
        "..ghlmmmmmmdG...", "..ghmmmmmmmdG...", "..gmmmmmmmmdG...", "..gmmmmmmmmdG...", "...gmmmmmmdG....",
        "....GGGGGGG.....", "................" };
    // Drawn over the liquid from column 4, row 9.
    static final String[] UP = { "...a...", "..aaa..", ".aaaaa.", "...a...", "...a..." };

    public static void main(String[] args) throws Exception {
        if (args.length > 1) { // icon of the brewed potions in the guides, without an arrow
            for (int i = 0; i < UP.length; i++) UP[i] = ".......";
            ImageIO.write(potion(true, 0xFFFF9BF0, 0xFFE85AD0, 0xFFA8359A), "png", new File(args[1]));
            return;
        }
        File items = new File(args.length > 0 ? args[0] : "src/main/resources/assets/littlehorizons/textures/items");
        ImageIO.write(potion(false, 0xFF8FE3F2, 0xFF45B7D6, 0xFF2B86AB), "png", new File(items, "potion_shrinking.png"));
        ImageIO.write(potion(true, 0xFFFFD08A, 0xFFF59A3C, 0xFFC76E1E), "png", new File(items, "potion_growth.png"));
    }

    static BufferedImage potion(boolean up, int light, int normal, int dark) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rgb = 0;
                switch (BOTTLE[y].charAt(x)) {
                    case 'c': rgb = 0xFFC79A63; break;
                    case 'C': rgb = 0xFF94693C; break;
                    case 'g': rgb = 0xFFE3F1F7; break;
                    case 'G': rgb = 0xFF9DB6C4; break;
                    case 'h': rgb = 0xFFFFFFFF; break;
                    case 'l': rgb = light; break;
                    case 'm': rgb = normal; break;
                    case 'd': rgb = dark; break;
                    default: break;
                }
                int ay = y - 9;
                int ax = x - 4;
                if (ay >= 0 && ay < 5 && ax >= 0 && ax < 7
                    && UP[up ? ay : 4 - ay].charAt(ax) == 'a') rgb = 0xFFFFFFFF;
                out.setRGB(x, y, rgb);
            }
        }
        return out;
    }
}
