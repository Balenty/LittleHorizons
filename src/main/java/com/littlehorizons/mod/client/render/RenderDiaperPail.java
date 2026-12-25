package com.littlehorizons.mod.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.BlockDiaperPail;
import com.littlehorizons.mod.blocks.MatDecor;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Diaper Pail: a plain box, standing on top of the Playmat or Underpad if there is one. */
@SideOnly(Side.CLIENT)
public class RenderDiaperPail implements ISimpleBlockRenderingHandler {

    private static final float MAT = 0.0625F;

    private static void setBounds(RenderBlocks renderer) {
        double a = BlockDiaperPail.EDGE;
        renderer.setRenderBounds(a, 0.0D, a, 1.0D - a, BlockDiaperPail.HEIGHT, 1.0D - a);
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        Tessellator t = Tessellator.instance;
        setBounds(renderer);
        GL11.glPushMatrix();
        GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        for (int side = 0; side < 6; side++) {
            t.startDrawingQuads();
            switch (side) {
                case 0:
                    t.setNormal(0.0F, -1.0F, 0.0F);
                    renderer.renderFaceYNeg(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
                case 1:
                    t.setNormal(0.0F, 1.0F, 0.0F);
                    renderer.renderFaceYPos(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
                case 2:
                    t.setNormal(0.0F, 0.0F, -1.0F);
                    renderer.renderFaceZNeg(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
                case 3:
                    t.setNormal(0.0F, 0.0F, 1.0F);
                    renderer.renderFaceZPos(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
                case 4:
                    t.setNormal(-1.0F, 0.0F, 0.0F);
                    renderer.renderFaceXNeg(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
                default:
                    t.setNormal(1.0F, 0.0F, 0.0F);
                    renderer.renderFaceXPos(block, 0, 0, 0, block.getIcon(side, metadata));
                    break;
            }
            t.draw();
        }
        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        float lift = MatDecor.matAt(world, x, y, z) >= 0 ? MAT : 0.0F;
        RenderMatDecor.drawMat(world, x, y, z, renderer);
        setBounds(renderer);
        // Moved as a whole, so that the picture on the sides stays the same.
        Tessellator.instance.addTranslation(0.0F, lift, 0.0F);
        renderer.renderStandardBlock(block, x, y, z);
        Tessellator.instance.addTranslation(0.0F, -lift, 0.0F);
        return true;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return BlockDiaperPail.renderId;
    }
}
