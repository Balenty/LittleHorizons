import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.imageio.ImageIO;

/**
 * Draws the front of the Diaper Factory controller (idle and active, each with the parts that glow in the dark) and
 * the two icons of its mode button. The active front is animated: the belt under the screen moves.
 * Usage: java scripts/GenerateFactoryTextures.java [assets/littlehorizons/textures folder]
 */
public class GenerateFactoryTextures {

    // . = casing shows through, F f = frame (light, dark), s = screen, h = diaper, H = its shade, t = tape,
    // l = lamp, B = belt frame
    static final String[] FRONT = { "................", ".FFFFFFFFFFFFFf.", ".Fssssssssssssf.",
        ".Fshhhhhhhhhhsf.", ".Ftthhhhhhhhttf.", ".Fshhhhhhhhhhsf.", ".Fsshhhhhhhhssf.",
        ".FssshhHHhhsssf.", ".Fsssshhhhssssf.", ".Fffffffffffflf.", "................",
        ".BBBBBBBBBBBBBB.", ".bbbbbbbbbbbbbb.", ".BBBBBBBBBBBBBB.", "................", "................" };

    static final int FRAMES = 4;

    // two sizes of one diaper for the mode button
    static final String[] SINGLE = { "................", "................", "................", "oooooooooooooooo",
        "ohhhhhhhhhhhhhho", "otthhhhhhhhhhtto", "ohhhhhhhhhhhhhho", "oohhhhhhhhhhhhoo", ".oohhhhhhhhhhoo.",
        "..oohhhhhhhhoo..", "...oohhhhhhoo...", "....oooooooo....", "................", "................",
        "................", "................" };
    static final String[] DOUBLE = { "................", "..oooooooooooooo", "..oHHHHHHHHHHHHo", "..oHHHHHHHHHHHHo",
        "oooooooooooooHHo", "ohhhhhhhhhhhoHHo", "otthhhhhhhttoHoo", "ohhhhhhhhhhhooo.", "oohhhhhhhhhooo..",
        ".oohhhhhhhoo....", "..oohhhhhoo.....", "...ooooooo......", "................", "................",
        "................", "................" };

    public static void main(String[] args) throws Exception {
        File textures = new File(args.length > 0 ? args[0] : "src/main/resources/assets/littlehorizons/textures");
        File blocks = new File(textures, "blocks/diaper_factory");
        File buttons = new File(textures, "gui/overlay_button");
        blocks.mkdirs();
        buttons.mkdirs();
        ImageIO.write(front(false, false, 1), "png", new File(blocks, "front.png"));
        ImageIO.write(front(false, true, 1), "png", new File(blocks, "front_glow.png"));
        ImageIO.write(front(true, false, FRAMES), "png", new File(blocks, "front_active.png"));
        ImageIO.write(front(true, true, 1), "png", new File(blocks, "front_active_glow.png"));
        Files.write(
            new File(blocks, "front_active.png.mcmeta").toPath(),
            "{\"animation\":{\"frametime\":4}}\n".getBytes(StandardCharsets.UTF_8));
        ImageIO.write(icon(SINGLE), "png", new File(buttons, "diaper_factory_single.png"));
        ImageIO.write(icon(DOUBLE), "png", new File(buttons, "diaper_factory_double.png"));
    }

    static BufferedImage front(boolean active, boolean glow, int frames) {
        BufferedImage image = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int frame = 0; frame < frames; frame++) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    char c = FRONT[y].charAt(x);
                    boolean lit = c == 'l' || active && (c == 's' || c == 'h' || c == 'H' || c == 't');
                    if (glow && !lit) continue;
                    image.setRGB(x, y + 16 * frame, color(c, active, x, frame));
                }
            }
        }
        return image;
    }

    static int color(char c, boolean active, int x, int frame) {
        switch (c) {
            case 'F':
                return 0xFFB8BCC4;
            case 'f':
                return 0xFF5A5E66;
            case 's':
                return active ? 0xFF2F7FB8 : 0xFF1C2A36;
            case 'h':
                return active ? 0xFFFFFFFF : 0xFF7C8894;
            case 'H':
                return active ? 0xFFD4E4F4 : 0xFF6A7480;
            case 't':
                return active ? 0xFF7FD0FF : 0xFF55636F;
            case 'l':
                return active ? 0xFF40FF50 : 0xFFE04030;
            case 'B':
                return 0xFF3A3D42;
            case 'b':
                return (x + FRAMES - frame) % FRAMES < 2 ? 0xFF6E727A : 0xFF24262A;
            default:
                return 0;
        }
    }

    static BufferedImage icon(String[] rows) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char c = rows[y].charAt(x);
                int color = c == 'o' ? 0xFF2E3440
                    : c == 'h' ? 0xFFFFFFFF : c == 'H' ? 0xFFC4D4E4 : c == 't' ? 0xFF50A8F0 : 0;
                image.setRGB(x, y, color);
            }
        }
        return image;
    }
}
