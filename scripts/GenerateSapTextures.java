import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import javax.imageio.ImageIO;

import com.littlehorizons.mod.undergarment.DiaperType;

/**
 * Makes the powder textures of Superabsorbent Polymer, Surface-Crosslinked SAP and Graphene-SAP in the full color of
 * their diaper ({@code DiaperType.color()}), updates their icons in both guides and draws a preview.
 * Usage (project folder, after a build): java -cp build/classes/java/main scripts/GenerateSapTextures.java
 */
public class GenerateSapTextures {

    static final String ITEMS = "src/main/resources/assets/littlehorizons/textures/items/";

    /** o = outline, h = highlight, b = base, l = lit edge, g = grain, s = shadow. */
    static final String[] POWDER = { "................", "................", "................", ".......oo.......",
        "......ohho......", ".....ohbblo.....", "....ohbbbbso....", "...ohbbgbbbso...", "..ohbbbbbgbbso..",
        ".ohbbgbbbbbbsso.", ".obbbbbsgbbssso.", ".osbbsbbbbsssso.", "..ossssssssssoo.", "...oooooooooo...",
        "................", "................" };

    public static void main(String[] a) throws Exception {
        String[] names = { "sap_powder", "surface_crosslinked_sap", "graphene_sap" };
        DiaperType[] types = { DiaperType.SAP, DiaperType.NIGHT, DiaperType.NANO };
        for (int i = 0; i < names.length; i++) {
            BufferedImage image = powder(types[i].color());
            ImageIO.write(image, "png", new File(ITEMS + names[i] + ".png"));
            BufferedImage big = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            big.createGraphics().drawImage(image, 0, 0, 64, 64, null);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(big, "png", png);
            String icon = "\"" + names[i] + "\":\"data:image/png;base64,"
                + Base64.getEncoder().encodeToString(png.toByteArray()) + "\"";
            for (String guide : new String[] { "docs/LittleHorizons-Guide.html", "docs/LittleHorizons-Guide-EN.html" }) {
                Path path = new File(guide).toPath();
                String html = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
                String key = "\"" + names[i] + "\":\"data:image/png;base64,";
                int start = html.indexOf(key);
                if (start < 0 || html.indexOf(key, start + 1) >= 0) throw new IllegalStateException(guide + ": " + key);
                int end = html.indexOf('"', start + key.length()) + 1;
                Files.write(path, (html.substring(0, start) + icon + html.substring(end)).getBytes(StandardCharsets.UTF_8));
            }
        }
        preview(names, types);
    }

    static BufferedImage powder(int color) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int rgb;
            switch (POWDER[y].charAt(x)) {
                case 'h': rgb = mix(0xFFFFFF, color, 0.22F); break;
                case 'b': rgb = mix(0xFFFFFF, color, 0.58F); break;
                case 'l': rgb = mix(0xFFFFFF, color, 0.70F); break;
                case 'g': rgb = mix(0x000000, color, 0.90F); break;
                case 's': rgb = mix(0x000000, mix(0xFFFFFF, color, 0.80F), 0.84F); break;
                case 'o': rgb = mix(0x000000, color, 0.48F); break;
                default: continue;
            }
            out.setRGB(x, y, 0xFF000000 | rgb);
        }
        return out;
    }

    /** {@code part} of {@code to}, the rest {@code from}. */
    static int mix(int from, int to, float part) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int f = from >> shift & 255;
            out |= Math.round(f + ((to >> shift & 255) - f) * part) << shift;
        }
        return out;
    }

    /** One row per tier (powder, diaper, booster), then the other pale powders and gels; each 1x and 4x. */
    static void preview(String[] names, DiaperType[] types) throws Exception {
        BufferedImage out = new BufferedImage(520, 330, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        String[] boosters = { "sap_booster", "night_booster", "nano_booster" };
        for (int i = 0; i < 3; i++) {
            draw(g, names[i], 0xFFFFFF, 10, 10 + i * 80);
            draw(g, "diaper_white", types[i].tint(), 110, 10 + i * 80);
            draw(g, boosters[i], 0xFFFFFF, 210, 10 + i * 80);
        }
        String[] others = { "sap_gel", "dry_sap_gel", "baby_powder", "diaper_booster", "rash_cream" };
        for (int i = 0; i < others.length; i++) draw(g, others[i], 0xFFFFFF, 10 + i * 100, 255);
        ImageIO.write(out, "png", new File("preview/sap-colors.png"));
    }

    static void draw(Graphics2D g, String name, int tint, int x, int y) throws Exception {
        BufferedImage in = ImageIO.read(new File(ITEMS + name + ".png"));
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < in.getHeight(); j++) for (int i = 0; i < in.getWidth(); i++) {
            int c = in.getRGB(i, j);
            int rgb = c & 0xFF000000;
            for (int shift = 16; shift >= 0; shift -= 8) {
                rgb |= Math.round((c >> shift & 255) * (tint >> shift & 255) / 255F) << shift;
            }
            out.setRGB(i, j, rgb);
        }
        g.drawImage(out, x, y + 24, 16, 16, null);
        g.drawImage(out, x + 22, y, 64, 64, null);
    }
}
