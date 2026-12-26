import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Draws the icons of the Diaper Pack, folded diapers shrink-wrapped in clear film: the label (tinted with the color of
 * the diaper type in the game) and, per design, the film and the diapers with the design on the label. Every design has
 * a full and an opened version.
 * Usage: java scripts/GeneratePackTextures.java [textures/items folder]
 */
public class GeneratePackTextures {

    static final String[] DESIGNS = { "white", "peekabudragon", "peekabugiraffe", "peekabuhusky", "peekaburaccoon",
        "littlepawz", "bunnyhopps", "petals", "petalsstripe", "snowday", "snowdaystripe", "tryagainscaden",
        "tryagainsdevin", "tryagainsjax", "tryagainsosito", "tryagainstuffy" };

    // f, F = film (light, shaded), h = diaper, c = design color inside the fold, s = gap between diapers,
    // . = see-through, L = border of the label, w = design on the label
    static final String[] FULL = { "..fFfffFffffFf..", ".ffffffffffffff.", "fhfFfhfFfhfFfhfF", "hchshchshchshchF", "hchshchshchshchF",
        "hchshchshchshchF", "hchLLLLLLLLLLchF", "hchLwwwwwwwwLchF", "hchLwwwwwwwwLchF", "hchLwwwwwwwwLchF",
        "hchLwwwwwwwwLchF", "hchLwwwwwwwwLchF", "hchLLLLLLLLLLchF", "hchshchshchshchF", "hchshchshchshchF",
        "FFFFFFFFFFFFFFF." };
    static final String[] OPENED = { "................", "f....F......f..f", "fhfFfhfF.f.Ff.fF", "hchshchFF.Ff.F.F", "hchshch....f...F",
        "hchshch...f...fF", "hchLLLLLLLLLL.fF", "hchLwwwwwwwwL..F", "hchLwwwwwwwwL..F", "hchLwwwwwwwwL..F",
        "hchLwwwwwwwwL..F", "hchLwwwwwwwwL.fF", "hchLLLLLLLLLLf.F", "hchshch..f...f.F", "hchshch.f...f..F",
        "FFFFFFFFFFFFFFF." };

    public static void main(String[] args) throws Exception {
        File items = new File(args.length > 0 ? args[0] : "src/main/resources/assets/littlehorizons/textures/items");
        File folder = new File(items, "diaper_pack");
        folder.mkdirs();
        ImageIO.write(label(), "png", new File(folder, "label.png"));
        for (String design : DESIGNS) {
            BufferedImage diaper = ImageIO.read(new File(items, "diaper_" + design + ".png"));
            ImageIO.write(pack(FULL, diaper), "png", new File(folder, "diaper_" + design + ".png"));
            ImageIO.write(pack(OPENED, diaper), "png", new File(folder, "diaper_" + design + "_opened.png"));
        }
    }

    static BufferedImage label() {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (FULL[y].charAt(x) == 'L') out.setRGB(x, y, y == 12 || x == 12 ? 0xFFD0D0D0 : 0xFFFFFFFF);
            }
        }
        return out;
    }

    static BufferedImage pack(String[] shape, BufferedImage diaper) {
        int design = designColor(diaper);
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rgb = color(shape[y].charAt(x), design);
                if (shape[y].charAt(x) == 'w') {
                    // The part of the diaper icon with the picture, in its original size.
                    rgb = diaper.getRGB(x + 3, y - 5);
                    if (rgb >>> 24 < 128) rgb = 0xFFE4ECF4;
                }
                if (rgb != 0) out.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        return out;
    }

    static int color(char c, int design) {
        switch (c) {
            case 'f':
                return 0xDCE9F2;
            case 'F':
                return 0xA9BCCB;
            case 'h':
                return 0xF6F8FA;
            case 'c':
                return design;
            case 's':
                return 0xB4BEC8;
            default:
                return 0;
        }
    }

    /** The average of the most colorful pixels, so that the folds show the design. Gray for the plain diaper. */
    static int designColor(BufferedImage diaper) {
        int best = 0;
        for (int pass = 0; pass < 2; pass++) {
            int r = 0;
            int g = 0;
            int b = 0;
            int n = 0;
            for (int i = 0; i < 256; i++) {
                int rgb = diaper.getRGB(i % 16, i / 16);
                if (rgb >>> 24 < 128) continue;
                int red = rgb >> 16 & 0xFF;
                int green = rgb >> 8 & 0xFF;
                int blue = rgb & 0xFF;
                int colorful = Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
                if (pass == 0) {
                    best = Math.max(best, colorful);
                } else if (best > 12 && colorful * 2 >= best) {
                    r += red;
                    g += green;
                    b += blue;
                    n++;
                }
            }
            if (n > 0) return r / n << 16 | g / n << 8 | b / n;
        }
        return 0xD4DAE0;
    }
}
