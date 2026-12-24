import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import com.littlehorizons.mod.undergarment.DiaperType;

/**
 * Contact sheet of the diaper tints and boosters, with the real values from the compiled DiaperType.
 * Usage: java -cp build/classes/java/main scripts/PreviewTints.java <textures folder> <out.png>
 */
public class PreviewTints {

    static File root;
    static Graphics2D g;

    public static void main(String[] a) throws Exception {
        root = new File(a[0]);
        BufferedImage out = new BufferedImage(1340, 1000, BufferedImage.TYPE_INT_RGB);
        g = out.createGraphics();
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        text("Icons 1x + 4x: plain, 3 motives, soaked", 130, 16);
        text("HUD: clean, wet, wet full, messy full, both full (1x at 32 px, then 64 px)", 720, 16);
        int y = 24;
        for (DiaperType type : DiaperType.values()) {
            int tint = type.tint();
            text(type.key, 6, y + 32);
            text(String.format("#%06X", tint), 6, y + 48);
            int x = 130;
            for (String icon : new String[] { "white", "peekabudragon", "petals", "snowdaystripe" }) {
                draw("items/diaper_" + icon, tint, x, y + 24, 16);
                draw("items/diaper_" + icon, tint, x + 20, y, 64);
                x += 108;
            }
            if (!type.plastic) {
                draw("items/diaper_white", 0x7EC8FF, x, y + 24, 16);
                draw("items/diaper_white", 0x7EC8FF, x + 20, y, 64);
            }
            x = 720;
            for (String state : new String[] { "clean", "wet_light", "wet_full", "messy_full", "both_full" }) {
                String path = "gui/hud/diapers/" + (type.plastic ? "plastic/" : "cloth/") + state + "1";
                draw(path, tint, x, y + 16, 32);
                draw(path, tint, x + 38, y, 64);
                x += 125;
            }
            y += 74;
        }
        int x = 130;
        text("boosters", 6, y + 40);
        for (String name : new String[] { "", "sap", "night", "nano" }) {
            String item = "items/" + (name.isEmpty() ? "diaper" : name) + "_booster";
            draw(item, 0xFFFFFF, x, y + 40, 16);
            draw(item, 0xFFFFFF, x + 20, y + 8, 64);
            String badge = "gui/hud/badges/booster" + (name.isEmpty() ? "" : "_" + name);
            draw(badge, 0xFFFFFF, x + 90, y + 36, 12);
            draw(badge, 0xFFFFFF, x + 106, y + 16, 48);
            x += 180;
        }
        ImageIO.write(out, "png", new File(a[1]));
    }

    static void text(String s, int x, int y) {
        g.setColor(Color.BLACK);
        g.drawString(s, x, y);
    }

    static void draw(String path, int tint, int x, int y, int size) throws Exception {
        BufferedImage in = ImageIO.read(new File(root, path + ".png"));
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < in.getHeight(); j++) for (int i = 0; i < in.getWidth(); i++) {
            int c = in.getRGB(i, j);
            int rgb = c & 0xFF000000;
            for (int shift = 16; shift >= 0; shift -= 8) {
                rgb |= Math.round((c >> shift & 255) * (tint >> shift & 255) / 255F) << shift;
            }
            out.setRGB(i, j, rgb);
        }
        g.drawImage(out, x, y, size, size, null);
    }
}
