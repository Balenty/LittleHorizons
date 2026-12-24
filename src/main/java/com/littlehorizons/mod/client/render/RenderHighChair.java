package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.TileEntityHighChair;
import com.littlehorizons.mod.items.BabyFoodSort;
import com.littlehorizons.mod.items.BottleFill;
import com.littlehorizons.mod.items.ItemBabyBottle;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemBabyFood;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D High Chair with the two items on its tray, in the four Crib styles. The tray points to +Z. */
@SideOnly(Side.CLIENT)
public class RenderHighChair extends TileEntitySpecialRenderer implements IItemRenderer {

    // { frame, accent, seat, cushion }, matching RenderCrib
    private static final int[][] STYLES = { { 0xF5F5F7, 0xE2E4EA, 0xE2E4EA, 0x9EA2AA }, // 0 White
        { 0xC49562, 0xA87A48, 0xA87A48, 0xFFE399 }, // 1 Oak
        { 0x8CCCF0, 0x6DB5DE, 0x6DB5DE, 0x99B2E0 }, // 2 Pastel Blue
        { 0xF5AFC8, 0xE394B2, 0xE394B2, 0xE099A8 } // 3 Pastel Pink
    };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int meta = te.getBlockMetadata();
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(-90.0F * BlockHighChair.facingOf(meta), 0F, 1F, 0F);
        drawChair(BlockHighChair.styleOf(meta), RenderMatDecor.lift(te) * 16);
        if (te instanceof TileEntityHighChair && te.getWorldObj() != null) {
            for (int i = 0; i < TileEntityHighChair.PLACES; i++) {
                drawMeal(te, ((TileEntityHighChair) te).get(i), i == 0 ? -0.2 : 0.2);
            }
        }
        GL11.glPopMatrix();
    }

    /**
     * Food lies flat on the tray, upright for the sitting player; bottles and bowls stand on it.
     */
    private static void drawMeal(TileEntity te, ItemStack stack, double x) {
        if (stack == null) return;
        if (stack.getItem() instanceof ItemBabyBottle) {
            BottleFill fill = BottleFill.of(stack);
            drawBottle(x * 16, ItemBabyBottle.sipsLeft(stack), fill == null ? GLASS : fill.color);
            return;
        }
        if (stack.getItem() instanceof ItemBabyBowl) {
            BabyFoodSort sort = BabyFoodSort.inBowl(stack);
            drawBowl(x * 16, WHITE, true, ItemBabyBowl.sipsLeft(stack), sort == null ? 0 : sort.color);
            return;
        }
        if (stack.getItem() instanceof ItemBabyFood) {
            drawBowl(x * 16, WOOD, true, ItemBabyBowl.MAX_SIPS, BabyFoodSort.of(stack).color);
            return;
        }
        if (stack.getItem() == Items.bowl) {
            drawBowl(x * 16, WOOD, false, 0, 0);
            return;
        }
        ItemStack one = stack.copy();
        one.stackSize = 1;
        EntityItem entity = new EntityItem(te.getWorldObj(), 0, 0, 0, one);
        entity.hoverStart = 0.0F;
        boolean before = RenderItem.renderInFrame;
        RenderItem.renderInFrame = true;
        GL11.glPushMatrix();
        // The sprite is drawn 0.126 above its origin, so its middle ends up in the middle of the tray.
        GL11.glTranslated(x, 19.95 / 16, 0.168);
        GL11.glRotatef(180.0F, 0F, 1F, 0F);
        GL11.glRotatef(-90.0F, 1F, 0F, 0F);
        GL11.glScalef(0.62F, 0.62F, 0.62F);
        // Lit like an entity, a lying sprite is only half as bright as the tray around it.
        GL11.glDisable(GL11.GL_LIGHTING);
        RenderManager.instance.renderEntityWithPosYaw(entity, 0, 0, 0, 0, 0);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
        RenderItem.renderInFrame = before;
        GL11.glColor4f(1F, 1F, 1F, 1F); // tinted items leave their color behind
    }

    private static final int GLASS = 0xB9CBD6;
    private static final int GLASS_EDGE = 0x76B4D4;
    private static final int OUTLINE = 0x2B3A4A;
    private static final double TRAY_TOP = 19.6;
    /** Between the front and back rim of the tray. */
    private static final double TRAY_MIDDLE = 4.6;

    /** Baby Bottle in the colors of its icon, the drink sinks by 0.37 pixels per sip. */
    private static void drawBottle(double x, int sips, int drink) {
        double floor = TRAY_TOP + 0.3;
        double top = floor + 3.2;
        double level = floor + 0.37 * sips;
        RenderUtil.beginColorBoxes();
        part(x, TRAY_TOP, floor, 1.2, OUTLINE);
        if (sips > 0) part(x, floor, level, 1.08, drink);
        part(x, level, top, 1.08, GLASS);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double cx = x + sx * 1.05;
                double cz = TRAY_MIDDLE + sz * 1.05;
                box(cx - 0.15, floor, cz - 0.15, cx + 0.15, top, cz + 0.15, GLASS_EDGE);
            }
        }
        part(x, top, top + 0.25, 1.2, OUTLINE);
        part(x, top + 0.25, top + 0.7, 0.95, 0x5BA4CF);
        part(x, top + 0.7, top + 1.35, 0.5, 0xF4D98C);
        part(x, top + 1.35, top + 1.75, 0.3, 0xD9B45A);
        RenderUtil.endColorBoxes();
    }

    // { foot, side, rim, inside }
    private static final int[] WOOD = { 0x6E4A2A, 0x8A5F38, 0xA97A4C, 0x6E4A2A };
    private static final int[] WHITE = { 0x8E98A6, 0xE9EDF2, 0xFFFFFF, 0xC3CBD5 };
    private static final int SPOON = 0xAEB7C2;

    /** Small round bowl. The food sinks by 0.1 pixels per spoon, and only a (nearly) full bowl is heaped. */
    private static void drawBowl(double x, int[] colors, boolean spoon, int spoonsLeft, int food) {
        double y = TRAY_TOP;
        RenderUtil.beginColorBoxes();
        round(x, y, y + 0.35, 1.15, 0.75, colors[0]);
        round(x, y + 0.35, y + 0.9, 1.6, 1.05, colors[1]);
        wall(x, y + 0.9, y + 1.75, colors[1]);
        wall(x, y + 1.75, y + 2.0, colors[2]);
        round(x, y + 0.9, y + 0.95, 1.55, 1.15, colors[3]);
        if (spoonsLeft > 0) {
            round(x, y + 0.95, y + 0.85 + 0.1 * spoonsLeft, 1.55, 1.15, food);
            if (spoonsLeft > 6) {
                double z = TRAY_MIDDLE;
                box(x - 1.0, y + 1.5, z - 0.75, x + 0.45, y + 1.85, z + 0.65, food);
            }
        }
        if (spoon) {
            GL11.glPushMatrix();
            GL11.glTranslated((x + 0.6) / 16, (y + 1.4) / 16, (TRAY_MIDDLE + 0.2) / 16);
            GL11.glRotatef(-42.0F, 0F, 0F, 1F);
            // Only the handle, its lower end touches the floor: the head is hidden in the bowl.
            box(-0.13, -0.6, -0.13, 0.13, 2.7, 0.13, SPOON);
            GL11.glPopMatrix();
        }
        RenderUtil.endColorBoxes();
    }

    /** A square with its corners cut off: two crossed boxes. */
    private static void round(double x, double y0, double y1, double half, double side, int rgb) {
        box(x - half, y0, TRAY_MIDDLE - side, x + half, y1, TRAY_MIDDLE + side, rgb);
        box(x - side, y0, TRAY_MIDDLE - half, x + side, y1, TRAY_MIDDLE + half, rgb);
    }

    /** Ring around the food: four sides and four corners. */
    private static void wall(double x, double y0, double y1, int rgb) {
        for (int side = -1; side <= 1; side += 2) {
            double in = side * 1.55;
            double out = side * 1.95;
            double lo = Math.min(in, out);
            double hi = Math.max(in, out);
            box(x + lo, y0, TRAY_MIDDLE - 1.15, x + hi, y1, TRAY_MIDDLE + 1.15, rgb);
            box(x - 1.15, y0, TRAY_MIDDLE + lo, x + 1.15, y1, TRAY_MIDDLE + hi, rgb);
            for (int end = -1; end <= 1; end += 2) {
                double cx = x + side * 1.35;
                double cz = TRAY_MIDDLE + end * 1.35;
                box(cx - 0.2, y0, cz - 0.2, cx + 0.2, y1, cz + 0.2, rgb);
            }
        }
    }

    private static void part(double x, double y0, double y1, double half, int rgb) {
        box(x - half, y0, TRAY_MIDDLE - half, x + half, y1, TRAY_MIDDLE + half, rgb);
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        RenderUtil.boxRgb(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16, rgb);
    }

    /** @param floor where the legs start: on the ground (0) or on top of the Playmat; the rest keeps its height */
    private static void drawChair(int style, double floor) {
        int frame = STYLES[style & 3][0];
        int accent = STYLES[style & 3][1];
        int seat = STYLES[style & 3][2];
        int cushion = STYLES[style & 3][3];

        RenderUtil.beginColorBoxes();
        for (int side = -1; side <= 1; side += 2) {
            double in = side * 5.2;
            double out = side * 7.2;
            double x0 = Math.min(in, out);
            double x1 = Math.max(in, out);
            // Back leg, continued as the post of the backrest, and front leg up to the armrest
            box(x0, floor, -7, x1, 27, -5, frame);
            box(x0, floor, 4.4, x1, 17.4, 6.4, frame);
            // Side brace and armrest
            box(x0 + 0.6, 3.4, -5.4, x1 - 0.6, 4.6, 4.8, accent);
            box(x0 - 0.2, 17, -5.2, x1 + 0.2, 18.5, 6.8, accent);
        }
        // Seat with cushion
        box(-6.6, 10, -6.4, 6.6, 12, 5.8, seat);
        box(-4.9, 11.8, -5, 4.9, 12.6, 5.4, cushion);
        // Backrest with cushion and top bar
        box(-5.6, 11.6, -6.7, 5.6, 26.4, -5.7, accent);
        box(-4.4, 13.4, -5.9, 4.4, 24.6, -5.1, cushion);
        box(-7.5, 26, -7.3, 7.5, 28, -4.8, frame);
        // Footrest
        box(-5.6, 5, 4.9, 5.6, 6, 7.5, accent);
        // Tray with raised rim
        box(-7.4, 18.3, 1.4, 7.4, 19.6, 7.8, frame);
        box(-7.5, 18.9, 1.3, -6.7, 20.3, 7.9, accent);
        box(6.7, 18.9, 1.3, 7.5, 20.3, 7.9, accent);
        box(-6.8, 19.0, 1.35, 6.8, 20.2, 2.1, accent);
        box(-6.8, 19.0, 7.1, 6.8, 20.2, 7.85, accent);
        RenderUtil.endColorBoxes();
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0F, -0.55F, 0F);
            GL11.glScalef(0.65F, 0.65F, 0.65F);
        } else {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
            GL11.glScalef(0.6F, 0.6F, 0.6F);
        }
        drawChair(item.getItemDamage(), 0.0D);
        GL11.glPopMatrix();
    }
}
