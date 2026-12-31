package com.littlehorizons.mod.client.model;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.entity.EntityToiletSeat;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Worn diaper model. Draws the boxes of the original GeckoLib model (DiaperCubes) with the body's transform.
 *
 * The boxes are drawn by {@link BoxDrawer} (fractional box sizes are not supported by vanilla 1.7.10 boxes).
 *
 * Wetness is shown by (a) the original per-bone scale/position animation (DiaperAnimations, applied along the bone
 * hierarchy of DiaperBones, around the real bone pivots) and
 * (b) a yellow / brown colour tint on the parts the original design JSONs mark as wet / mess parts.
 * The original's generated "faded" overlay textures are NOT ported; the tint is an approximation.
 */
@SideOnly(Side.CLIENT)
public class ModelDiaper extends ModelBiped {

    private static final float[] WET_COLOR = { 1.0F, 0.93F, 0.35F };
    private static final float[] MESS_COLOR = { 0.50F, 0.33F, 0.17F };
    private static final float TINT_STRENGTH = 0.85F;
    /** Tape colours that tell the Night and the Nano Diaper apart from the SAP Diaper. */
    private static final float[] NIGHT_TAPES = { 0.42F, 0.45F, 0.95F };
    private static final float[] NANO_TAPES = { 0.25F, 0.72F, 0.68F };

    private static final ModelDiaper INSTANCE = new ModelDiaper();

    private DiaperDesign design = DiaperDesign.byId(null);
    private boolean pullUp;
    private float[] tapes;
    private double liquids;
    private double solids;

    private ModelDiaper() {
        super(0.0F, 0.0F, DiaperCubes.TEXTURE_WIDTH, DiaperCubes.TEXTURE_HEIGHT);
    }

    public static ModelDiaper prepare(ItemStack stack, net.minecraft.entity.Entity entity) {
        INSTANCE.design = ItemDiaper.getDesign(stack);
        Undergarment u = Undergarment.of(stack);
        INSTANCE.pullUp = u != null && u.type()
            .isPullUp();
        INSTANCE.tapes = u == null ? null
            : (u.type()
                .isNight() ? NIGHT_TAPES
                    : (u.type()
                        .isNano() ? NANO_TAPES : null));
        double[] fill = visibleFill(u, entity);
        INSTANCE.liquids = fill[0];
        INSTANCE.solids = fill[1];
        return INSTANCE;
    }

    /** How full the diaper looks: {wet, messy}, each 0 to 1. */
    private static double[] visibleFill(Undergarment u, Entity entity) {
        if (u == null) return new double[2];
        if (!u.isUnlimited()) return new double[] { u.getLiquidsPercent(), u.getSolidsPercent() };
        // Void Diaper: clean, only briefly tinted right after an accident.
        boolean[] flash = entity == null ? new boolean[2]
            : com.littlehorizons.mod.client.VoidFlash
                .update(entity.getEntityId(), u.getLiquids() - u.getWater(), u.getSolids());
        return new double[] { flash[0] ? 0.6D : 0, flash[1] ? 0.6D : 0 };
    }

    /** Swelling steps {wet, messy} of a worn diaper for {@link #applyAnimation}, both 0 without a diaper. */
    static int[] buckets(ItemStack stack, Entity entity) {
        if (EntityToiletSeat.hidesDiaper(entity)) return new int[2];
        double[] fill = visibleFill(stack == null ? null : Undergarment.of(stack), entity);
        return new int[] { bucket(fill[0]), bucket(fill[1]) };
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        if (EntityToiletSeat.hidesDiaper(entity)) return;
        // Lets the vanilla model compute the body pose (sneaking etc.); we only reuse the body transform.
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);

