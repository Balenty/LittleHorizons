package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D TESR + item renderer for the 4 Nightlight shapes (Moon, Star, Cloud, Heart). */
@SideOnly(Side.CLIENT)
public class RenderNightlight extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final int[] ON_COLORS = { 0xFFEE77, 0xFFD94A, 0xB8ECFF, 0xFF9EC4 };
    private static final int[] OFF_COLORS = { 0x8F885A, 0x8F7F48, 0x6F8894, 0x8C5E70 };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int meta = te.getBlockMetadata();
        int facing = te instanceof com.littlehorizons.mod.blocks.TileEntityNightlight
            ? (((com.littlehorizons.mod.blocks.TileEntityNightlight) te).facing & 3)
            : 0;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + RenderMatDecor.lift(te), z + 0.5);
        GL11.glRotatef(-90.0F * facing, 0F, 1F, 0F);
        drawLamp(meta & 3, (meta & 4) == 0);
        GL11.glPopMatrix();
    }

    public static void drawLamp(int shape, boolean lit) {
        int s = shape & 3;
        int col = lit ? ON_COLORS[s] : OFF_COLORS[s];
        RenderUtil.beginColorBoxes();
        // Cute pastel base stand
        RenderUtil.boxRgb(-0.18, 0.00, -0.18, 0.18, 0.08, 0.18, 0xF0EDE8);
        RenderUtil.boxRgb(-0.06, 0.08, -0.06, 0.06, 0.14, 0.06, 0xD8D4CE);

        if (lit) GL11.glDisable(GL11.GL_LIGHTING);
        switch (s) {
            case 0: // Crescent Moon
                RenderUtil.boxRgb(-0.14, 0.14, -0.06, 0.08, 0.22, 0.06, col);
                RenderUtil.boxRgb(-0.16, 0.22, -0.06, -0.04, 0.42, 0.06, col);
                RenderUtil.boxRgb(-0.14, 0.42, -0.06, 0.08, 0.50, 0.06, col);
                RenderUtil.boxRgb(0.06, 0.18, -0.05, 0.13, 0.26, 0.05, col);
                RenderUtil.boxRgb(0.06, 0.38, -0.05, 0.13, 0.46, 0.05, col);
                break;
            case 1: // Star
                RenderUtil.boxRgb(-0.10, 0.22, -0.07, 0.10, 0.42, 0.07, col);
                RenderUtil.boxRgb(-0.05, 0.14, -0.06, 0.05, 0.52, 0.06, col);
                RenderUtil.boxRgb(-0.20, 0.27, -0.06, 0.20, 0.37, 0.06, col);
                break;
            case 2: // Cloud
                RenderUtil.boxRgb(-0.22, 0.16, -0.08, 0.22, 0.32, 0.08, col);
                RenderUtil.boxRgb(-0.14, 0.32, -0.075, 0.06, 0.44, 0.075, col);
                RenderUtil.boxRgb(0.04, 0.32, -0.07, 0.16, 0.40, 0.07, col);
                break;
            default: // Heart
                RenderUtil.boxRgb(-0.05, 0.15, -0.06, 0.05, 0.24, 0.06, col);
                RenderUtil.boxRgb(-0.13, 0.24, -0.065, 0.13, 0.36, 0.065, col);
                RenderUtil.boxRgb(-0.18, 0.34, -0.065, -0.02, 0.46, 0.065, col);
                RenderUtil.boxRgb(0.02, 0.34, -0.065, 0.18, 0.46, 0.065, col);
                break;
        }
        if (lit) GL11.glEnable(GL11.GL_LIGHTING);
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
            GL11.glTranslatef(0F, -0.35F, 0F);
            GL11.glScalef(1.35F, 1.35F, 1.35F);
        } else {
            GL11.glTranslatef(0.5F, 0.15F, 0.5F);
        }
        drawLamp(item.getItemDamage(), true);
        GL11.glPopMatrix();
    }
}
