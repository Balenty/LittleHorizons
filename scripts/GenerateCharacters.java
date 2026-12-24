import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;

/**
 * Builds the HUD mascots snow_leopard, golden_retriever and fox from the existing hand-made ones (tiger, bunny, husky),
 * so expressions, tears, sweat and the pacifier position stay identical.
 * Usage: java scripts/GenerateCharacters.java <characters folder>
 */
public class GenerateCharacters {

    static final String[] FRAMES = { "accident1", "accident2", "calm1", "calm2", "delay1", "delay2", "major1", "major2",
        "minor1", "minor2", "rash1", "rash2", "relief1", "relief2", "pacifier_detail", "pacifier_shield" };
    static final int OUT = 0x1c2028;

    static int[][] src;
    static int[][] dst;
    static boolean eyes;

    public static void main(String[] a) throws Exception {
        File root = new File(a[0]);
        String[][] jobs = { { "tiger", "snow_leopard" }, { "bunny", "golden_retriever" }, { "husky", "fox" } };
        for (String[] job : jobs) {
            File out = new File(root, job[1]);
            out.mkdirs();
            for (String f : FRAMES) {
                BufferedImage in = ImageIO.read(new File(root, job[0] + "/" + f + ".png"));
                src = new int[32][32];
                dst = new int[32][32];
                eyes = false;
                for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
                    int p = in.getRGB(2 * x, 2 * y);
                    src[y][x] = (p >>> 24) == 0 ? -1 : p & 0xFFFFFF;
                    dst[y][x] = src[y][x];
                    if (src[y][x] == 0x241810) eyes = true;
                }
                if (!f.startsWith("pacifier")) {
                    if (job[1].equals("snow_leopard")) snowLeopard();
                    else if (job[1].equals("golden_retriever")) retriever();
                    else fox();
                }
                keepEffectCentres();
                BufferedImage o = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                    int c = dst[y / 2][x / 2];
                    if (c >= 0) o.setRGB(x, y, 0xFF000000 | c);
                }
                ImageIO.write(o, "png", new File(out, f + ".png"));
            }
        }
    }

    /** The white middle of sweat drops and sparkles is no fur. */
    static void keepEffectCentres() {
        Set<Integer> fx = new HashSet<Integer>(Arrays.asList(0x66e6ff, 0x5cc8ff, 0xb8ecff));
        for (int y = 1; y < 31; y++) for (int x = 1; x < 31; x++) {
            if (src[y][x] != 0xffffff) continue;
            int n = (fx.contains(src[y - 1][x]) ? 1 : 0) + (fx.contains(src[y + 1][x]) ? 1 : 0)
                + (fx.contains(src[y][x - 1]) ? 1 : 0)
                + (fx.contains(src[y][x + 1]) ? 1 : 0);
            if (n >= 3) dst[y][x] = 0xffffff;
        }
    }

    /** White of the open eyes (same place in all mascots). */
    static boolean sclera(int x, int y) {
        if (!eyes) return false;
        switch (y) {
            case 15:
                return x >= 7 && x <= 9 || x >= 20 && x <= 22;
            case 16:
                return x == 7 || x == 8 || x == 20 || x == 21;
            case 17:
                return x == 7;
            case 18:
                return x == 7 || x == 8 || x == 24;
            default:
                return false;
        }
    }

    static void snowLeopard() {
        // Rosettes on the left half (x, y), mirrored to the right; D = dark ring, M = gray centre.
        int[][] dark = { { 15, 9 }, { 12, 9 }, { 11, 10 }, { 12, 11 }, { 15, 12 }, { 14, 13 }, { 8, 10 }, { 12, 14 }, { 4, 16 },
            { 5, 15 }, { 5, 18 }, { 3, 18 }, { 7, 20 }, { 6, 21 }, { 8, 22 }, { 4, 20 } };
        int[][] mid = { { 12, 10 }, { 13, 10 }, { 15, 13 }, { 5, 16 }, { 4, 18 }, { 7, 21 } };
        boolean[][] fur = new boolean[32][32];
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            switch (src[y][x]) {
                case 0x2b2018: // stripes and ear backs
                    dst[y][x] = y < 9 ? 0x6d7683 : 0xdde2ea;
                    fur[y][x] = y >= 9;
                    break;
                case 0xfff593:
                case 0xf59322:
                    dst[y][x] = 0xdde2ea;
                    fur[y][x] = true;
                    break;
                case 0xffb44c:
                    dst[y][x] = 0xeef1f6;
                    fur[y][x] = true;
                    break;
                case 0xd47211:
                    dst[y][x] = 0xb9c1cd;
                    fur[y][x] = true;
                    break;
                case 0xfff8e8:
                    dst[y][x] = 0xf6f8fb;
                    break;
                case 0xe8dec8:
                    dst[y][x] = 0xccd4df;
                    break;
                case 0x1d6e3f:
                    dst[y][x] = 0x2c6673;
                    break;
                case 0x3eb864:
                    dst[y][x] = 0x62b9b4;
                    break;
                case 0xb4f065:
                    dst[y][x] = 0xc8f2e2;
                    break;
                default:
                    break;
            }
        }
        for (int m = 0; m < 2; m++) {
            for (int[] p : dark) spot(fur, m == 0 ? p[0] : 31 - p[0], p[1], 0x4b525f);
            for (int[] p : mid) spot(fur, m == 0 ? p[0] : 31 - p[0], p[1], 0xa3abb8);
        }
    }

    static void spot(boolean[][] fur, int x, int y, int c) {
        if (fur[y][x]) dst[y][x] = c;
    }

    static void fox() {
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            int c = src[y][x];
            int d = Math.min(x, 31 - x); // distance from the edge, 15 = centre
            switch (c) {
                case 0x343d4d:
                    dst[y][x] = y < 8 ? 0x3a261e : 0xd9691a;
                    break;
                case 0x475369:
                    dst[y][x] = 0xee8128;
                    break;
                case 0x5d6b85:
                    dst[y][x] = 0xffa04a;
                    break;
                case 0xffffff:
                    if (sclera(x, y)) break;
                    // Orange forehead that tapers down the bridge of the nose, white cheeks.
                    if (y <= 15 || y == 16 && d >= 9 || y == 17 && d >= 11 || y == 18 && d >= 13 || y == 19 && d >= 14) {
                        dst[y][x] = y == 12 && d <= 10 ? 0xffa04a : 0xee8128;
                    }
                    break;
                case 0xf5f8fc:
                    dst[y][x] = y <= 13 ? 0xee8128 : y <= 17 ? 0xd9691a : 0xfff7ec;
                    break;
                case 0xbac9dc:
                    dst[y][x] = 0xe6d3bf;
                    break;
                case 0xdce6f2:
                    dst[y][x] = 0xf3e4d3;
                    break;
                case 0x14589c:
                    dst[y][x] = 0x7a3b08;
                    break;
                case 0x36a4f0:
                    dst[y][x] = 0xd98a12;
                    break;
                case 0x9befff:
                    dst[y][x] = 0xffd65e;
                    break;
                default:
                    break;
            }
        }
    }

    static void retriever() {
        Set<Integer> effects = new HashSet<Integer>(
            Arrays.asList(0x66e6ff, 0x5cc8ff, 0xb8ecff, 0x5c1010, 0xff3b30, 0xffd466));
        boolean up = src[2][8] >= 0; // bunny ears stand up in the relaxed frames
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            int d = Math.min(x, 31 - x);
            int c = src[y][x];
            if (y <= 10 || y <= 14 && d <= 6) {
                dst[y][x] = -1; // no rabbit ears; head top and ears are drawn below
                continue;
            }
            if (!up && (y == 11 && d <= 8 || y == 12 && d <= 7)) {
                dst[y][x] = 0xf6cb78;
                continue;
            }
            switch (c) {
                case 0xffffff:
                    if (sclera(x, y)) break;
                    dst[y][x] = y >= 17 && d >= 12 ? 0xfdeac0 : 0xf6cb78;
                    break;
                case 0xfcf9f5:
                    dst[y][x] = 0xefb95c;
                    break;
                case 0xfadce4:
                    dst[y][x] = 0xf6cb78;
                    break;
                case 0xede4dc:
                    dst[y][x] = d >= 11 ? 0xfdeac0 : 0xe3a548;
                    break;
                case 0xd6c9be:
                    dst[y][x] = 0xcf8f38;
                    break;
                case 0xf28ca4:
                case 0xd96c86:
                    dst[y][x] = 0x222630;
                    break;
                case 0xffc4d2:
                    dst[y][x] = 0x727d94;
                    break;
                case 0x7d1f45:
                    dst[y][x] = 0x4a2510;
                    break;
                case 0xc93c6d:
                    dst[y][x] = 0x8b4a1c;
                    break;
                case 0xff9eb8:
                    dst[y][x] = 0xd9954a;
                    break;
                default:
                    break;
            }
        }
        // Head top with a small tuft; rows 7..10.
        String[] top = { "...............#", "..........#####+", "........##++++++", ".......#++++++++" };
        for (int r = 0; r < top.length; r++) for (int x = 0; x < 16; x++) half(x, 7 + r, top[r].charAt(x));
        for (int y = 11; y <= 14; y++) {
            half(6, y, '=');
            half(5, y, '=');
        }
        // Floppy ears, one pixel lower when the mascot is upset.
        String[] ear = { "......###", "....##EEE#", "...#EEEEE#", "..#EEEEEE#", "..#EEEEE#", ".#EEEEE#", ".#EEEE#",
            ".#EEEE#", ".#EEEE#", ".#EEEE#", ".#eEEE#", ".#eeEE#", "..#ee#", "...##" };
        int y0 = up ? 8 : 9;
        for (int r = 0; r < ear.length; r++) for (int x = 0; x < ear[r].length(); x++) {
            // Never cover the eyebrows and eyes.
            if (y0 + r >= 11 && x >= 7 && src[y0 + r][x] == OUT && ear[r].charAt(x) != '.' && x >= 8) continue;
            half(x, y0 + r, ear[r].charAt(x));
        }
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            if (effects.contains(src[y][x])) dst[y][x] = src[y][x];
        }
    }

    static void half(int x, int y, char k) {
        int c;
        switch (k) {
            case '#':
                c = OUT;
                break;
            case '+':
                c = 0xf6cb78;
                break;
            case '=':
                c = 0xefb95c;
                break;
            case 'E':
                c = 0xdb9a44;
                break;
            case 'e':
                c = 0xc07f2e;
                break;
            default:
                return;
        }
        dst[y][x] = c;
        dst[y][31 - x] = c;
    }
}
