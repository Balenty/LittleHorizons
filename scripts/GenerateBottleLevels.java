import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Creates the liquid layers baby_bottle_drink_1..6 from baby_bottle_drink (full), colors the glass of baby_bottle like
 * an empty bottle and draws preview/baby-bottle-levels.png. Run from the project folder.
 */
public class GenerateBottleLevels {

    static final String DIR = "src/main/resources/assets/littlehorizons/textures/items/";
    static final int TOP = 7;
    static final int ROWS = 7;
    static final int SIPS = 8;
    static final int EMPTY = 0xB9CBD6;

    public static void main(String[] args) throws Exception {
        BufferedImage full = ImageIO.read(new File(DIR + "baby_bottle_drink.png"));
        BufferedImage base = ImageIO.read(new File(DIR + "baby_bottle.png"));
        BufferedImage glass = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage[] levels = new BufferedImage[ROWS + 1];
        for (int l = 1; l <= ROWS; l++) levels[l] = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int p = full.getRGB(x, y);
                boolean liquid = p >>> 24 != 0;
                glass.setRGB(x, y, liquid ? tint(p, EMPTY) : base.getRGB(x, y));
                for (int l = 1; l <= ROWS; l++) if (liquid && y >= TOP + ROWS - l) levels[l].setRGB(x, y, p);
            }
        }
        ImageIO.write(glass, "png", new File(DIR + "baby_bottle.png"));
        for (int l = 1; l < ROWS; l++) ImageIO.write(levels[l], "png", new File(DIR + "baby_bottle_drink_" + l + ".png"));

        String[] names = { "Milk", "Cocoa Milk", "Strawberry Milk", "Orange Juice", "Grape Juice", "Coconut Milk" };
        int[] colors = { 0xFFFFFF, 0xA9744F, 0xFF9DB5, 0xFF9A1F, 0x7B3FA0, 0xDDF3EA };
        int s = 7;
        int cell = 16 * s;
        BufferedImage out = new BufferedImage(130 + (SIPS + 1) * cell, 24 + names.length * cell, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        for (int d = 0; d <= SIPS; d++) g.drawString((SIPS - d) + " sips", 130 + d * cell + 34, 17);
        for (int n = 0; n < names.length; n++) {
            g.setColor(Color.WHITE);
            g.drawString(names[n], 8, 24 + n * cell + cell / 2);
            for (int d = 0; d <= SIPS; d++) {
                // Same formula as ItemBabyBottle.level
                int level = Math.round((SIPS - d) * ROWS / (float) SIPS);
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        int p = level > 0 && levels[level].getRGB(x, y) >>> 24 != 0
                            ? tint(levels[level].getRGB(x, y), colors[n]) : glass.getRGB(x, y);
                        if (p >>> 24 == 0) continue;
                        g.setColor(new Color(p));
                        g.fillRect(130 + d * cell + x * s, 24 + n * cell + y * s, s, s);
                    }
                }
            }
        }
        ImageIO.write(out, "png", new File("preview/baby-bottle-levels.png"));
    }

    static int tint(int p, int c) {
        int r = (p >> 16 & 255) * (c >> 16 & 255) / 255;
        int g = (p >> 8 & 255) * (c >> 8 & 255) / 255;
        int b = (p & 255) * (c & 255) / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
