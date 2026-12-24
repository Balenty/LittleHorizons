package com.littlehorizons.mod.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.littlehorizons.mod.blocks.BlockUrinePuddle;
import com.littlehorizons.mod.blocks.LHBlocks;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Connected block renderer for {@link BlockUrinePuddle}. An isolated puddle renders the single 16x16 puddle texture;
 * adjacent puddles render seamlessly merged using four 8x8 quadrant tiles (outer corner, edge, inner corner, full).
 */
@SideOnly(Side.CLIENT)
public class RenderUrinePuddle implements ISimpleBlockRenderingHandler {

    private static final double SURFACE_Y = 0.03125D;

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        // Not shown in inventory / creative tab.
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        if (!(block instanceof BlockUrinePuddle)) return false;
        BlockUrinePuddle puddle = (BlockUrinePuddle) block;

        Tessellator t = Tessellator.instance;
        t.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F);

        boolean n = isPuddle(world, x, y, z - 1);
        boolean s = isPuddle(world, x, y, z + 1);
        boolean w = isPuddle(world, x - 1, y, z);
        boolean e = isPuddle(world, x + 1, y, z);

        double py = y + SURFACE_Y;
        if (!n && !s && !w && !e) {
            IIcon icon = puddle.getIcon(1, 0);
            if (icon == null) return false;
            double u0 = icon.getMinU();
            double u1 = icon.getMaxU();
            double v0 = icon.getMinV();
            double v1 = icon.getMaxV();
            t.addVertexWithUV(x + 1.0D, py, z + 1.0D, u1, v1);
            t.addVertexWithUV(x + 1.0D, py, z, u1, v0);
            t.addVertexWithUV(x, py, z, u0, v0);
            t.addVertexWithUV(x, py, z + 1.0D, u0, v1);
            return true;
        }

        IIcon connected = puddle.connectedIcon();
        if (connected == null) return false;

        for (int qz = 0; qz < 2; qz++) {
            for (int qx = 0; qx < 2; qx++) {
                int sx = qx == 0 ? -1 : 1;
                int sz = qz == 0 ? -1 : 1;
                boolean hx = qx == 0 ? w : e;
                boolean hz = qz == 0 ? n : s;
                boolean hd = hx && hz && isPuddle(world, x + sx, y, z + sz);

                double x0 = x + qx * 0.5D;
                double x1 = x0 + 0.5D;
                double z0 = z + qz * 0.5D;
                double z1 = z0 + 0.5D;

                // Local coordinates in [0..8]: 0 = outer block edge, 8 = block center.
                double uAtX0 = qx == 0 ? 0.0D : 8.0D;
                double uAtX1 = qx == 0 ? 8.0D : 0.0D;
                double vAtZ0 = qz == 0 ? 0.0D : 8.0D;
                double vAtZ1 = qz == 0 ? 8.0D : 0.0D;

                addCorner(t, connected, x1, py, z1, uAtX1, vAtZ1, hx, hz, hd);
                addCorner(t, connected, x1, py, z0, uAtX1, vAtZ0, hx, hz, hd);
                addCorner(t, connected, x0, py, z0, uAtX0, vAtZ0, hx, hz, hd);
                addCorner(t, connected, x0, py, z1, uAtX0, vAtZ1, hx, hz, hd);
            }
        }
        return true;
    }

    private static void addCorner(Tessellator t, IIcon icon, double wx, double wy, double wz, double uLoc, double vLoc,
        boolean hx, boolean hz, boolean hd) {
        double tu;
        double tv;
        if (!hx && !hz) {
            tu = uLoc;
            tv = vLoc;
        } else if (hx && !hz) {
            tu = 8.0D + uLoc;
            tv = vLoc;
        } else if (!hx && hz) {
            tu = 8.0D + vLoc;
            tv = uLoc;
        } else if (!hd) {
            tu = uLoc;
            tv = 8.0D + vLoc;
        } else {
            tu = 8.0D + uLoc;
            tv = 8.0D + vLoc;
        }
        t.addVertexWithUV(wx, wy, wz, icon.getInterpolatedU(tu), icon.getInterpolatedV(tv));
    }

    private static boolean isPuddle(IBlockAccess world, int x, int y, int z) {
        return world.getBlock(x, y, z) == LHBlocks.URINE_PUDDLE;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return false;
    }

    @Override
    public int getRenderId() {
        return BlockUrinePuddle.renderId;
    }
}
