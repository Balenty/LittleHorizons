package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared untextured 3D box drawing helper for LittleHorizonsMod's custom nursery TESRs. */
@SideOnly(Side.CLIENT)
public final class RenderUtil {

    private RenderUtil() {}

    public static void beginColorBoxes() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    public static void endColorBoxes() {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    public static void boxRgb(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        box(x0, y0, z0, x1, y1, z1, r, g, b);
    }

    /** Draws one quad (normal x/y/z, then four corners) with the same per-face shading as {@link #box}. */
    public static void quadRgb(double[] q, int rgb) {
        float shade = q[1] > 0 ? 1.0F : q[1] < 0 ? 0.72F : q[2] != 0 ? 0.88F : 0.80F;
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        GL11.glColor4f(r * shade, g * shade, b * shade, 1.0F);
        t.setNormal((float) q[0], (float) q[1], (float) q[2]);
        for (int i = 3; i < 15; i += 3) {
            t.addVertex(q[i], q[i + 1], q[i + 2]);
        }
        t.draw();
    }

    public static void box(double x0, double y0, double z0, double x1, double y1, double z1, float r, float g,
        float b) {
        Tessellator t = Tessellator.instance;
        // Slight per-face shading gives crisp 3D depth even without textures.
        t.startDrawingQuads();
        // Top (+Y)
        GL11.glColor4f(r, g, b, 1.0F);
        t.setNormal(0F, 1F, 0F);
        t.addVertex(x0, y1, z0);
        t.addVertex(x0, y1, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y1, z0);
        t.draw();

        t.startDrawingQuads();
        // Bottom (-Y)
        GL11.glColor4f(r * 0.72F, g * 0.72F, b * 0.72F, 1.0F);
        t.setNormal(0F, -1F, 0F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x1, y0, z0);
        t.addVertex(x1, y0, z1);
        t.addVertex(x0, y0, z1);
        t.draw();

        t.startDrawingQuads();
        // North (-Z) & South (+Z)
        GL11.glColor4f(r * 0.88F, g * 0.88F, b * 0.88F, 1.0F);
        t.setNormal(0F, 0F, -1F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x0, y1, z0);
        t.addVertex(x1, y1, z0);
        t.addVertex(x1, y0, z0);
        t.setNormal(0F, 0F, 1F);
        t.addVertex(x0, y0, z1);
        t.addVertex(x1, y0, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x0, y1, z1);
        t.draw();

        t.startDrawingQuads();
        // West (-X) & East (+X)
        GL11.glColor4f(r * 0.80F, g * 0.80F, b * 0.80F, 1.0F);
        t.setNormal(-1F, 0F, 0F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x0, y0, z1);
        t.addVertex(x0, y1, z1);
        t.addVertex(x0, y1, z0);
        t.setNormal(1F, 0F, 0F);
        t.addVertex(x1, y0, z0);
        t.addVertex(x1, y1, z0);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y0, z1);
        t.draw();
    }
}