        int wetBucket = bucket(liquids);
        int messBucket = bucket(solids);

        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glPushMatrix();
        if (isChild) {
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0.0F, 16.0F * scale, 0.0F);
        }
        GL11.glTranslatef(
            bipedBody.rotationPointX * scale,
            bipedBody.rotationPointY * scale,
            bipedBody.rotationPointZ * scale);
        GL11.glRotatef(bipedBody.rotateAngleZ * (180F / (float) Math.PI), 0F, 0F, 1F);
        GL11.glRotatef(bipedBody.rotateAngleY * (180F / (float) Math.PI), 0F, 1F, 0F);
        GL11.glRotatef(bipedBody.rotateAngleX * (180F / (float) Math.PI), 1F, 0F, 0F);

        boolean chestplate = ArmorGap.chestplate(entity);
        for (CubeDef c : DiaperCubes.CUBES) {
            // Pull-Ups are slip-on training pants without the 4 front adhesive tape tabs (z == -2.7F).
            if (pullUp && "tapes".equals(c.name) && c.z == -2.7F) continue;
            float[] tint = tintFor(c.name);
            GL11.glColor4f(tint[0], tint[1], tint[2], 1F);
            GL11.glPushMatrix();
            ArmorGap.apply(c, c.inflate, wetBucket, messBucket, scale, chestplate, false);
            applyAnimation(c.name, wetBucket, messBucket, scale);
            BoxDrawer.drawCube(c, scale, DiaperCubes.TEXTURE_WIDTH, DiaperCubes.TEXTURE_HEIGHT);
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glPopMatrix();
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** Moves and scales the current matrix like the swollen part {@code cube} of the diaper. */
    static void applyAnimation(String cube, int wetBucket, int messBucket, float scale) {
        if (wetBucket <= 0 && messBucket <= 0) return;
        // Like GeckoLib: every animated bone above the cube (and the cube's own bone) transforms it, outermost
        // first. So the tapes move with "front". Position, then scale around the bone's pivot.
        for (String bone : DiaperBones.animatedChain(cube)) {
            float[] a = DiaperAnimations.get(wetBucket, messBucket, bone);
            if (a == null) continue;
            float[] pivot = DiaperBones.pivot(bone);
            float pivotY = 24F - pivot[1]; // Bedrock y up -> model y down
            GL11.glTranslatef(a[0] * scale, -a[1] * scale, a[2] * scale);
            GL11.glTranslatef(pivot[0] * scale, pivotY * scale, pivot[2] * scale);
            GL11.glScalef(a[3], a[4], a[5]);
            GL11.glTranslatef(-pivot[0] * scale, -pivotY * scale, -pivot[2] * scale);
        }
    }

    /** Does the same as {@link #applyAnimation} to a point {x, y, z} in model pixels. */
    static void animate(String cube, int wetBucket, int messBucket, float[] p) {
        if (wetBucket <= 0 && messBucket <= 0) return;
        List<String> chain = DiaperBones.animatedChain(cube);
        for (int k = chain.size() - 1; k >= 0; k--) {
            float[] a = DiaperAnimations.get(wetBucket, messBucket, chain.get(k));
            if (a == null) continue;
            float[] pivot = DiaperBones.pivot(chain.get(k));
            float pivotY = 24F - pivot[1];
            p[0] = (p[0] - pivot[0]) * a[3] + pivot[0] + a[0];
            p[1] = (p[1] - pivotY) * a[4] + pivotY - a[1];
            p[2] = (p[2] - pivot[2]) * a[5] + pivot[2] + a[2];
        }
    }

    private static int bucket(double fraction) {
        return Math.max(0, Math.min(5, (int) (fraction * 100) / 20));
    }

    /** Original design JSONs: wet parts FRONT_BOTTOM, BOTTOM (+ FRONT for some); mess parts BACK, BACK_BOTTOM. */
    private float[] tintFor(String name) {
        if (tapes != null && "tapes".equals(name)) return tapes;
        boolean wet = name.equals("front_bottom") || name.equals("bottom")
            || (name.equals("front") && design.wetsFront());
        boolean mess = name.equals("back") || name.equals("back_bottom");
        float[] rgb = { 1F, 1F, 1F };
        if (wet && liquids > 0) mix(rgb, WET_COLOR, (float) liquids * TINT_STRENGTH);
        if (mess && solids > 0) mix(rgb, MESS_COLOR, (float) solids * TINT_STRENGTH);
        return rgb;
    }

    private static void mix(float[] rgb, float[] target, float amount) {
        for (int i = 0; i < 3; i++) {
            rgb[i] = rgb[i] + (target[i] - rgb[i]) * amount;
        }
    }
}
