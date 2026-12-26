import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

/**
 * Makes the icons of the Baby Bowl: the empty white bowl with the handle of its iron spoon (baby_bowl; the head lies
 * hidden in the bowl) and the food in grey at four
 * levels (baby_bowl_food_1..4), which the game tints with the color of the sort ({@code BabyFoodSort.color}). With the
 * argument "guides" it also writes the icons "baby_bowl" and "baby_food_..." into both guides; keys and colors come
 * from BabyFoodSort.java. Usage (project folder): java scripts/GenerateBabyBowl.java [guides]
 */
public class GenerateBabyBowl {

    static final String ITEMS = "src/main/resources/assets/littlehorizons/textures/items/";
    static final String SORTS = "src/main/java/com/littlehorizons/mod/items/BabyFoodSort.java";

    /**
     * o = outline, r = rim, l = lit side, w = side, d = shaded side, i/j = inside in the shade and in the light, s/t/u =
     * spoon handle light, middle, outline.
     */
    static final String[] BOWL = {
        ".............uu.",
        "............ustu",
        "...........ustu.",
        "..........ustu..",
        ".........ustu...",
        "....ooooostu....",
        "..oorrrrsturoo..",
        ".orriiistuiirro.",
        ".oriiistuiiiiro.",
        ".orjjstujjjjjro.",
        ".orrstujjjjjrro.",
        ".olrrrrrrrrrrdo.",
        ".olwwwwwwwwwwdo.",
        "..olwwwwwwwddo..",
        "...oowwwwddoo...",
        ".....oooooo....." };

    /** The food per level: h = highlight, a = light, b = base, c = shadow. */
    static final String[][] FOOD = { {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....abbbbbc.....",
        "................",
        "................",
        "................",
        "................",
        "................" }, {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "...aabbbbbbc....",
        "....bbbbbbcc....",
        "................",
        "................",
        "................",
        "................",
        "................" }, {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....aab..bbb....",
        "...aabb..bbbb...",
        "...abbbbbbbbc...",
        "....bbbbbbcc....",
        "................",
        "................",
        "................",
        "................",
        "................" }, {
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....ahha..ab....",
        "...ahhaa.abbb...",
        "..aahaabbbbbbb..",
        "..abbbbbbbbbbc..",
        "...bbbbbbbbcc...",
        "................",
        "................",
        "................",
        "................",
        "................" } };

    static BufferedImage bowl;
    static BufferedImage[] food;

    static void draw() {
        bowl = draw(BOWL, "orlwdijstu", 0x4A5564, 0xFFFFFF, 0xF4F6F9, 0xE3E8EE, 0xBBC4CF, 0xA9B3C0, 0xCDD4DD, 0xEEF2F6,
            0xAEB8C3, 0x4F5965);
        food = new BufferedImage[FOOD.length];
        for (int i = 0; i < food.length; i++) food[i] = draw(FOOD[i], "habc", 0xFFFFFF, 0xF2F2F2, 0xDEDEDE, 0xC2C2C2);
    }

    public static void main(String[] args) throws Exception {
        draw();
        ImageIO.write(bowl, "png", new File(ITEMS + "baby_bowl.png"));
        for (int i = 0; i < food.length; i++) {
            ImageIO.write(food[i], "png", new File(ITEMS + "baby_bowl_food_" + (i + 1) + ".png"));
        }
        if (args.length > 0 && args[0].equals("guides")) guides();
    }

    static BufferedImage draw(String[] rows, String keys, int... colors) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int i = keys.indexOf(rows[y].charAt(x));
            if (i >= 0) out.setRGB(x, y, 0xFF000000 | colors[i]);
        }
        return out;
    }

    /** What the game shows: the food multiplied with the color, on top of the bowl. Level 0 is empty. */
    static BufferedImage tinted(int level, int color) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int f = level == 0 ? 0 : food[level - 1].getRGB(x, y);
            if (f >>> 24 == 0) {
                out.setRGB(x, y, bowl.getRGB(x, y));
                continue;
            }
            int rgb = 0xFF000000;
            for (int shift = 0; shift <= 16; shift += 8) {
                rgb |= (f >> shift & 0xFF) * (color >> shift & 0xFF) / 255 << shift;
            }
            out.setRGB(x, y, rgb);
        }
        return out;
    }

    private static void guides() throws Exception {
        for (String guide : new String[] { "docs/LittleHorizons-Guide.html", "docs/LittleHorizons-Guide-EN.html" }) {
            Path path = new File(guide).toPath();
            String html = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            html = icon(html, "baby_bowl", tinted(0, 0));
            Matcher sort = Pattern.compile("[A-Z_]+\\(\"([a-z_]+)\", 0x([0-9A-F]{6}), BottleFill")
                .matcher(new String(Files.readAllBytes(new File(SORTS).toPath()), StandardCharsets.UTF_8));
            while (sort.find()) {
                html = icon(html, "baby_food_" + sort.group(1), tinted(FOOD.length, Integer.parseInt(sort.group(2), 16)));
            }
            Files.write(path, html.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Replaces the icon of a guide, or adds it in front of the icon "baby_bottle". */
    static String icon(String html, String name, BufferedImage image) throws Exception {
        BufferedImage big = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        big.createGraphics().drawImage(image, 0, 0, 64, 64, null);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(big, "png", png);
        String key = "\"" + name + "\":\"data:image/png;base64,";
        String entry = key + Base64.getEncoder().encodeToString(png.toByteArray()) + "\"";
        int start = html.indexOf(key);
        if (start >= 0) {
            return html.substring(0, start) + entry + html.substring(html.indexOf('"', start + key.length()) + 1);
        }
        int at = html.indexOf("\"baby_bottle\":\"");
        if (at < 0) throw new IllegalStateException("no icon baby_bottle");
        return html.substring(0, at) + entry + "," + html.substring(at);
    }
}
