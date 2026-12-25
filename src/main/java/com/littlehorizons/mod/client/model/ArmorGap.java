package com.littlehorizons.mod.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemOnesie;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Keeps the faces of the worn diaper and onesie away from the faces of the armor above them. The parts swell with the
 * fill
 * level and would otherwise share a plane with the armor at some levels (z-fighting). A face near the armor is moved to
 * clearly below or clearly above it; the order of the faces among each other stays the same.
 */
@SideOnly(Side.CLIENT)
final class ArmorGap {

    /** Inflation of the vanilla armor boxes in model pixels; the body is 4 deep and 12 high. */
    private static final float CHESTPLATE = 1.0F;
    private static final float LEGGINGS = 0.5F;

    // Distances to the armor face, positive = outside. FROM..SPLIT moves to FROM..-BELOW, SPLIT..TO to ABOVE..TO.
    private static final float FROM = -0.45F;
    private static final float SPLIT = -0.07F;
    private static final float TO = 0.60F;
    private static final float BELOW = 0.17F;
    private static final float ABOVE = 0.20F;
    /** The tilted parts (tape tabs, ruffles) would cut through the armor; up to this distance they stay below it. */
    private static final float TILTED_SPLIT = 0.25F;

    private ArmorGap() {}

    static boolean chestplate(Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        ItemStack chest = ((EntityLivingBase) entity).getEquipmentInSlot(3);
        // On an Armor Stand the onesie is in this slot.
        return chest != null && !(chest.getItem() instanceof ItemOnesie);
    }

    /** Real leggings; the diaper itself is worn in the same slot. */
    static boolean leggings(Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        ItemStack legs = ((EntityLivingBase) entity).getEquipmentInSlot(2);
        return legs != null && !(legs.getItem() instanceof ItemDiaper);
    }

    /**
     * Call before {@link ModelDiaper#applyAnimation} for the same part: stretches the current matrix so that the part
     * ends up clear of the armor.
     *
     * @param inflate how much larger than the cube the part is drawn, including the inflation of the cube itself
     */
    static void apply(CubeDef c, float inflate, int wetBucket, int messBucket, float scale, boolean chestplate,
        boolean leggings) {
        if (!chestplate && !leggings) return;
        float[] m = stretch(c, inflate, wetBucket, messBucket, chestplate, leggings);
        GL11.glTranslatef(0F, m[1] * scale, m[3] * scale);
        GL11.glScalef(1F, m[0], m[2]);
    }

    /** {scale y, offset y, scale z, offset z} for {@link #apply}. */
    static float[] stretch(CubeDef c, float inflate, int wetBucket, int messBucket, boolean chestplate,
        boolean leggings) {
        float[] b = bounds(c, inflate, wetBucket, messBucket);
        float bottom = 12F + clear(b[1] - 12F, c.rotated, chestplate, leggings);
        float front = -2F - clear(-2F - b[2], c.rotated, chestplate, leggings);
        float back = 2F + clear(b[3] - 2F, c.rotated, chestplate, leggings);
        float sy = (bottom - b[0]) / (b[1] - b[0]);
        float sz = (back - front) / (b[3] - b[2]);
        return new float[] { sy, b[0] - sy * b[0], sz, front - sz * b[2] };
    }

    private static float clear(float distance, boolean tilted, boolean chestplate, boolean leggings) {
        if (leggings) distance = LEGGINGS + clear(distance - LEGGINGS, tilted);
        if (chestplate) distance = CHESTPLATE + clear(distance - CHESTPLATE, tilted);
        return distance;
    }

    /** Strictly increasing, so faces that did not share a plane before do not share one afterwards. */
    private static float clear(float d, boolean tilted) {
        if (tilted) {
            if (d <= FROM) return d;
            return FROM + (Math.min(d, TILTED_SPLIT) - FROM) * (-BELOW - FROM) / (TILTED_SPLIT - FROM);
        }
        if (d <= FROM || d >= TO) return d;
        return d < SPLIT ? FROM + (d - FROM) * (-BELOW - FROM) / (SPLIT - FROM)
            : ABOVE + (d - SPLIT) * (TO - ABOVE) / (TO - SPLIT);
    }

    /** {top, bottom, front, back} of the swollen part in model pixels, y down. */
    private static float[] bounds(CubeDef c, float i, int wetBucket, int messBucket) {
        float[] out = { Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE };
        for (int corner = 0; corner < 8; corner++) {
            float[] p = { (corner & 1) == 0 ? c.x - i : c.x + c.w + i,
                (corner & 2) == 0 ? 24F - (c.y + c.h) - i : 24F - c.y + i,
                (corner & 4) == 0 ? c.z - i : c.z + c.d + i };
            BoxDrawer.rotate(c, p);
            ModelDiaper.animate(c.name, wetBucket, messBucket, p);
            out[0] = Math.min(out[0], p[1]);
            out[1] = Math.max(out[1], p[1]);
            out[2] = Math.min(out[2], p[2]);
            out[3] = Math.max(out[3], p[2]);
        }
        return out;
    }
}
