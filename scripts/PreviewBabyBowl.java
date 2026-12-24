import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

/**
 * Enlarged icons of the Baby Bowl as preview/baby-bowl.png: all sorts at all levels, the last row empty.
 * Usage (project folder): java scripts/PreviewBabyBowl.java
 */
public class PreviewBabyBowl {

    public static void main(String[] args) throws Exception {
        GenerateBabyBowl.draw();
        Matcher sort = Pattern.compile("[A-Z_]+\\(\"([a-z_]+)\", 0x([0-9A-F]{6}), BottleFill")
            .matcher(new String(Files.readAllBytes(new File(GenerateBabyBowl.SORTS).toPath()), "UTF-8"));
        BufferedImage out = new BufferedImage(13 * 104 + 8, 5 * 140 + 24, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x2E3440));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        for (int x = 8; sort.find(); x += 104) {
            g.setColor(Color.WHITE);
            g.drawString(sort.group(1), x, 16);
            for (int row = 0; row < 5; row++) {
                BufferedImage icon = GenerateBabyBowl.tinted(4 - row, Integer.parseInt(sort.group(2), 16));
                int y = 24 + row * 140;
                g.setColor(new Color(0x8B8B8B));
                g.fillRect(x, y, 96, 96);
                g.fillRect(x, y + 99, 34, 34);
                g.drawImage(icon, x, y, 96, 96, null);
                g.drawImage(icon, x + 1, y + 100, 32, 32, null);
            }
        }
        ImageIO.write(out, "png", new File("preview/baby-bowl.png"));
    }
}
