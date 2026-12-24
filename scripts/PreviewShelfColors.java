import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

/**
 * Contact sheet of all Diaper Shelf colors, with the values from RenderDiaperShelf.java and the item lighting of
 * Minecraft 1.7.10 (daylight, calculated). Each color is shown facing north/south and east/west.
 * Usage: java scripts/PreviewShelfColors.java <RenderDiaperShelf.java> <out.png>
 */
public class PreviewShelfColors {

    static final String[] NAMES = { "Wood", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
        "Light Gray", "Cyan", "Purple", "Blue", "White", "Green", "Red", "Black" };
    // Outer walls, back, then the three dividers
    static final double[][] BOX = { { -.5, .92, -.5, .5, 1, .5 }, { -.5, 0, -.5, .5, .08, .5 },
        { -.5, 0, -.5, -.42, 1, .5 }, { .42, 0, -.5, .5, 1, .5 }, { -.5, 0, -.5, .5, 1, -.4 },
        { -.42, .46, -.4, .42, .54, .48 }, { -.04, .08, -.4, .04, .46, .48 }, { -.04, .54, -.4, .04, .92, .48 } };

    static int light(int rgb, double k) {
        int r = (int) Math.min(255, (rgb >> 16 & 255) * k), g = (int) Math.min(255, (rgb >> 8 & 255) * k),
            b = (int) Math.min(255, (rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    static double lum(int rgb) {
        double[] w = { .2126, .7152, .0722 };
        double l = 0;
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> (16 - 8 * i) & 255) / 255.0;
            l += w[i] * (c <= .03928 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4));
        }
        return l;
    }

    static double contrast(int a, int b) {
        double x = lum(a), y = lum(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    /** Oblique view from the front right and above; eastWest swaps the brightness of front and side. */
    static int ray(double sx, double sy, int wood, int dark, boolean eastWest) {
        double[] d = { -.45, -.40, -1 };
        double[] o = { sx + .45 * 4.5, sy + .40 * 4.5, 5 };
        double best = 1e9;
        int col = -1;
        for (int n = 0; n < BOX.length; n++) {
            double[] b = BOX[n];
            double near = -1e9, far = 1e9;
            int ax = 0;
            for (int i = 0; i < 3; i++) {
                double t0 = (b[i] - o[i]) / d[i], t1 = (b[i + 3] - o[i]) / d[i];
                if (Math.min(t0, t1) > near) {
                    near = Math.min(t0, t1);
                    ax = i;
                }
                far = Math.min(far, Math.max(t0, t1));
            }
            if (near > far || near >= best - 1e-9) continue;
            best = near;
            double ns = .74, ew = .50;
            double k = ax == 1 ? 1.37 : ax == 2 ? .88 * (eastWest ? ew : ns) : .80 * (eastWest ? ns : ew);
            col = light(n >= 5 ? dark : wood, k);
        }
        return col;
    }

    public static void main(String[] a) throws Exception {
        String src = new String(Files.readAllBytes(Paths.get(a[0])), StandardCharsets.UTF_8);
        String block = src.substring(src.indexOf("COLORS = {"));
        block = block.substring(0, block.indexOf("};"));
        List<Integer> v = new ArrayList<>();
        Matcher m = Pattern.compile("\\{ 0x(\\w{6}), 0x(\\w{6}), 0x(\\w{6}) \\}").matcher(block);
        while (m.find()) for (int i = 1; i <= 3; i++) v.add(Integer.parseInt(m.group(i), 16));
        if (v.size() != 48) throw new IllegalStateException("colors found: " + v.size() / 3);
        int s = 110, cw = 2 * 175 + 20, ch = 205;
        BufferedImage out = new BufferedImage(cw * 4, ch * 4, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x87A5C8));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        for (int n = 0; n < 16; n++) {
            int x0 = n % 4 * cw, y0 = n / 4 * ch;
            int wood = v.get(3 * n), dark = v.get(3 * n + 1), text = v.get(3 * n + 2);
            for (int side = 0; side < 2; side++) {
                int ox = x0 + 72 + side * 180, oy = y0 + 178;
                for (int y = y0; y < y0 + ch; y++) for (int x = ox - 65; x < ox + 112; x++) {
                    // the front plane z = 0.5 is drawn undistorted
                    int c = ray((x - ox) / (double) s, (oy - y) / (double) s, wood, dark, side == 1);
                    if (c >= 0) out.setRGB(x, y, c);
                }
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));
                g.setColor(new Color(text));
                g.drawString("Supplies", ox - 22, oy - (int) (.96 * s) + 3);
                g.drawString("64", ox - 30, oy - (int) (.50 * s) + 3);
                g.drawString("7", ox + 21, oy - (int) (.04 * s) + 3);
            }
            double c1 = contrast(text, light(wood, .88 * .74)), c2 = contrast(text, light(wood, .88 * .5));
            double c3 = contrast(text, light(dark, .88 * .74)), c4 = contrast(text, light(dark, .88 * .5));
            System.out.printf("%-11s text contrast bar %.1f / %.1f, divider %.1f / %.1f%n", NAMES[n], c1, c2, c3, c4);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            g.setColor(Color.BLACK);
            g.drawString(NAMES[n], x0 + 10, y0 + 198);
        }
        ImageIO.write(out, "png", new File(a[1]));
    }
}
