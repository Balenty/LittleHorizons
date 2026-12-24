package com.littlehorizons.mod.client.model;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Draws the boxes of a converted Bedrock/GeckoLib model (see {@link CubeDef}). Shared by the worn diaper and the
 * dunny block.
 *
 * Vanilla 1.7.10 boxes only take integer sizes, but the original models have fractional ones (e.g. depth 2.5),
 * so the boxes are drawn directly with the Tessellator. Box-UV layout uses floor(size), like Blockbench.
 * Coordinates are converted from Bedrock (y up) to 1.7.10 model space (y down): y_model = 24 - y.
 */
@SideOnly(Side.CLIENT)
public final class BoxDrawer {

    // Bedrock rotates by standard right-handed angles in a y-up frame. The model space here is y-down, which flips the
    // sense of rotations about X and Z but not about Y: X -1, Y +1, Z -1. (Derived and checked on the dunny, whose
    // three rotated rim pieces must close the ring around the bowl; they did not with the earlier guess -1/-1/+1.)
    private static final float ROT_SIGN_X = -1F;
    private static final float ROT_SIGN_Y = 1F;
    private static final float ROT_SIGN_Z = -1F;

    private BoxDrawer() {}

    /** Draws one cube including its own pivot rotation. {@code s} is the scale (1/16 for pixel units). */
    public static void drawCube(CubeDef c, float s, float tw, float th) {
        GL11.glPushMatrix();
        applyRotation(c, s);
        drawBox(c, s, tw, th);
        GL11.glPopMatrix();
    }

    /** Turns the current matrix by the cube's own rotation around its pivot. */
    static void applyRotation(CubeDef c, float s) {
        if (!c.rotated) return;
        float pyMc = 24F - c.py;
        GL11.glTranslatef(c.px * s, pyMc * s, c.pz * s);
        GL11.glRotatef(ROT_SIGN_Z * c.rz, 0F, 0F, 1F);
        GL11.glRotatef(ROT_SIGN_Y * c.ry, 0F, 1F, 0F);
        GL11.glRotatef(ROT_SIGN_X * c.rx, 1F, 0F, 0F);
        GL11.glTranslatef(-c.px * s, -pyMc * s, -c.pz * s);
    }

    /** Does the same as {@link #applyRotation} to a point {x, y, z} in model pixels. */
    static void rotate(CubeDef c, float[] p) {
        if (!c.rotated) return;
        double x = p[0] - c.px;
        double y = p[1] - (24F - c.py);
        double z = p[2] - c.pz;
        double a = Math.toRadians(ROT_SIGN_X * c.rx);
        double t = y * Math.cos(a) - z * Math.sin(a);
        z = y * Math.sin(a) + z * Math.cos(a);
        y = t;
        a = Math.toRadians(ROT_SIGN_Y * c.ry);
        t = x * Math.cos(a) + z * Math.sin(a);
        z = -x * Math.sin(a) + z * Math.cos(a);
        x = t;
        a = Math.toRadians(ROT_SIGN_Z * c.rz);
        t = x * Math.cos(a) - y * Math.sin(a);
        y = x * Math.sin(a) + y * Math.cos(a);
        p[0] = (float) t + c.px;
        p[1] = (float) y + 24F - c.py;
        p[2] = (float) z + c.pz;
    }

    private static void drawBox(CubeDef c, float s, float tw, float th) {
        float x0 = c.x - c.inflate;
        float x1 = c.x + c.w + c.inflate;
        float yTop = 24F - (c.y + c.h) - c.inflate; // model space is y-down
        float yBot = 24F - c.y + c.inflate;
        float z0 = c.z - c.inflate; // front (-z)
        float z1 = c.z + c.d + c.inflate; // back (+z)

        // Box UV layout uses floored sizes.
        int W = (int) Math.floor(c.w);
        int H = (int) Math.floor(c.h);
        int D = (int) Math.floor(c.d);
        int u = c.u;
        int v = c.v;
        boolean m = c.mirror;

        Tessellator t = Tessellator.instance;
        // west (-x) and east (+x); swapped when mirrored
        face(
            t,
            s,
            m ? u + D + W : u,
            v + D,
            D,
            H,
            tw,
            th,
            m,
            x0,
            yTop,
            z1,
            x0,
            yTop,
            z0,
            x0,
            yBot,
            z0,
            x0,
            yBot,
            z1,
            -1,
            0,
            0);
        face(
            t,
            s,
            m ? u : u + D + W,
            v + D,
            D,
            H,
            tw,
            th,
            m,
            x1,
            yTop,
            z0,
            x1,
            yTop,
            z1,
            x1,
            yBot,
            z1,
            x1,
            yBot,
            z0,
            1,
            0,
            0);
        // front (-z): u grows with x
        face(t, s, u + D, v + D, W, H, tw, th, m, x0, yTop, z0, x1, yTop, z0, x1, yBot, z0, x0, yBot, z0, 0, 0, -1);
        // back (+z): u grows against x
        face(
            t,
            s,
            u + D + D + W,
            v + D,
            W,
            H,
            tw,
            th,
            m,
            x1,
            yTop,
            z1,
            x0,
            yTop,
            z1,
            x0,
            yBot,
            z1,
            x1,
            yBot,
            z1,
            0,
            0,
            1);
        // top: v grows toward the front
        face(t, s, u + D, v, W, D, tw, th, m, x0, yTop, z1, x1, yTop, z1, x1, yTop, z0, x0, yTop, z0, 0, -1, 0);
        // bottom: v grows toward the back
        face(t, s, u + D + W, v, W, D, tw, th, m, x0, yBot, z0, x1, yBot, z0, x1, yBot, z1, x0, yBot, z1, 0, 1, 0);
    }

    /**
     * Draws one quad. Vertices are given as (top-left, top-right, bottom-right, bottom-left) of the texture
     * rectangle [u, u+w] x [v, v+h].
     */
    private static void face(Tessellator t, float s, int u, int v, int w, int h, float tw, float th, boolean mirror,
        float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy,
        float dz, float nx, float ny, float nz) {
        float uL = u / tw;
        float uR = (u + w) / tw;
        float vT = v / th;
        float vB = (v + h) / th;
        if (mirror) {
            float tmp = uL;
            uL = uR;
            uR = tmp;
        }
        t.startDrawingQuads();
        t.setNormal(nx, ny, nz);
        t.addVertexWithUV(ax * s, ay * s, az * s, uL, vT);
        t.addVertexWithUV(bx * s, by * s, bz * s, uR, vT);
        t.addVertexWithUV(cx * s, cy * s, cz * s, uR, vB);
        t.addVertexWithUV(dx * s, dy * s, dz * s, uL, vB);
        t.draw();
    }
}
