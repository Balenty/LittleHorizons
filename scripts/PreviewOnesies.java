import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Draws the onesie design drafts (front and back, 4 pixels per model pixel) into preview/onesies.png.
 * Usage: java scripts/PreviewOnesies.java
 * Also writes the icons (textures/items/onesie) and the worn textures (textures/models/onesie) of the mod, plus the
 * white block texture of the Playpen. The keys are the ones in OnesieDesign.java, 0 = Plain White.
 */
public class PreviewOnesies {

    static final int W = 64, H = 100;
    static final int HEAD = 32;
    static final int INK = 0x232A38, WHITE = 0xFFFFFF;

    interface Art {

        void draw(P p, boolean back);
    }

    /** Pixel canvas without anti-aliasing. */
    static class P {

        final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = img.createGraphics();

        P c(int rgb) {
            g.setColor(new Color(rgb));
            return this;
        }

        P oval(double cx, double cy, double rx, double ry) {
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                if (dx * dx + dy * dy <= 1) g.fillRect(x, y, 1, 1);
            }
            return this;
        }

        P rect(int x, int y, int w, int h) {
            g.fillRect(x, y, w, h);
            return this;
        }

        P poly(int... xy) {
            Polygon s = new Polygon();
            for (int i = 0; i < xy.length; i += 2) s.addPoint(xy[i], xy[i + 1]);
            g.fillPolygon(s);
            g.drawPolygon(s);
            return this;
        }

        P line(int x0, int y0, int x1, int y1) {
            g.drawLine(x0, y0, x1, y1);
            return this;
        }

