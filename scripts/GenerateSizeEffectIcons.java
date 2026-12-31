import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Draws the 18x18 icons that show Shrinking and Growth beside the inventory: a figure and an arrow down or up.
 * Usage: java scripts/GenerateSizeEffectIcons.java [textures/gui/effects folder]
 */
public class GenerateSizeEffectIcons {

    // o = outline, l, m, d = figure (light, normal, dark), . = see-through
    static final String[] SMALL = { "..oooo..", ".ollmmo.", ".olmmdo.", ".ommddo.", "oooooooo", "olmmmmdo", "olmmmmdo",
        "oolmmdoo", ".oloodo.", ".oooooo." };
    static final String[] BIG = { "..oooo..", ".ollmmo.", ".olmmdo.", ".olmmdo.", ".ommddo.", "oooooooo", "ollmmmdo",
        "olmmmmdo", "olmmmmdo", "olmmmmdo", "oolmmdoo", ".olmmdo.", ".oloodo.", ".oloodo.", ".oloodo.", ".oooooo." };
    static final String[] ARROW_UP = { "...o...", "..owo..", ".owwwo.", "owwwwwo", "ooowooo", "..owo..", "..owo..",
        "..owo..", "..ooo.." };

    public static void main(String[] args) throws Exception {
        File dir = new File(args.length > 0 ? args[0] : "src/main/resources/assets/littlehorizons/textures/gui/effects");
        dir.mkdirs();
        ImageIO.write(icon(SMALL, 7, false, 0xFF8FE3F2, 0xFF45B7D6, 0xFF2B86AB), "png", new File(dir, "shrinking.png"));
        ImageIO.write(icon(BIG, 1, true, 0xFFFFD08A, 0xFFF59A3C, 0xFFC76E1E), "png", new File(dir, "growth.png"));
    }

    static BufferedImage icon(String[] figure, int top, boolean up, int light, int normal, int dark) {
        BufferedImage out = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < figure.length; y++) paint(out, figure[y], 1, top + y, light, normal, dark);
        for (int y = 0; y < 9; y++) paint(out, ARROW_UP[up ? y : 8 - y], 10, 5 + y, light, normal, dark);
        return out;
    }

    static void paint(BufferedImage out, String row, int left, int y, int light, int normal, int dark) {
        for (int x = 0; x < row.length(); x++) {
            char c = row.charAt(x);
            if (c == '.') continue;
            out.setRGB(left + x, y, c == 'o' ? 0xFF1E2A38 : c == 'l' ? light : c == 'm' ? normal
                : c == 'd' ? dark : 0xFFFFFFFF);
        }
    }
}
