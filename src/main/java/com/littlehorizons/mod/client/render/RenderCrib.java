package com.littlehorizons.mod.client.render;

import net.minecraft.block.BlockBed;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.TileEntityCrib;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D slatted nursery Crib TESR + item renderer in 4 styles (White, Oak, Pastel Blue, Pastel Pink). */
@SideOnly(Side.CLIENT)
public class RenderCrib extends TileEntitySpecialRenderer implements IItemRenderer {

    // { frame, railAccent, mattress, blanket }
    // Item lighting multiplies top faces by about 1.37 and clamps at 255: a blanket channel above 0xBA turns white in
    // game, so the tint only shows in channels below that.
    private static final int[][] STYLES = { { 0xF5F5F7, 0xE2E4EA, 0xFFFDF5, 0x9EA2AA }, // 0 White
        { 0xC49562, 0xA87A48, 0xFFFDF5, 0xFFE399 }, // 1 Oak
        { 0x8CCCF0, 0x6DB5DE, 0xFFFFFF, 0x99B2E0 }, // 2 Pastel Blue
        { 0xF5AFC8, 0xE394B2, 0xFFFFFF, 0xE099A8 } // 3 Pastel Pink
    };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int meta = te.getBlockMetadata();
        int dir = BlockBed.getDirection(meta);
        boolean head = BlockBed.isBlockHeadOfBed(meta);
        int style = te instanceof TileEntityCrib ? ((TileEntityCrib) te).getStyle() : 0;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        // Dir 0=+Z, 1=-X, 2=-Z, 3=+X; in local coords +Z is toward the head end.
        GL11.glRotatef(-90.0F * dir, 0F, 1F, 0F);
        drawHalf(head, false, style, RenderMatDecor.lift(te));
        GL11.glPopMatrix();
    }

    /** @param floor where the posts start: on the ground (0) or on top of the Playmat; the rest keeps its height */
    private static void drawHalf(boolean head, boolean fullItem, int styleIndex, double floor) {
        int s = styleIndex & 3;
        int frame = STYLES[s][0];
        int rail = STYLES[s][1];
        int mattress = STYLES[s][2];
        int blanket = STYLES[s][3];

        RenderUtil.beginColorBoxes();

        // Mattress & base deck: extend flush to +-0.50 on the seam side so both halves join seamlessly
        double matZ0 = (!head || fullItem) ? -0.44 : -0.50;
        double matZ1 = (head || fullItem) ? 0.44 : 0.50;
        RenderUtil.boxRgb(-0.46, 0.22, -0.50, 0.46, 0.30, 0.50, rail);
        RenderUtil.boxRgb(-0.42, 0.30, matZ0, 0.42, 0.44, matZ1, mattress);
        if (!head || fullItem) {
            // Cozy blanket over the foot half (extends flush to seam at +0.50)
            RenderUtil.boxRgb(-0.425, 0.36, -0.43, 0.425, 0.47, fullItem ? 0.12 : 0.50, blanket);
        }
        if (head || fullItem) {
            // Soft, flat pillow at head end (+Z)
            RenderUtil.boxRgb(-0.34, 0.44, 0.12, 0.34, 0.48, 0.40, 0xFFFFFF);
        }

        // Side rails (left -X and right +X) + vertical slats
        for (double sx : new double[] { -0.46, 0.40 }) {
            RenderUtil.boxRgb(sx, 0.86, -0.50, sx + 0.06, 0.94, 0.50, frame);
            RenderUtil.boxRgb(sx, 0.30, -0.50, sx + 0.06, 0.36, 0.50, frame);
            for (double sz = -0.36; sz <= 0.38; sz += 0.24) {
                RenderUtil.boxRgb(sx + 0.01, 0.36, sz - 0.025, sx + 0.05, 0.86, sz + 0.025, rail);
            }
        }

        // Outer end board & tall corner posts (at +Z for head, -Z for foot, or both for item)
        if (head || fullItem) {
            drawEndBoard(0.42, frame, rail, floor);
        }
        if (!head || fullItem) {
            drawEndBoard(-0.50, frame, rail, floor);
        }

        RenderUtil.endColorBoxes();
    }

    private static void drawEndBoard(double z0, int frame, int rail, double floor) {
        double z1 = z0 + 0.08;
        // Two tall corner posts
        RenderUtil.boxRgb(-0.48, floor, z0, -0.38, 1.00, z1, frame);
        RenderUtil.boxRgb(0.38, floor, z0, 0.48, 1.00, z1, frame);
        // Top & bottom rail
        RenderUtil.boxRgb(-0.38, 0.88, z0 + 0.01, 0.38, 0.96, z1 - 0.01, frame);
        RenderUtil.boxRgb(-0.38, 0.24, z0 + 0.01, 0.38, 0.34, z1 - 0.01, frame);
        // Vertical end slats
        for (double sx = -0.24; sx <= 0.25; sx += 0.24) {
            RenderUtil.boxRgb(sx - 0.025, 0.34, z0 + 0.02, sx + 0.025, 0.88, z1 - 0.02, rail);
        }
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
            GL11.glTranslatef(0F, -0.45F, 0F);
            GL11.glScalef(0.95F, 0.95F, 0.95F);
        } else {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
            GL11.glScalef(0.75F, 0.75F, 0.75F);
        }
        drawHalf(true, true, item.getItemDamage(), 0.0D);
        GL11.glPopMatrix();
    }
}
