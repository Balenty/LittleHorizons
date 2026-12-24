package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Animated 3D TESR + item renderer for the 4-theme rotating Baby Mobile. */
@SideOnly(Side.CLIENT)
public class RenderBabyMobile extends TileEntitySpecialRenderer implements IItemRenderer {

    /** 4 charm colors per variant: stars, clouds, hearts, forest. */
    private static final int[][] CHARM_COLORS = { { 0xFFE55C, 0x73B9FF, 0xFFF3A1, 0xA685FF }, // stars & moon
        { 0xFFFFFF, 0xFF9EB5, 0x8CE3FF, 0xFFE680 }, // clouds & rainbow
        { 0xFF6B9D, 0xFFC2D6, 0xFF477E, 0xFFF0F5 }, // hearts
        { 0x62B85A, 0xE68A3E, 0x8F5E38, 0xD9C85B } // forest
    };

    private static final int[] CENTER_COLORS = { 0xFFD84D, 0x99E6FF, 0xFF85B3, 0x78C864 };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int meta = te.getBlockMetadata();
        int variant = meta & 3;
        float time = 0.0F;
        if (te instanceof com.littlehorizons.mod.blocks.TileEntityBabyMobile) {
            com.littlehorizons.mod.blocks.TileEntityBabyMobile mob = (com.littlehorizons.mod.blocks.TileEntityBabyMobile) te;
            time = mob.prevAnimTicks + (mob.animTicks - mob.prevAnimTicks) * partialTicks;
        }
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        drawMobile(variant, time);
        GL11.glPopMatrix();
    }

    public static void drawMobile(int variant, float time) {
        int v = Math.max(0, Math.min(CHARM_COLORS.length - 1, variant));
        RenderUtil.beginColorBoxes();

        // Top ceiling mount & center string
        RenderUtil.boxRgb(-0.06, 0.94, -0.06, 0.06, 1.00, 0.06, 0xB88958);
        RenderUtil.boxRgb(-0.012, 0.72, -0.012, 0.012, 0.95, 0.012, 0xEFEFEF);

        // Rotating crossbars + hanging charms
        GL11.glPushMatrix();
        GL11.glRotatef((time * 1.4F) % 360.0F, 0F, 1F, 0F);

        // Wooden crossbars
        RenderUtil.boxRgb(-0.34, 0.70, -0.025, 0.34, 0.74, 0.025, 0xC89B6E);
        RenderUtil.boxRgb(-0.025, 0.70, -0.34, 0.025, 0.74, 0.34, 0xC89B6E);

        // Center hanging charm
        double cbob = Math.sin(time * 0.08) * 0.02;
        RenderUtil.boxRgb(-0.01, 0.44 + cbob, -0.01, 0.01, 0.70, 0.01, 0xF5F5F5);
        RenderUtil.boxRgb(-0.065, 0.33 + cbob, -0.065, 0.065, 0.46 + cbob, 0.065, CENTER_COLORS[v]);

        // 4 outer charms
        double[][] ends = { { 0.30, 0 }, { -0.30, 0 }, { 0, 0.30 }, { 0, -0.30 } };
        for (int i = 0; i < 4; i++) {
            double ex = ends[i][0];
            double ez = ends[i][1];
            double bob = Math.sin(time * 0.07 + i * 1.57) * 0.025;
            double cy = 0.24 + (i % 2) * 0.08 + bob;
            RenderUtil.boxRgb(ex - 0.01, cy + 0.08, ez - 0.01, ex + 0.01, 0.70, ez + 0.01, 0xF5F5F5);
            RenderUtil.boxRgb(ex - 0.065, cy - 0.05, ez - 0.065, ex + 0.065, cy + 0.08, ez + 0.065, CHARM_COLORS[v][i]);
            // Cute smaller accent cube underneath
            RenderUtil.boxRgb(ex - 0.035, cy - 0.10, ez - 0.035, ex + 0.035, cy - 0.05, ez + 0.035, 0xFFFFFF);
        }

        GL11.glPopMatrix();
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
            GL11.glScalef(1.05F, 1.05F, 1.05F);
        } else {
            GL11.glTranslatef(0.5F, -0.1F, 0.5F);
            GL11.glScalef(0.85F, 0.85F, 0.85F);
        }
        drawMobile(item.getItemDamage(), 25.0F);
        GL11.glPopMatrix();
    }
}