        /** Draws a small sprite; every character is looked up in key, "." and " " are empty. */
        P sprite(int cx, int cy, String[] rows, String key, int... colors) {
            int x0 = cx - rows[0].length() / 2, y0 = cy - rows.length / 2;
            for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) {
                int k = key.indexOf(rows[y].charAt(x));
                if (k >= 0) c(colors[k]).rect(x0 + x, y0 + y, 1, 1);
            }
            return this;
        }

        /** Stamps another canvas with a one pixel outline around it. */
        P stamp(P s, int outline, int dy) {
            P moved = new P();
            moved.g.drawImage(s.img, 0, dy, null);
            return stamp(moved, outline);
        }

        P stamp(P s, int outline) {
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                if (s.a(x, y)) continue;
                if (s.a(x - 1, y) || s.a(x + 1, y) || s.a(x, y - 1) || s.a(x, y + 1)) c(outline).rect(x, y, 1, 1);
            }
            g.drawImage(s.img, 0, 0, null);
            return this;
        }

        boolean a(int x, int y) {
            return x >= 0 && y >= 0 && x < W && y < H && img.getRGB(x, y) >>> 24 != 0;
        }
    }

    // ---- the garment: arms x 0..15 / 48..63, torso x 16..47, y 0 = shoulders, legs from y 48 -------------------

    static final int SLEEVE = 18, LEG = 62;

    /** Bottom edge: 14 pixels below the body in the middle, rising towards the outside of the legs. */
    static int hem(int x) {
        double d = Math.abs(x - 31.5) / 16;
        return LEG - (int) Math.round(9 * d * d);
    }

    static boolean arm(int x) {
        return x < 16 || x >= 48;
    }

    static boolean cloth(int x, int y, boolean back) {
        if (arm(x)) return y < SLEEVE;
        double nx = (x - 31.5) / 8.5, ny = y / (back ? 2.5 : 6.0);
        if (nx * nx + ny * ny < 1) return false;
        return y < hem(x);
    }

    static boolean trim(int x, int y, boolean back) {
        if (!cloth(x, y, back)) return false;
        if (arm(x)) return y >= SLEEVE - 3;
        double nx = (x - 31.5) / 11.5, ny = y / (back ? 5.5 : 9.0);
        return nx * nx + ny * ny < 1 || y >= hem(x) - 3;
    }

    static BufferedImage onesie(Art art, int trim, boolean back) {
        P p = new P();
        art.draw(p, back);
        BufferedImage out = new BufferedImage(W, H + HEAD, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < HEAD; y++) for (int x = 16; x < 48; x++) {
            int v = mul(0xC9, x == 16 || x == 47 ? 0.8 : x < 19 || x > 44 ? 0.93 : y == HEAD - 1 ? 0.85 : 1.03);
            out.setRGB(x, y, 0xFF000000 | v << 16 | v - 6 << 8 | v - 11);
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            boolean body = arm(x) ? y < 48 : y < 96;
            if (!body) continue;
            int rgb = 0xC9C3BE; // neutral mannequin
            double shade = 1;
            if (cloth(x, y, back)) {
                rgb = trim(x, y, back) ? trim : p.img.getRGB(x, y) & 0xFFFFFF;
                if (!trim(x, y, back) && (trim(x, y - 1, back) || trim(x, y + 1, back))) shade = 0.86;
            } else if (cloth(x, y - 1, back)) shade = 0.75;
            int lx = arm(x) ? x % 16 : y >= 48 ? (x - 16) % 16 : x - 16;
            int width = arm(x) || y >= 48 ? 16 : 32;
            if (lx == 0 || lx == width - 1) shade *= 0.80;
            else if (lx < 3 || lx > width - 4) shade *= 0.93;
            // Three snap buttons at the bottom, front only.
            if (!back && (y == hem(x) - 3 || y == hem(x) - 2) && (x == 25 || x == 26 || x == 31 || x == 32 || x == 37 || x == 38)) {
                rgb = WHITE;
                shade = 1;
            }
            out.setRGB(x, y + HEAD, 0xFF000000 | mul(rgb >> 16, shade) << 16 | mul(rgb >> 8, shade) << 8 | mul(rgb, shade));
        }
        return out;
    }

    static int mul(int v, double f) {
        return (int) Math.min(255, (v & 255) * f);
    }

    // ---- sprites -----------------------------------------------------------------------------------------------

    static final String[] STAR = { "...a...", "...a...", "aaaaaaa", ".aaaaa.", "..aaa..", ".aa.aa.", ".a...a." };
    static final String[] STAR_S = { "..a..", "aaaaa", ".aaa.", ".a.a." };
    static final String[] MOON = { "..aaa.", ".aa...", "aaa...", "aaa...", "aaaa.a", ".aaaaa", "..aaa." };
    static final String[] PAW = { ".a.a.", "a...a", "..a..", ".aaa.", ".aaa." };
    static final String[] HEART = { ".a.a.", "aaaaa", "aaaaa", ".aaa.", "..a.." };
    static final String[] CLOUD = { "...aaa...", ".aaaaaaa.", "aaaaaaaaa", ".aaaaaaa." };
    static final String[] FLOWER = { ".aa.aa.", ".aa.aa.", "...b...", "aa.b.aa", "aa...aa", "..aaa..", "..aaa.." };
    static final String[] FLOWER_S = { ".a.a.", "aabaa", ".bbb.", "aabaa", ".a.a." };
    static final String[] BUTTERFLY = { "aa...aa", "aaabaaa", ".aabaa.", "aaabaaa", ".a.b.a." };
    static final String[] ROCKET = { "....a....", "...aaa...", "...www...", "..wwwww..", "..wbbbw..", "..wbbbw..",
        "..wwwww..", ".awwwwwa.", "aaawwwaaa", "aa.www.aa", "...yyy...", "...yoy...", "....o...." };
    static final String[] PLANET = { "...aaa..b", "..aaaaab.", ".aaaaaba.", ".aaabbaa.", ".abbaaaa.", "bbaaaaa..",
        "...aaa..." };
    static final String[] BOAT = { "....b....", "...ab....", "..aab.a..", ".aaab.aa.", "aaaab.aaa", "....b....",
        "ccccccccc", ".ccccccc.", "..ccccc.." };
    static final String[] BALLOON = { ".aaa.", "aawaa", "aawaa", "aaaaa", ".aaa.", "..a..", "...b.", "..b..",
        "...b." };
    static final String[] BERRY = { ".ggg.", "aagaa", "awaaa", "aaawa", ".aaa.", "..a.." };
    static final String[] CAR = { "...aaaa...", "..awwaww..", ".aawwawwa.", "aaaaaaaaaa", "aaaaaaaaaa", ".kk....kk.",
        ".kk....kk." };
    static final String[] BUS = { "aaaaaaaaaaaa", "awwawwawwawa", "awwawwawwawa", "aaaaaaaaaaaa", "arrrrrrrrrra",
        "aaaaaaaaaaaa", ".kk......kk.", ".kk......kk." };
    static final String[] PLANE = { "a......a...", "aa.....aa..", "aaaaaaaaaa.", "awawawaaaaa", ".aaaaaaaaa.",
        "....bbb....", "...bb......" };
    static final String[] LAVENDER = { "..a..", ".aba.", "ab.ba", ".aba.", "ab.ba", ".aba.", "..g..", "..g..", ".gg..",
        "..gg.", "..g.." };
    static final String[] A = { ".a.", "a.a", "aaa", "a.a", "a.a" };
    static final String[] B = { "aa.", "a.a", "aa.", "a.a", "aa." };
    static final String[] C = { ".aa", "a..", "a..", "a..", ".aa" };
    static final String[] N1 = { ".a.", "aa.", ".a.", ".a.", "aaa" };
    static final String[] N2 = { "aa.", "..a", ".a.", "a..", "aaa" };
    static final String[] N3 = { "aa.", "..a", ".a.", "..a", "aa." };

    /** Scatters sprites on a jittered grid; the free ellipse in the middle keeps room for the main motif. */
    static void scatter(P p, long seed, int step, double free, Object[][] kinds) {
        Random r = new Random(seed);
        int n = r.nextInt(kinds.length);
        for (int y = 4, row = 0; y < LEG; y += step, row++) {
            for (int x = 3 + (row % 2) * step / 2; x < W; x += step) {
                int px = x + r.nextInt(3) - 1, py = y + r.nextInt(3) - 1;
                double dx = (px - 32) / (free * 1.05), dy = (py - 26) / free;
                Object[] k = kinds[n++ % kinds.length];
                if (free > 0 && dx * dx + dy * dy < 1) continue;
                int[] colors = new int[k.length - 2];
                for (int i = 0; i < colors.length; i++) colors[i] = (Integer) k[i + 2];
                p.sprite(px, py, (String[]) k[0], (String) k[1], colors);
            }
        }
    }

    static void fill(P p, int rgb) {
        p.c(rgb)
            .rect(0, 0, W, H);
    }

    static void dots(P p, int rgb, int step) {
        p.c(rgb);
        for (int y = 1, r = 0; y < H; y += step, r++) for (int x = (r % 2) * step / 2; x < W; x += step) p.rect(x, y, 1, 1);
    }

    /** Eyes with a highlight, shared by all faces. */
    static void eyes(P s, int cx, int y, int gap) {
        for (int d = -1; d <= 1; d += 2) {
            int x = d < 0 ? cx - gap - 3 : cx + gap;
            s.c(INK)
                .rect(x, y, 3, 4);
            s.c(WHITE)
                .rect(x + (d < 0 ? 0 : 1), y, 1, 2);
        }
    }

    static void smile(P s, int cx, int y, int rgb) {
        s.c(rgb)
            .rect(cx - 3, y - 1, 1, 1)
            .rect(cx - 2, y, 2, 1)
            .rect(cx, y - 1, 1, 1)
            .rect(cx + 1, y, 2, 1)
            .rect(cx + 3, y - 1, 1, 1);
    }

    // ---- main motifs, all centred on x 32 ----------------------------------------------------------------------

    static P gator() {
        P s = new P();
        s.c(0x7DB548).oval(26, 20, 4.5, 4.5).oval(38, 20, 4.5, 4.5).oval(32, 26, 11, 7);
        s.c(0x9BCF62).oval(32, 32, 13, 6.5);
        s.c(WHITE).rect(24, 19, 4, 5).rect(36, 19, 4, 5);
        s.c(INK).rect(25, 20, 2, 4).rect(37, 20, 2, 4).rect(28, 29, 1, 1).rect(35, 29, 1, 1);
        s.c(0x4F8A2C).rect(21, 34, 22, 1);
        s.c(WHITE).rect(23, 35, 2, 2).rect(28, 35, 2, 2).rect(34, 35, 2, 2).rect(39, 35, 2, 2);
        s.c(0xF6A9B5).rect(21, 31, 2, 2).rect(41, 31, 2, 2);
        return s;
    }

    static P lion() {
        P s = new P();
        s.c(0xE9896F);
        for (int i = 0; i < 12; i++) {
            double w = Math.PI * i / 6;
            s.oval(32 + Math.cos(w) * 10.5, 27 + Math.sin(w) * 9.5, 4, 4);
        }
        s.c(0xFBE08C).oval(32, 27, 9.5, 8.5);
        s.c(0xFFF4CF).oval(32, 31, 4.5, 3);
        eyes(s, 32, 23, 3);
        s.c(0xA8553F).rect(31, 29, 3, 1).rect(32, 30, 1, 1);
        smile(s, 32, 32, 0xA8553F);
        s.c(0xF6C531).poly(26, 13, 26, 8, 29, 11, 32, 6, 35, 11, 38, 8, 38, 13);
        s.c(0x5BB8E0).rect(31, 11, 2, 2);
        return s;
    }

    static P dragon() {
        P s = new P();
        s.c(0xE8E4D0).poly(24, 19, 21, 12, 27, 17).poly(40, 19, 43, 12, 37, 17);
        s.c(0x6DBB6B).poly(23, 22, 17, 17, 18, 25, 23, 28).poly(41, 22, 47, 17, 46, 25, 41, 28);
        s.c(0xF4B9C4).poly(21, 23, 19, 20, 19, 24, 21, 26).poly(43, 23, 45, 20, 45, 24, 43, 26);
        s.c(0x7DC67C).oval(32, 27, 11, 9.5);
        s.c(0xB7E3A6).oval(32, 32, 7, 4);
        s.c(0x0081C6).poly(29, 20, 28, 12, 32, 16, 35, 11, 36, 20);
        eyes(s, 32, 23, 4);
        s.c(0x3C7D42).rect(29, 31, 1, 2).rect(34, 31, 1, 2);
        return s;
    }

    static P giraffe() {
        P s = new P();
        s.c(0xE3CF3E).rect(26, 12, 2, 8).rect(36, 12, 2, 8);
        s.c(0x0081C6).oval(27, 12, 2.1, 2.1).oval(37, 12, 2.1, 2.1);
        s.c(0xFAF36F).poly(24, 22, 17, 19, 18, 25, 23, 27).poly(40, 22, 47, 19, 46, 25, 41, 27);
        s.c(0xE3CF3E).poly(22, 23, 19, 21, 20, 24).poly(42, 23, 45, 21, 44, 24);
        s.c(0xFAF36F).oval(32, 26, 10, 9.5);
        s.c(0x0081C6).oval(32, 34, 7.5, 4).rect(30, 19, 2, 2).rect(33, 21, 2, 2).rect(23, 29, 2, 2).rect(39, 29, 2, 2);
        eyes(s, 32, 23, 4);
        s.c(0x04507A).rect(29, 33, 1, 2).rect(34, 33, 1, 2);
        return s;
    }

    static P canine(int fur, int mask, int inner, boolean raccoon) {
        P s = new P();
        s.c(fur).poly(22, 23, 21, 10, 30, 18).poly(42, 23, 43, 10, 34, 18);
        s.c(inner).poly(24, 19, 23, 14, 27, 18).poly(40, 19, 41, 14, 37, 18);
        s.c(fur).oval(32, 26, 11.5, 9.5);
        s.c(mask);
        if (raccoon) s.oval(27, 26, 5, 4).oval(37, 26, 5, 4);
        else s.oval(27, 28, 5.5, 5.5).oval(37, 28, 5.5, 5.5);
        s.c(raccoon ? 0xE9EAEC : WHITE).oval(32, 32, 5, 4);
        eyes(s, 32, 24, 3);
        if (raccoon) s.c(WHITE).rect(26, 24, 1, 1).rect(37, 24, 1, 1);
        s.c(INK).rect(30, 29, 4, 2).rect(31, 31, 2, 1);
        smile(s, 32, 33, INK);
        return s;
    }

    static P bunny(boolean star) {
        P s = new P();
        s.c(WHITE).oval(27, 13, 3.2, 8).oval(37, 13, 3.2, 8);
        s.c(0xF8B9C7).oval(27, 14, 1.5, 5.5).oval(37, 14, 1.5, 5.5);
        s.c(WHITE).oval(32, 27, 10.5, 8.5);
        eyes(s, 32, 24, 4);
        s.c(0xF8B9C7).rect(22, 29, 3, 2).rect(39, 29, 3, 2);
        s.c(0xE8839B).rect(31, 29, 2, 1);
        smile(s, 32, 31, 0xC97A8C);
        if (star) s.sprite(32, 37, STAR, "a", 0xF9D560);
        return s;
    }

    static P dino() {
        P s = new P();
        s.c(0xF3E363).oval(31, 34, 10, 6.5).oval(23, 18, 6.5, 5).poly(22, 21, 20, 30, 27, 32, 27, 20);
        s.poly(38, 30, 45, 26, 46, 28, 40, 37).rect(24, 37, 4, 6).rect(35, 37, 4, 6);
        s.c(0xFBF6B8).oval(31, 37, 6, 3);
        s.c(0xE8A93D).poly(29, 20, 32, 18, 30, 23).poly(29, 26, 33, 24, 31, 28).poly(35, 27, 38, 24, 39, 29);
        s.c(0x4C9ED6).rect(33, 31, 2, 2).rect(28, 32, 2, 2).rect(38, 33, 2, 2);
        s.c(INK).rect(21, 16, 2, 3);
        s.c(WHITE).rect(21, 16, 1, 1);
        s.c(0xF29A8E).rect(23, 20, 2, 1);
        s.c(0xA88A20).rect(18, 21, 3, 1);
        return s;
    }

    static P owl(double cx, double cy, double k, int body, int wing) {
        P s = new P();
        int x = (int) cx, y = (int) cy, e = (int) (4 * k);
        s.c(body).oval(cx, cy + 3 * k, 8 * k, 9 * k);
        s.poly(x - (int) (7 * k), y - (int) (1 * k), x - (int) (7 * k), y - (int) (8 * k), x, y - (int) (3 * k));
        s.poly(x + (int) (7 * k), y - (int) (1 * k), x + (int) (7 * k), y - (int) (8 * k), x, y - (int) (3 * k));
        s.c(wing).oval(cx - 7 * k, cy + 5 * k, 2.4 * k, 5 * k).oval(cx + 7 * k, cy + 5 * k, 2.4 * k, 5 * k)
            .oval(cx, cy + 7 * k, 4 * k, 3.5 * k);
        s.c(WHITE).oval(cx - e, cy, 3.6 * k, 3.6 * k).oval(cx + e, cy, 3.6 * k, 3.6 * k);
        s.c(INK).oval(cx - e + 0.5, cy, 1.7 * k, 1.7 * k).oval(cx + e - 0.5, cy, 1.7 * k, 1.7 * k);
        s.c(0xF9A33D).rect(x - 1, y + (int) (2 * k), 2, 2);
        return s;
    }

    static final String[] SHEEP = { ".aaaa....", "aaaaaaww.", "aaaaaakww", "aaaaaaww.", ".aaaaa...", ".k..k...." };

    static P bear() {
        P s = new P();
        s.c(0xF5D33C).oval(23, 18, 4, 4).oval(41, 18, 4, 4).oval(32, 25, 11, 9.5);
        s.c(0xEE6861).oval(23, 18, 2, 2).oval(41, 18, 2, 2);
        s.c(0xFFF3B8).oval(32, 29, 5, 4);
        eyes(s, 32, 21, 3);
        s.c(0x4C4946).rect(31, 27, 2, 2);
        smile(s, 32, 31, 0x4C4946);
        s.c(0x5DBF8C).poly(31, 37, 24, 34, 24, 40).poly(32, 37, 39, 34, 39, 40);
        s.c(0x7EBCE7).rect(30, 35, 4, 4);
        return s;
    }

    /** Pink T-Rex, seen from the side. */
    static P rex() {
        P s = new P();
        s.c(0xEE94BE).oval(30, 32, 8, 8.5).oval(26, 19, 8.5, 6).rect(24, 20, 10, 10);
        s.poly(35, 32, 45, 36, 46, 38, 34, 40).rect(24, 38, 5, 5).rect(32, 38, 5, 5).rect(19, 28, 5, 2);
        s.c(0xFBD3E4).oval(28, 34, 5, 5);
        s.c(0x7BADDD).poly(33, 14, 37, 13, 35, 18).poly(35, 20, 39, 20, 36, 24).poly(37, 26, 41, 27, 38, 30);
        s.c(INK).rect(25, 16, 2, 4);
        s.c(WHITE).rect(25, 16, 1, 2).rect(20, 23, 1, 1).rect(22, 23, 1, 1).rect(24, 23, 1, 1);
        s.c(0xB4507F).rect(18, 22, 9, 1);
        s.c(0xE0669C).rect(28, 21, 2, 1);
        return s;
    }

    /** Crescent moon with a nightcap. */
    static P sleepyMoon() {
        P s = new P();
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double a = Math.hypot(x - 31, y - 28), b = Math.hypot(x - 39, y - 25);
            if (a < 12.5 && b > 10) s.c(0xFAEE6E).rect(x, y, 1, 1);
        }
        s.c(0x58BA47).poly(20, 19, 34, 14, 41, 20, 32, 9, 24, 10);
        s.c(0xCDE6C0).poly(19, 20, 33, 15, 34, 17, 20, 22);
        s.c(WHITE).oval(42, 22, 2.4, 2.4);
        s.c(INK).rect(23, 27, 1, 1).rect(24, 28, 2, 1).rect(26, 27, 1, 1).rect(26, 33, 2, 1).rect(28, 32, 1, 1);
        s.c(0xF3856A).rect(21, 30, 2, 2);
        return s;
    }

    /** Vertical middle panel with a wavy edge, wings in another colour. */
    static void wavyPanel(P p, int center, int edge, int half) {
        for (int y = 0; y < H; y++) {
            int w = half + (int) Math.round(1.6 * Math.sin(y * 0.55));
            p.c(edge).rect(32 - w - 2, y, 2 * w + 4, 1);
            p.c(center).rect(32 - w, y, 2 * w, 1);
        }
    }

    static Object[] k(String[] sprite, String key, Integer... colors) {
        Object[] out = new Object[colors.length + 2];
        out[0] = sprite;
        out[1] = key;
        System.arraycopy(colors, 0, out, 2, colors.length);
        return out;
    }

    static void peek(P p, boolean back, int base, Object[] pattern, P face, int outline) {
        fill(p, base);
        scatter(p, 5, 9, back ? 0 : 17, new Object[][] { pattern });
        if (back) return;
        p.stamp(face, outline, 3);
    }

    public static void main(String[] args) throws Exception {
        String[] names = { "Peekabu Dragon", "Peekabu Giraffe", "Peekabu Husky", "Peekabu Raccoon", "Little Pawz",
            "Bunnyhopps Day", "Bunnyhopps Night", "AlphaGatorZ", "Little Kings", "Space", "DinoRawrZ", "PreSchool",
            "Lavender", "Cushies", "Kiddo", "Super Dry Kids", "DinoRawrZ Night", "PreSchool Night" };
        int[] trims = { 0x5DAE5C, 0xF0DC3C, 0x0081C6, 0x0081C6, 0x0081C5, 0xF8B9C7, 0xA9AFD6, 0x7AC6C1, 0x9EDCF2,
            0xF9A33D, 0x8A67AD, 0x58BA47, 0x6DC3DE, 0x6F5FA8, 0x0090BA, 0xEE6861, 0xEE94BE, 0xBDD5EE };
        Art[] arts = new Art[names.length];
        arts[0] = (p, b) -> peek(p, b, 0xE6F5E0, k(new String[] { ".aa.", "aaaa", "aaaa", ".aa." }, "a", 0xB5DFB0), dragon(), INK);
        arts[1] = (p, b) -> peek(p, b, 0xFFFBD6, k(new String[] { "aa", "aa" }, "a", 0x8CCBEA), giraffe(), INK);
        arts[2] = (p, b) -> peek(
            p,
            b,
            0xDDF0FA,
            k(new String[] { ".aa.", "aaaa", "aaaa", ".aa." }, "a", 0xF7EC7A),
            canine(0x2A9BD8, WHITE, 0x101822, false),
            INK);
        arts[3] = (p, b) -> peek(
            p,
            b,
            0xE9ECEE,
            k(new String[] { "..a..", ".aaa.", "aaaaa" }, "a", 0x9BD39A),
            canine(0x8D949C, 0x3A414C, 0x3A414C, true),
            INK);
        arts[4] = (p, b) -> {
            fill(p, WHITE);
            p.c(0x8DCA74);
            for (int y = 0; y < H; y += 4) p.rect(0, y, W, 2);
            wavyPanel(p, WHITE, 0x0081C5, 11);
            for (int y = b ? 9 : 14, n = 0; y < LEG - 4; y += 9, n++) {
                p.sprite(n % 2 == 0 ? 27 : 36, y, PAW, "a", !b && n % 3 == 1 ? 0x0081C5 : 0x9DA1A8);
            }
        };
        for (int i = 5; i <= 6; i++) {
            final boolean night = i == 6;
            arts[i] = (p, b) -> {
                fill(p, night ? 0xCBCFE4 : 0xFCE0E8);
                dots(p, night ? 0xBAC0DC : 0xF8CDD8, 4);
                if (night) scatter(p, 8, 13, b ? 0 : 19, new Object[][] { k(CLOUD, "a", 0xE9EBF6),
                    k(STAR_S, "a", 0xFEECB7), k(MOON, "a", 0xFEECB7) });
                else scatter(p, 3, 12, b ? 0 : 19, new Object[][] { k(BERRY, "agw", 0xF08DA3, 0x9CCB86, WHITE),
                    k(STAR_S, "a", 0xA6DBF4), k(HEART, "a", 0xF8B9C7) });
                if (!b) p.stamp(bunny(night), night ? 0x6A6F98 : 0xD9788F, 7);
            };
        }
        arts[7] = (p, b) -> {
            fill(p, 0xE3E1F3);
            p.c(0xD1CFE8);
            for (int x = 0; x < W; x += 3) p.rect(x, 0, 1, H);
            scatter(p, 2, 11, b ? 0 : 17, new Object[][] { k(A, "a", 0x8FB93C), k(N1, "a", 0x5E9BD6), k(B, "a", 0xF08A7E),
                k(N2, "a", 0x57B3AD), k(C, "a", 0xE5A93A), k(N3, "a", 0x8E8AC6) });
            if (!b) p.stamp(gator(), 0x3E6B22, 2);
        };
        arts[8] = (p, b) -> {
            fill(p, 0xE6F6FC);
            scatter(p, 4, 9, b ? 0 : 19, new Object[][] { k(STAR_S, "a", 0xF1DC6A), k(STAR_S, "a", 0xBDD975),
                k(STAR_S, "a", 0x9EDCF2), k(STAR_S, "a", 0xF0AE9C) });
            if (!b) p.stamp(lion(), 0x8A4A38, 5);
        };
        arts[9] = (p, b) -> {
            fill(p, 0x66B4DF);
            scatter(p, 6, 13, b ? 0 : 13, new Object[][] { k(STAR_S, "a", 0xF9A33D), k(PLANET, "ab", 0xD45356, 0xF9D560),
                k(MOON, "a", 0xF9C23D), k(STAR_S, "a", WHITE), k(PLANET, "ab", 0x77C150, 0xE3F5C9) });
            if (b) return;
            P s = new P();
            P r = new P();
            r.sprite(32, 26, ROCKET, "awbyo", 0xD45356, WHITE, 0x3B7FB5, 0xF9C23D, 0xF08030);
            s.g.drawImage(r.img, 32 - 64, 26 - 52, 128, 200, null);
            p.stamp(s, INK);
        };
        arts[10] = (p, b) -> {
            fill(p, 0xCDE6F6);
            scatter(p, 9, 11, b ? 0 : 20, new Object[][] { k(STAR_S, "a", 0xF3E363),
                k(new String[] { "..a..", ".aaa.", ".aba.", "aaaaa", ".aaa." }, "ab", 0x4C9ED6, WHITE),
                k(new String[] { "...a", ".aaa", "aaa.", "aa.." }, "a", 0x68BB55),
                k(FLOWER_S, "ab", 0xEE94BE, 0xF3E363) });
            if (!b) p.stamp(dino(), 0x5A4680, 2);
        };
        arts[11] = (p, b) -> {
            fill(p, 0x3AA3D9);
            if (b) {
                scatter(p, 7, 13, 0, new Object[][] { k(CLOUD, "a", WHITE), k(STAR_S, "a", 0xF8E80A) });
                return;
            }
            scatter(p, 7, 13, 18, new Object[][] { k(CLOUD, "a", WHITE), k(STAR_S, "a", 0xF8E80A) });
            p.stamp(at(PLANE, 32, 16, "awb", 0xEA222A, WHITE, 0xF8E80A), INK);
            p.stamp(at(BUS, 32, 27, "awrk", 0xF8E80A, 0xD2E2F4, 0xEA222A, INK), INK);
            p.stamp(at(CAR, 32, 38, "awk", 0xEE503D, 0xD2E2F4, INK), INK);
        };
        arts[12] = (p, b) -> {
            fill(p, 0x9474B6);
            dots(p, 0x8465A8, 5);
            wavyPanel(p, 0xF7F2FB, 0x6DC3DE, 11);
            if (b) {
                p.sprite(32, 14, BUTTERFLY, "ab", 0xE275AF, INK).sprite(28, 28, FLOWER_S, "ab", 0xE275AF, 0xF7D85A)
                    .sprite(36, 40, BUTTERFLY, "ab", 0x6DC3DE, INK).sprite(28, 53, FLOWER_S, "ab", 0x9474B6, 0xF7D85A);
                return;
            }
            p.sprite(26, 21, LAVENDER, "abg", 0x7C54A3, 0xB19CCB, 0x8FAE3E);
            p.sprite(32, 19, LAVENDER, "abg", 0x7C54A3, 0xB19CCB, 0x8FAE3E);
            p.sprite(38, 21, LAVENDER, "abg", 0x7C54A3, 0xB19CCB, 0x8FAE3E);
            p.c(0xE275AF).rect(28, 24, 9, 2);
            p.sprite(32, 33, FLOWER, "ab", 0xE275AF, 0xF7D85A).sprite(26, 42, FLOWER_S, "ab", 0x6DC3DE, 0xF7D85A)
                .sprite(37, 44, BUTTERFLY, "ab", 0xE275AF, INK);
        };
        arts[13] = (p, b) -> {
            fill(p, 0xDCDAF0);
            scatter(p, 11, 12, b ? 0 : 15, new Object[][] { k(HEART, "a", 0xE08FAC), k(STAR_S, "a", 0xFAA837),
                k(BALLOON, "awb", 0x9CCB5C, 0xD9EFB8, 0x745589), k(FLOWER_S, "ab", 0xFAA837, 0x745589) });
            if (b) return;
            P s = new P();
            P r = at(BOAT, 32, 26, "abc", WHITE, 0x745589, 0x354A9D);
            s.g.drawImage(r.img, 32 - 64, 26 - 52, 128, 200, null);
            p.stamp(s, 0x4A3A66);
            p.c(0xBED2E7);
            for (int x = 20; x < 45; x++) p.rect(x, 36 + (x / 3) % 2, 1, 2);
        };
        arts[14] = (p, b) -> {
            fill(p, 0xEAF6FA);
            dots(p, 0xBFE4EE, 4);
            scatter(p, 12, 12, b ? 0 : 20, new Object[][] { k(FLOWER, "ab", 0xA9D8E6, WHITE), k(STAR_S, "a", 0xA3D283),
                k(STAR_S, "a", 0x0090BA), k(MOON, "a", 0xA3D283) });
            if (b) return;
            p.stamp(owl(24.5, 27, 0.8, 0x6CA9DC, 0xA3D283), INK).stamp(owl(39.5, 27, 0.8, 0xA3D283, 0x6CA9DC), INK);
            p.c(0x0090BA).rect(17, 37, 31, 2);
        };

        arts[15] = (p, b) -> {
            fill(p, 0xFFF9E6);
            scatter(p, 13, 12, b ? 0 : 18, new Object[][] { k(BALLOON, "awb", 0xEE6861, 0xFAD0CC, 0x4C4946),
                k(BALLOON, "awb", 0x7EBCE7, 0xD9ECF9, 0x4C4946), k(BALLOON, "awb", 0x5DBF8C, 0xCDEBDB, 0x4C4946),
                k(BALLOON, "awb", 0xF5D33C, 0xFFF6C4, 0x4C4946) });
            if (!b) p.stamp(bear(), 0x4C4946, 2);
        };
        arts[16] = (p, b) -> {
            fill(p, 0x8A67AD);
            scatter(p, 14, 11, b ? 0 : 19, new Object[][] { k(STAR_S, "a", 0xFAEF7E), k(STAR, "a", 0xFAEF7E),
                k(MOON, "a", 0xFAEF7E), k(STAR_S, "a", 0xB79BD1) });
            if (!b) p.stamp(rex(), 0x4A2F66, 2);
        };
        arts[17] = (p, b) -> {
            fill(p, 0x1791CE);
            scatter(p, 15, 12, b ? 0 : 19, new Object[][] { k(CLOUD, "a", 0xBDD5EE), k(STAR_S, "a", 0xFAEE6E),
                k(SHEEP, "awk", WHITE, 0xF6D9C8, INK), k(STAR_S, "a", WHITE) });
            if (!b) p.stamp(sleepyMoon(), 0x0B4F78, 3);
        };

        int scale = 4, cellW = 2 * W * scale + 60, cellH = (H + HEAD) * scale + 50, cols = 4, rows = (names.length + 3) / cols;
        BufferedImage sheet = new BufferedImage(cols * cellW, rows * cellH + 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x3B4250));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < names.length; i++) {
            int x = i % cols * cellW + 15, y = i / cols * cellH + 38;
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.drawString(names[i], x, y - 10);
            for (int s = 0; s < 2; s++) {
                BufferedImage o = onesie(arts[i], trims[i], s == 1);
                g.drawImage(o, x + s * (W * scale + 20), y, W * scale, (H + HEAD) * scale, null);
            }
        }
        File out = new File(args.length > 0 ? args[0] : "preview/onesies.png");
        ImageIO.write(sheet, "png", out);
        System.out.println(out.getAbsolutePath());

        File textures = new File("src/main/resources/assets/littlehorizons/textures");
        write(textures, "plain_white", (p, b) -> fill(p, 0xF7F7FA), 0xD9DCE6);
        for (int i = 0; i < names.length; i++) {
            write(textures, names[i].toLowerCase(java.util.Locale.ROOT).replace(' ', '_'), arts[i], trims[i]);
        }
        BufferedImage white = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int n = 0; n < 256; n++) white.setRGB(n % 16, n / 16, 0xFFFFFFFF);
        ImageIO.write(white, "png", new File(textures, "blocks/white.png"));
    }

    static void write(File textures, String key, Art art, int trim) throws Exception {
        File model = new File(textures, "models/onesie/" + key + ".png");
        File icon = new File(textures, "items/onesie/" + key + ".png");
        model.getParentFile().mkdirs();
        icon.getParentFile().mkdirs();
        ImageIO.write(worn(art, trim), "png", model);
        ImageIO.write(icon(art, trim), "png", icon);
    }

    /** 128x128, layout see ModelOnesie. No shading at the edges, the game lights the model itself. */
    static BufferedImage worn(Art art, int trim) {
        BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        for (int half = 0; half < 2; half++) {
            boolean back = half == 1;
            P p = new P();
            art.draw(p, back);
            for (int y = 0; y < 64; y++) for (int x = 0; x < W; x++) {
                if (cloth(x, y, back)) out.setRGB(x, y + 64 * half, 0xFF000000 | color(p, trim, x, y, back));
                // Below the hem only a swollen diaper is drawn; it must not show through.
                else if (!arm(x) && y >= hem(x)) out.setRGB(x, y + 64 * half, 0xFF000000 | trim);
            }
            if (!back) continue;
            // Sides: the pattern of the back without its neckline, taken from the arm columns.
            for (int y = 0; y < 64; y++) for (int x = 0; x < 16; x++) {
                int rgb = p.img.getRGB(x, y) & 0xFFFFFF;
                out.setRGB(64 + x, y, 0xFF000000 | (y >= 51 ? trim : rgb));
                if (y < SLEEVE) out.setRGB(80 + x, y, 0xFF000000 | (y >= SLEEVE - 3 ? trim : rgb));
                if (y < 16) out.setRGB(96 + x, y, 0xFF000000 | rgb);
            }
        }
        return out;
    }

    static int color(P p, int trim, int x, int y, boolean back) {
        if (!back && (y == hem(x) - 3 || y == hem(x) - 2)
            && (x == 25 || x == 26 || x == 31 || x == 32 || x == 37 || x == 38)) return WHITE;
        if (trim(x, y, back)) return trim;
        int rgb = p.img.getRGB(x, y) & 0xFFFFFF;
        boolean edge = trim(x, y - 1, back) || trim(x, y + 1, back);
        return edge ? mul(rgb >> 16, 0.86) << 16 | mul(rgb >> 8, 0.86) << 8 | mul(rgb, 0.86) : rgb;
    }

    /** The front view at a quarter of its size, with a darker border. */
    static BufferedImage icon(Art art, int trim) {
        P p = new P();
        art.draw(p, false);
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int n = 0, r = 0, g = 0, b = 0;
            for (int i = 0; i < 16; i++) {
                int px = x * 4 + i % 4, py = y * 4 + i / 4;
                if (!cloth(px, py, false)) continue;
                int rgb = color(p, trim, px, py, false);
                n++;
                r += rgb >> 16 & 255;
                g += rgb >> 8 & 255;
                b += rgb & 255;
            }
            if (n >= 8) out.setRGB(x, y, 0xFF000000 | r / n << 16 | g / n << 8 | b / n);
        }
        BufferedImage bordered = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int rgb = out.getRGB(x, y);
            if (rgb >>> 24 == 0) continue;
            boolean edge = clear(out, x - 1, y) || clear(out, x + 1, y) || clear(out, x, y - 1) || clear(out, x, y + 1)
                || y < 5 && (x == 4 || x == 11);
            double f = edge ? 0.72 : 1;
            bordered.setRGB(x, y, 0xFF000000 | mul(rgb >> 16, f) << 16 | mul(rgb >> 8, f) << 8 | mul(rgb, f));
        }
        return bordered;
    }

    static boolean clear(BufferedImage img, int x, int y) {
        return x < 0 || y < 0 || x > 15 || y > 15 || img.getRGB(x, y) >>> 24 == 0;
    }

    static P at(String[] sprite, int cx, int cy, String key, int... colors) {
        return new P().sprite(cx, cy, sprite, key, colors);
    }
}
