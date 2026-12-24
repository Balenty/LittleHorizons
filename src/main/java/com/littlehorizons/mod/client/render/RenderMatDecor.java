package com.littlehorizons.mod.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the Playmat or Underpad under decoration and furniture, which have their own tile entity renderers. */
@SideOnly(Side.CLIENT)
public class RenderMatDecor implements ISimpleBlockRenderingHandler {

    /** Thickness of the mat: the decoration stands this much higher. */
    public static double lift(net.minecraft.tileentity.TileEntity te) {
        return te instanceof com.littlehorizons.mod.blocks.TileEntityMatDecor
            && ((com.littlehorizons.mod.blocks.TileEntityMatDecor) te).mat >= 0 ? 0.0625D : 0.0D;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        // All these items have their own item renderer.
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        return drawMat(world, x, y, z, renderer);
    }

    /** Draws the mat under the block at this position, if there is one. */
    static boolean drawMat(IBlockAccess world, int x, int y, int z, RenderBlocks renderer) {
        int mat = MatDecor.matAt(world, x, y, z);
        if (mat < 0) return false;
        boolean pad = mat >= MatDecor.UNDERPAD;
        Block lying = pad ? LHBlocks.UNDERPAD : LHBlocks.PLAYMAT;
        boolean cracks = renderer.hasOverrideBlockTexture(); // block breaking animation
        if (!cracks) renderer.setOverrideBlockTexture(lying.getIcon(1, pad ? mat - MatDecor.UNDERPAD : mat));
        renderer.setRenderBounds(0.0D, 0.0D, 0.0D, 1.0D, 0.0625D, 1.0D);
        boolean drawn = renderer.renderStandardBlock(lying, x, y, z);
        if (!cracks) renderer.clearOverrideBlockTexture();
        return drawn;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return false;
    }

    @Override
    public int getRenderId() {
        return MatDecor.renderId;
    }
}
