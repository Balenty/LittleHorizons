package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.entity.EntityRideOnCar;
import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Colored-box model of the Ride-On Car (front = +Z, floor = y 0) for the entity and the item. */
@SideOnly(Side.CLIENT)
public class RenderRideOnCar extends Render implements IItemRenderer {

    private static final int TIRE = 0x2B2D33;
    private static final int HUB = 0xF5DF4D;
    private static final int TRIM = 0xF2F2F0;
    private static final int DARK = 0x3A3D45;

    public RenderRideOnCar() {
        shadowSize = 0.45F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityRideOnCar car = (EntityRideOnCar) entity;
        float turn = car.prevCarYaw + MathHelper.wrapAngleTo180_float(car.rotationYaw - car.prevCarYaw) * partial;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-turn, 0F, 1F, 0F);
        drawCar(
            car.getColor(),
            car.prevWheelAngle + (car.wheelAngle - car.prevWheelAngle) * partial,
            car.prevSteer + (car.steer - car.prevSteer) * partial);
        GL11.glPopMatrix();
    }

    /** @param roll wheel rotation in degrees, @param steer steering angle in degrees (positive = right) */
    public static void drawCar(int color, float roll, float steer) {
        int body = ItemPacifier.colorOf(color);
        int shade = scale(body, 0.78F);
        RenderUtil.beginColorBoxes();

        // Floor pan, narrow waist for the legs, rear with backrest
        RenderUtil.boxRgb(-0.20, 0.11, -0.44, 0.20, 0.20, 0.46, shade);
        RenderUtil.boxRgb(-0.26, 0.17, -0.48, 0.26, 0.33, -0.16, body);
        RenderUtil.boxRgb(-0.17, 0.19, -0.18, 0.17, 0.33, 0.16, body);
        RenderUtil.boxRgb(-0.22, 0.32, -0.49, 0.22, 0.52, -0.41, body);
        RenderUtil.boxRgb(-0.16, 0.36, -0.498, 0.16, 0.47, -0.488, TRIM);
        // Seat
        RenderUtil.boxRgb(-0.15, 0.33, -0.40, 0.15, 0.38, 0.06, DARK);
        // Hood with a rounded nose and a white stripe
        RenderUtil.boxRgb(-0.26, 0.17, 0.12, 0.26, 0.36, 0.46, body);
        RenderUtil.boxRgb(-0.21, 0.19, 0.45, 0.21, 0.32, 0.52, body);
        RenderUtil.boxRgb(-0.05, 0.355, 0.30, 0.05, 0.366, 0.462, TRIM);
        // Bumpers, headlights, smile, tail lights
        RenderUtil.boxRgb(-0.23, 0.12, 0.44, 0.23, 0.185, 0.55, TRIM);
        RenderUtil.boxRgb(-0.23, 0.12, -0.53, 0.23, 0.185, -0.46, TRIM);
        for (int s = -1; s <= 1; s += 2) {
            lamp(s * 0.14, 0.27, 0.515, 0.535, 0.045, 0xFFF4B0);
            lamp(s * 0.14, 0.27, 0.53, 0.542, 0.02, 0x22242A);
            lamp(s * 0.20, 0.27, -0.492, -0.478, 0.035, 0xD93A3A);
        }
        RenderUtil.boxRgb(-0.07, 0.205, 0.515, 0.07, 0.225, 0.528, DARK);

        // Wheels: rear fixed, front turned by the steering
        for (int s = -1; s <= 1; s += 2) {
            wheel(s * 0.29, -0.31, roll, 0F);
            wheel(s * 0.29, 0.29, roll, steer * 0.7F);
        }

        // Steering column and wheel, tilted towards the driver
        GL11.glPushMatrix();
        GL11.glTranslatef(0F, 0.34F, 0.24F);
        GL11.glRotatef(-28F, 1F, 0F, 0F);
        RenderUtil.boxRgb(-0.03, 0.0, -0.03, 0.03, 0.24, 0.03, DARK);
        GL11.glTranslatef(0F, 0.24F, 0F);
        GL11.glRotatef(-steer * 1.6F, 0F, 1F, 0F);
        RenderUtil.boxRgb(-0.12, 0.0, -0.145, 0.12, 0.04, -0.105, TRIM);
        RenderUtil.boxRgb(-0.12, 0.0, 0.105, 0.12, 0.04, 0.145, TRIM);
        RenderUtil.boxRgb(-0.155, 0.0, -0.115, -0.115, 0.04, 0.115, TRIM);
        RenderUtil.boxRgb(0.115, 0.0, -0.115, 0.155, 0.04, 0.115, TRIM);
        RenderUtil.boxRgb(-0.12, 0.005, -0.02, 0.12, 0.033, 0.02, TRIM);
        RenderUtil.boxRgb(-0.04, 0.0, -0.04, 0.04, 0.052, 0.04, HUB); // horn button
        GL11.glPopMatrix();

        RenderUtil.endColorBoxes();
    }

    private static void lamp(double x, double y, double z0, double z1, double r, int rgb) {
        RenderUtil.boxRgb(x - r, y - r, z0, x + r, y + r, z1, rgb);
    }

    private static void wheel(double x, double z, float roll, float steer) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, 0.13, z);
        GL11.glRotatef(-steer, 0F, 1F, 0F);
        GL11.glRotatef(roll, 1F, 0F, 0F);
        // Two crossed squares look like a round wheel.
        double w = 0.055;
        double r = 0.10;
        for (int i = 0; i < 2; i++) {
            RenderUtil.boxRgb(-w, -r, -r, w, r, r, TIRE);
            GL11.glRotatef(45F, 1F, 0F, 0F);
            w -= 0.002;
        }
        RenderUtil.boxRgb(-0.062, -0.05, -0.05, 0.062, 0.05, 0.05, HUB);
        RenderUtil.boxRgb(-0.066, -0.018, -0.045, 0.066, 0.018, 0.045, TRIM);
        GL11.glPopMatrix();
    }

    private static int scale(int rgb, float f) {
        return ((int) ((rgb >> 16 & 255) * f) << 16) | ((int) ((rgb >> 8 & 255) * f) << 8) | (int) ((rgb & 255) * f);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null; // untextured
    }

    // ---- item --------------------------------------------------------------------------------------------------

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
            GL11.glTranslatef(0F, -0.38F, 0F);
            GL11.glScalef(1.15F, 1.15F, 1.15F);
            GL11.glRotatef(180F, 0F, 1F, 0F); // same facing as the other nursery items
        } else if (type == ItemRenderType.ENTITY) {
            GL11.glTranslatef(0F, -0.2F, 0F);
            GL11.glScalef(0.7F, 0.7F, 0.7F);
        } else {
            GL11.glTranslatef(0.5F, 0.2F, 0.5F);
            GL11.glScalef(0.8F, 0.8F, 0.8F);
        }
        drawCar(item.getItemDamage() & 15, 0F, 0F);
        GL11.glPopMatrix();
    }
}
