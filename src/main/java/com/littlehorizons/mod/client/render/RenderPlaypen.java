package com.littlehorizons.mod.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import com.littlehorizons.mod.blocks.BlockPlaypenGate;
import com.littlehorizons.mod.blocks.BlockPlaypenRail;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Playpen Rail and Playpen Gate: slatted like the side of the Crib, in the same four styles. */
@SideOnly(Side.CLIENT)
public class RenderPlaypen implements ISimpleBlockRenderingHandler {

    private static final double TOP = 0.9375D;

    /** Colored boxes {x0, y0, z0, x1, y1, z1, 0 = frame or 1 = slat} within the block. */
    private final List<double[]> boxes = new ArrayList<double[]>();

    private void add(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        boxes.add(new double[] { x0, y0, z0, x1, y1, z1, color });
    }

    /** Box of an arm that points to +X, turned to the side: 0 = +X, 1 = -X, 2 = +Z, 3 = -Z. */
    private void addArm(int side, double from, double y0, double to, double y1, double halfWidth, int color) {
        double a = (side & 1) == 0 ? from : 1 - to;
        double b = (side & 1) == 0 ? to : 1 - from;
        if (side < 2) add(a, y0, 0.5 - halfWidth, b, y1, 0.5 + halfWidth, color);
        else add(0.5 - halfWidth, y0, a, 0.5 + halfWidth, y1, b, color);
    }

    private void buildRail(boolean[] sides) {
        boxes.clear();
        add(0.44, 0, 0.44, 0.56, TOP, 0.56, 0);
        for (int side = 0; side < 4; side++) {
            if (!sides[side]) continue;
            addArm(side, 0.55, 0.80, 1, 0.88, 0.03, 0);
            addArm(side, 0.55, 0.10, 1, 0.16, 0.03, 0);
            addArm(side, 0.655, 0.15, 0.705, 0.81, 0.022, 1);
            addArm(side, 0.875, 0.15, 0.925, 0.81, 0.022, 1);
        }
    }

    private void buildGate(boolean alongZ, boolean open) {
        boxes.clear();
        for (int leaf = 0; leaf < 2; leaf++) {
            addGate(leaf, alongZ, false, 0, 0, 0.08, TOP, 0.05, 0);
            addGate(leaf, alongZ, open, 0.08, 0.78, 0.495, 0.86, 0.03, 0);
            addGate(leaf, alongZ, open, 0.08, 0.12, 0.495, 0.18, 0.03, 0);
            addGate(leaf, alongZ, open, 0.45, 0.17, 0.49, 0.79, 0.026, 0);
            addGate(leaf, alongZ, open, 0.15, 0.17, 0.20, 0.79, 0.022, 1);
            addGate(leaf, alongZ, open, 0.29, 0.17, 0.34, 0.79, 0.022, 1);
        }
    }

    /** Part of one gate leaf, measured from its hinge; an open leaf is swung by 90 degrees around the post. */
    private void addGate(int leaf, boolean alongZ, boolean open, double from, double y0, double to, double y1,
        double halfWidth, int color) {
        double a0 = open ? 0.04 - halfWidth : from;
        double a1 = open ? 0.04 + halfWidth : to;
        double c0 = open ? 0.46 + from : 0.5 - halfWidth;
        double c1 = open ? 0.46 + to : 0.5 + halfWidth;
        double b0 = leaf == 0 ? a0 : 1 - a1;
        double b1 = leaf == 0 ? a1 : 1 - a0;
        if (alongZ) add(c0, y0, b0, c1, y1, b1, color);
        else add(b0, y0, c0, b1, y1, c1, color);
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (block == LHBlocks.PLAYPEN_GATE) buildGate(false, false);
        else buildRail(new boolean[] { true, true, false, false });
        int[] colors = BlockPlaypenRail.COLORS[metadata & 3];
        RenderUtil.beginColorBoxes();
        for (double[] b : boxes) {
            RenderUtil
                .boxRgb(b[0] - 0.5, b[1] - 0.5, b[2] - 0.5, b[3] - 0.5, b[4] - 0.5, b[5] - 0.5, colors[(int) b[6]]);
        }
        RenderUtil.endColorBoxes();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int meta = world.getBlockMetadata(x, y, z);
        if (block == LHBlocks.PLAYPEN_GATE) {
            buildGate(BlockPlaypenGate.isAlongZ(meta), BlockPlaypenGate.isOpen(meta));
        } else {
            buildRail(BlockPlaypenRail.connections(world, x, y, z));
        }
        // The posts start on the mat, otherwise both would share a surface at the edge of the block.
        double floor = RenderMatDecor.drawMat(world, x, y, z, renderer) || MatDecor.matAt(world, x, y, z) >= 0 ? 0.0625D
            : 0.0D;
        int[] colors = BlockPlaypenRail.COLORS[meta & 3];
        boolean allFaces = renderer.renderAllFaces;
        renderer.renderAllFaces = true;
        for (double[] b : boxes) {
            int rgb = colors[(int) b[6]];
            renderer.setRenderBounds(b[0], Math.max(b[1], floor), b[2], b[3], b[4], b[5]);
            renderer.renderStandardBlockWithColorMultiplier(
                block,
                x,
                y,
                z,
                (rgb >> 16 & 255) / 255.0F,
                (rgb >> 8 & 255) / 255.0F,
                (rgb & 255) / 255.0F);
        }
        renderer.renderAllFaces = allFaces;
        renderer.setRenderBoundsFromBlock(block);
        return true;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return BlockPlaypenRail.renderId;
    }
}
