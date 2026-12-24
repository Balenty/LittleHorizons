package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D TESR + item renderer for a cute stack of 3 wooden alphabet-style Toy Blocks in 4 palettes. */
@SideOnly(Side.CLIENT)
public class RenderToyBlocks extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final int[][] PALETTES = { { 0xE65252, 0x4E9CE6, 0xF5D94E }, // primary
        { 0xF7A8C4, 0x99D8F7, 0xB8F0A8 }, // pastel
        { 0xFF8C66, 0xB58CFF, 0x5CE1E6 }, // rainbow
        { 0xD9B382, 0xB88958, 0xEAD4B2 } // natural wood
    };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int v = te.getBlockMetadata() % PALETTES.length;
        int facing = te instanceof com.littlehorizons.mod.blocks.TileEntityToyBlocks
            ? (((com.littlehorizons.mod.blocks.TileEntityToyBlocks) te).facing & 3)
            : 0;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + RenderMatDecor.lift(te), z + 0.5);
        GL11.glRotatef(-90.0F * facing, 0F, 1F, 0F);
        drawBlocks(v);
        GL11.glPopMatrix();
    }

    public static void drawBlocks(int variant) {
        int v = Math.max(0, Math.min(PALETTES.length - 1, variant));
        RenderUtil.beginColorBoxes();
        // Bottom-left block
        drawCubeWithFace(-0.34, 0.00, -0.18, 0.30, PALETTES[v][0]);
        // Bottom-right block (slightly rotated look via offset)
        drawCubeWithFace(0.02, 0.00, -0.10, 0.30, PALETTES[v][1]);
        // Top centered block
        GL11.glPushMatrix();
        GL11.glRotatef(14.0F, 0F, 1F, 0F);
        drawCubeWithFace(-0.15, 0.30, -0.15, 0.30, PALETTES[v][2]);
        GL11.glPopMatrix();
        RenderUtil.endColorBoxes();
    }

    private static void drawCubeWithFace(double x, double y, double z, double s, int col) {
        RenderUtil.boxRgb(x, y, z, x + s, y + s, z + s, col);
        // Lighter inset face panel on front/back/sides like classic wooden ABC blocks
        double m = 0.05;
        RenderUtil.boxRgb(x + m, y + m, z - 0.005, x + s - m, y + s - m, z + s + 0.005, 0xFFF9EE);
        RenderUtil.boxRgb(x - 0.005, y + m, z + m, x + s + 0.005, y + s - m, z + s - m, 0xFFF9EE);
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
            GL11.glScalef(1.15F, 1.15F, 1.15F);
        } else {
            GL11.glTranslatef(0.5F, 0.1F, 0.5F);
            GL11.glScalef(0.9F, 0.9F, 0.9F);
        }
        drawBlocks(item.getItemDamage());
        GL11.glPopMatrix();
    }
}
