package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.TileEntityPotty;
import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D block and item renderer for the Potty. The front points to +Z, the fill level is visible in the bowl. */
@SideOnly(Side.CLIENT)
public class RenderPotty extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final int INSIDE = 0xF7F4EE;
    private static final int CONTENTS = 0xE6CC5A;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        if (!(te instanceof TileEntityPotty)) return;
        TileEntityPotty potty = (TileEntityPotty) te;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + RenderMatDecor.lift(te), z + 0.5);
        GL11.glRotatef(-90.0F * potty.facing, 0F, 1F, 0F);
        draw(potty.color, potty.uses);
        GL11.glPopMatrix();
    }

    private static void draw(int color, int uses) {
        int main = ItemPacifier.COLOR_RGB[color & 15];
        int light = blend(main, 0xFFFFFF, 0.35F);
        int dark = blend(main, 0x000000, 0.18F);
        RenderUtil.beginColorBoxes();
        // Foot and bowl
        RenderUtil.boxRgb(-0.23, 0.00, -0.23, 0.23, 0.05, 0.23, dark);
        RenderUtil.boxRgb(-0.20, 0.05, -0.20, 0.20, 0.09, 0.20, INSIDE);
        RenderUtil.boxRgb(-0.20, 0.09, -0.20, -0.15, 0.26, 0.20, main);
        RenderUtil.boxRgb(0.15, 0.09, -0.20, 0.20, 0.26, 0.20, main);
        RenderUtil.boxRgb(-0.15, 0.09, -0.20, 0.15, 0.26, -0.15, main);
        RenderUtil.boxRgb(-0.15, 0.09, 0.15, 0.15, 0.26, 0.20, main);
        if (uses > 0) {
            double level = 0.09 + 0.14 * Math.min(uses, TileEntityPotty.CAPACITY) / TileEntityPotty.CAPACITY;
            RenderUtil.boxRgb(-0.15, 0.09, -0.15, 0.15, level, 0.15, CONTENTS);
        }
        // Seat ring
        RenderUtil.boxRgb(-0.24, 0.26, -0.24, -0.12, 0.31, 0.24, light);
        RenderUtil.boxRgb(0.12, 0.26, -0.24, 0.24, 0.31, 0.24, light);
        RenderUtil.boxRgb(-0.12, 0.26, -0.24, 0.12, 0.31, -0.13, light);
        RenderUtil.boxRgb(-0.12, 0.26, 0.13, 0.12, 0.31, 0.24, light);
        // Splash guard and backrest
        RenderUtil.boxRgb(-0.06, 0.31, 0.17, 0.06, 0.37, 0.23, main);
        RenderUtil.boxRgb(-0.20, 0.31, -0.24, 0.20, 0.52, -0.18, main);
        RenderUtil.boxRgb(-0.14, 0.52, -0.24, 0.14, 0.58, -0.18, main);
        RenderUtil.boxRgb(-0.07, 0.40, -0.18, 0.07, 0.48, -0.17, light);
        RenderUtil.endColorBoxes();
    }

    private static int blend(int rgb, int with, float amount) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = rgb >> shift & 255;
            int b = with >> shift & 255;
            result |= Math.round(a + (b - a) * amount) << shift;
        }
        return result;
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
            GL11.glTranslatef(0F, -0.42F, 0F);
            GL11.glRotatef(180F, 0F, 1F, 0F);
            GL11.glScalef(1.5F, 1.5F, 1.5F);
        } else if (type == ItemRenderType.ENTITY) {
            GL11.glTranslatef(0F, 0.05F, 0F);
        } else {
            GL11.glTranslatef(0.5F, 0.15F, 0.5F);
        }
        draw(item.getItemDamage(), TileEntityPotty.usesOf(item));
        GL11.glPopMatrix();
    }
}
