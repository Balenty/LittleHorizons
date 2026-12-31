package com.littlehorizons.mod.client.render;

import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.network.LeashClient;
import com.littlehorizons.mod.network.SizeClient;
import com.littlehorizons.mod.undergarment.ToddlerLeash;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the Toddler Leash between two players: two crossed ribbons like the vanilla lead, but pink and white. */
@SideOnly(Side.CLIENT)
public final class LeashRenderer {

    private static final int SEGMENTS = 24;
    private static final double HALF_WIDTH = 0.02D;
    private static final double MAX_SAG = 0.7D;

    private LeashRenderer() {}

    public static void renderAll(float pt) {
        if (LeashClient.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        for (Map.Entry<Integer, Integer> pair : LeashClient.pairs()
            .entrySet()) {
            Entity leashed = mc.theWorld.getEntityByID(pair.getKey());
            Entity holder = mc.theWorld.getEntityByID(pair.getValue());
            if (leashed instanceof EntityPlayer && holder instanceof EntityPlayer) {
                render((EntityPlayer) leashed, (EntityPlayer) holder, pt);
            }
        }
    }

    private static double lerp(double from, double to, float pt) {
        return from + (to - from) * pt;
    }

    /** Feet height; the own player's posY is at eye level (yOffset). */
    private static double feetY(EntityPlayer p, float pt) {
        return lerp(p.lastTickPosY, p.posY, pt) - p.yOffset;
    }

    private static void render(EntityPlayer leashed, EntityPlayer holder, float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        // Tummy of the leashed player.
        double x0 = lerp(leashed.lastTickPosX, leashed.posX, pt);
        double y0 = feetY(leashed, pt) + SizeClient.scaleOf(leashed.getEntityId());
        double z0 = lerp(leashed.lastTickPosZ, leashed.posZ, pt);

        // Right hand of the caretaker; in first person a point at the lower right of the view.
        boolean firstPerson = holder == mc.renderViewEntity && mc.gameSettings.thirdPersonView == 0;
        double yaw = Math.toRadians(
            firstPerson ? lerp(holder.prevRotationYaw, holder.rotationYaw, pt)
                : lerp(holder.prevRenderYawOffset, holder.renderYawOffset, pt));
        double pitch = firstPerson ? Math.toRadians(lerp(holder.prevRotationPitch, holder.rotationPitch, pt)) : 0.0D;
        double forward = firstPerson ? 0.5D * Math.cos(pitch) : 0.25D;
        double right = firstPerson ? 0.45D : 0.38D;
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double x1 = lerp(holder.lastTickPosX, holder.posX, pt) - sin * forward - cos * right;
        double y1 = feetY(holder, pt)
            + (firstPerson ? 1.3D - 0.5D * Math.sin(pitch) : 0.8D * SizeClient.scaleOf(holder.getEntityId()));
        double z1 = lerp(holder.lastTickPosZ, holder.posZ, pt) + cos * forward - sin * right;

        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double sag = MAX_SAG * Math.max(0.0D, 1.0D - length / ToddlerLeash.LENGTH);
        float light = Math.max(0.25F, leashed.getBrightness(pt));

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x0 - RenderManager.renderPosX, y0 - RenderManager.renderPosY, z0 - RenderManager.renderPosZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        ribbon(dx, dy, dz, sag, light, 0.0D, HALF_WIDTH, 0.0D);
        ribbon(dx, dy, dz, sag, light, HALF_WIDTH, 0.0D, HALF_WIDTH);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void ribbon(double dx, double dy, double dz, double sag, float light, double wx, double wy,
        double wz) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= SEGMENTS; i++) {
            double f = (double) i / SEGMENTS;
            double y = dy * f - sag * 4.0D * f * (1.0D - f);
            if (i % 2 == 0) {
                t.setColorOpaque_F(0.98F * light, 0.62F * light, 0.76F * light);
            } else {
                t.setColorOpaque_F(1.0F * light, 0.93F * light, 0.96F * light);
            }
            t.addVertex(dx * f - wx, y - wy, dz * f - wz);
            t.addVertex(dx * f + wx, y + wy, dz * f + wz);
        }
        t.draw();
    }
}
