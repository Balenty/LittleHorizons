import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Draws the icons of Mittens, Booties, Grippy Socks and Bonnet (textures/items/clothes) from the worn textures of the
 * onesies, like ModelClothes does for the worn clothes.
 * Usage: java scripts/GenerateClothes.java [textures folder]   (after scripts/PreviewOnesies.java)
 */
public class GenerateClothes {

    static final String[] DESIGNS = { "plain_white", "peekabu_dragon", "peekabu_giraffe", "peekabu_husky",
        "peekabu_raccoon", "little_pawz", "bunnyhopps_day" };

    // p = cloth, t = trim, o = outline, s = trim in the shade; 8 wide rows are mirrored to the right
    static final String[] MITTENS = { "", "...oooo.", "..oppppo", "..oppppo", "..oppppo", "..oppppo", ".ooppppo",
        "oppppppo", "oppppppo", ".opppppo", "..oppppo", "..otttto", "..osssso", "..otttto", "...oooo." };
    static final String[] BOOTIES = { "", "", "..ooooooo", ".ottttttto", ".osssssso", "..opppppo", "..opppppo",
        "..opppppooo", "..oppppppppoo", "..opppppppptto", "..oppppppppttto", "..oppppppppttto", "..ossssssssssso",
        "...ooooooooooo" };
    static final String[] SOCKS = { "", "...oooooo", "...otttto", "...osssso", "...oppppo", "...oppppo", "...oppppo",
        "...oppppo", "...oppppo", "...oppppoooo", "...oppppppppo", "...ottppppptto", "...ottppppptto",
        "....oooooooo", "....ss.ss.ss" };
    static final String[] BONNET = { "", "....oooo", "..oopppp", ".opppppp", ".opptsts", "opptsooo", "oppto...",
        "oppso...", "oppto...", "oppso...", ".opto...", "..osoooo", "...ooost", "....otot", "....osoo", ".....o.." };

    public static void main(String[] args) throws Exception {
        File textures = new File(args.length > 0 ? args[0] : "src/main/resources/assets/littlehorizons/textures");
        String[] names = { "mittens", "booties", "grippy_socks", "bonnet" };
        String[][] shapes = { MITTENS, BOOTIES, SOCKS, BONNET };
        for (String design : DESIGNS) {
            BufferedImage worn = ImageIO.read(new File(textures, "models/onesie/" + design + ".png"));
            for (int i = 0; i < names.length; i++) {
                File out = new File(textures, "items/clothes/" + names[i] + "_" + design + ".png");
                out.getParentFile().mkdirs();
                ImageIO.write(icon(worn, shapes[i]), "png", out);
            }
        }
    }

    static BufferedImage icon(BufferedImage worn, String[] rows) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int trim = worn.getRGB(8, 16);
        for (int y = 0; y < rows.length; y++) {
            String row = rows[y];
            if (row.length() == 8) row += new StringBuilder(row).reverse();
            for (int x = 0; x < row.length(); x++) {
                int cloth = worn.getRGB(24 + x, 76 + y);
                switch (row.charAt(x)) {
                    case 'p':
                        out.setRGB(x, y, cloth);
                        break;
                    case 't':
                        out.setRGB(x, y, trim);
                        break;
                    case 's':
                        out.setRGB(x, y, shade(trim, 0.85));
                        break;
                    case 'o':
                        out.setRGB(x, y, shade(trim, 0.6));
                        break;
                    default:
                        break;
                }
            }
        }
        return out;
    }

    static int shade(int rgb, double f) {
        int r = (int) ((rgb >> 16 & 255) * f), g = (int) ((rgb >> 8 & 255) * f), b = (int) ((rgb & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
