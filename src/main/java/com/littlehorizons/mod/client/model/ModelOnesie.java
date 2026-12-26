package com.littlehorizons.mod.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.OnesieDesign;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Worn onesie: a thin layer around torso and upper arms, plus the slightly larger boxes of the worn diaper with the
 * same swelling animation. So the bulge of the diaper shows under the cloth, but not its color.
 *
 * Every face takes its texture from its position on the body (seen from the front or the back), so the design runs on
 * without a break from the torso over the diaper. Texture (128x128, 4 pixels per model pixel): front view at 0,0 and
 * back view at 0,64 (64x64 each, arms outside), side of the torso at 64,0, side of the sleeve at 80,0, plain cloth at
 * 96,0 (16 wide each).
 */
@SideOnly(Side.CLIENT)
public final class ModelOnesie {

    private static final float S = 0.0625F;
    private static final float TEXTURE = 128F;
    private static final float TORSO_INFLATE = 0.25F;
    private static final float SLEEVE_INFLATE = 0.30F;
    private static final float SLEEVE_LENGTH = 4.5F;
    /** How far the cloth lies above the diaper; the lower parts a bit closer so that no two faces share a plane. */
    private static final float DIAPER_INFLATE = 0.30F;

    private static final int FRONT = 0;
    private static final int BACK = 1;
    private static final int SIDE = 2;
    private static final int SLEEVE_SIDE = 3;
    private static final int PLAIN = 4;

    private static ResourceLocation[] textures;
    /** Carries the pose of an Armor Stand, with the arms of a player. */
    private static ModelBiped mannequin;
    private static ModelBiped neutral;

    private ModelOnesie() {}

    /** Called inside the player's model matrix, after the pose of {@code pose} was set. */
    public static void render(EntityPlayer player, ModelBiped pose, int design) {
        ItemStack diaper = Undergarment.worn(player) != null ? player.getCurrentArmor(1) : null;
        draw(
            pose,
            design,
            diaper,
            ModelDiaper.buckets(diaper, player),
            ArmorGap.chestplate(player),
            ArmorGap.leggings(player));
    }

    /**
     * On an Armor Stand, over the diaper or leggings in its legs slot.
     *
     * @param stand model of the stand inside its matrix, or null for the plain standing pose. Only its pose is used:
     *              the
     *              arms of a stand are thinner than those of a player and usually hidden.
     */
    public static void renderOnStand(int design, ItemStack legs, ModelBiped stand) {
        if (mannequin == null) {
            mannequin = new ModelBiped();
            neutral = new ModelBiped();
            neutral.isChild = false; // true by default
        }
        ModelBiped from = stand != null ? stand : neutral;
        copyPose(from.bipedBody, mannequin.bipedBody);
        copyPose(from.bipedRightArm, mannequin.bipedRightArm);
        copyPose(from.bipedLeftArm, mannequin.bipedLeftArm);
        ItemStack diaper = Undergarment.of(legs) != null ? legs : null;
        GL11.glPushMatrix();
        if (from.isChild) { // small stand, same as in ModelBiped
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0F, 24F * S, 0F);
        }
        draw(mannequin, design, diaper, ModelDiaper.buckets(diaper, null), false, legs != null && diaper == null);
        GL11.glPopMatrix();
    }

    private static void copyPose(ModelRenderer from, ModelRenderer to) {
        to.setRotationPoint(from.rotationPointX, from.rotationPointY, from.rotationPointZ);
        to.rotateAngleX = from.rotateAngleX;
        to.rotateAngleY = from.rotateAngleY;
        to.rotateAngleZ = from.rotateAngleZ;
    }

    private static void draw(ModelBiped pose, int design, ItemStack diaper, int[] buckets, boolean chestplate,
        boolean leggings) {
        bind(design);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1F, 1F, 1F, 1F);

        GL11.glPushMatrix();
        pose.bipedBody.postRender(S);
        float t = TORSO_INFLATE;
        box(-4 - t, 0 - t, -2 - t, 4 + t, 12, 2 + t, SIDE, 0, false, false);
        drawDiaperPart(diaper, buckets, chestplate, leggings);
        GL11.glPopMatrix();

        drawSleeve(pose.bipedRightArm, true);
        drawSleeve(pose.bipedLeftArm, false);

        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** Binds the texture of a design, also for {@link ModelClothes}. */
    static void bind(int design) {
        if (textures == null) {
            textures = new ResourceLocation[OnesieDesign.count()];
            for (int i = 0; i < textures.length; i++) {
                textures[i] = new ResourceLocation(
                    LittleHorizonsMod.MODID,
                    "textures/models/onesie/" + OnesieDesign.key(i) + ".png");
            }
        }
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(textures[OnesieDesign.clamp(design)]);
    }

    private static void drawDiaperPart(ItemStack diaper, int[] buckets, boolean chestplate, boolean leggings) {
        // Without a diaper the cloth lies close to the body.
        float inflate = diaper != null ? DIAPER_INFLATE : 0.05F;
        for (CubeDef c : DiaperCubes.CUBES) {
            if ("tapes".equals(c.name) && c.z == -2.7F) continue; // the small tape tabs lie flat below the cloth
            float i = c.inflate + inflate - (c.name.contains("bottom") ? 0.02F : 0F);
            GL11.glPushMatrix();
            ArmorGap.apply(c, i, buckets[0], buckets[1], S, chestplate, leggings);
            ModelDiaper.applyAnimation(c.name, buckets[0], buckets[1], S);
            BoxDrawer.applyRotation(c, S);
            box(
                c.x - i,
                24F - (c.y + c.h) - i,
                c.z - i,
                c.x + c.w + i,
                24F - c.y + i,
                c.z + c.d + i,
                SIDE,
                0,
                true,
                true);
            GL11.glPopMatrix();
        }
    }

    private static void drawSleeve(ModelRenderer arm, boolean right) {
        // Slim arms (added by some mods) are 3 instead of 4 pixels wide.
        float x0 = right ? -3F : -1F;
        float x1 = right ? 1F : 3F;
        if (!arm.cubeList.isEmpty() && arm.cubeList.get(0) instanceof ModelBox) {
            ModelBox shape = (ModelBox) arm.cubeList.get(0);
            float width = shape.posX2 - shape.posX1;
            if (width >= 2F && width <= 5F) {
                x0 = shape.posX1;
                x1 = shape.posX2;
            }
        }
        float i = SLEEVE_INFLATE;
        GL11.glPushMatrix();
        arm.postRender(S);
        // The texture is laid out along the body: the right arm covers x -8 to -4, the left arm 4 to 8.
        GL11.glTranslatef(0F, -2F * S, 0F);
        box(x0 - i, 0 - i, -2 - i, x1 + i, SLEEVE_LENGTH, 2 + i, SLEEVE_SIDE, right ? -5F : 5F, true, false);
        GL11.glPopMatrix();
    }

    /** Box in model pixels, y down. {@code shift} moves the texture sideways. Top and bottom are optional. */
    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, int side, float shift,
        boolean top, boolean bottom) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0F, 0F, -1F);
        vertex(t, x0, y0, z0, FRONT, shift);
        vertex(t, x1, y0, z0, FRONT, shift);
        vertex(t, x1, y1, z0, FRONT, shift);
        vertex(t, x0, y1, z0, FRONT, shift);
        t.setNormal(0F, 0F, 1F);
        vertex(t, x1, y0, z1, BACK, shift);
        vertex(t, x0, y0, z1, BACK, shift);
        vertex(t, x0, y1, z1, BACK, shift);
        vertex(t, x1, y1, z1, BACK, shift);
        t.setNormal(-1F, 0F, 0F);
        vertex(t, x0, y0, z1, side, shift);
        vertex(t, x0, y0, z0, side, shift);
        vertex(t, x0, y1, z0, side, shift);
        vertex(t, x0, y1, z1, side, shift);
        t.setNormal(1F, 0F, 0F);
        vertex(t, x1, y0, z0, side, shift);
        vertex(t, x1, y0, z1, side, shift);
        vertex(t, x1, y1, z1, side, shift);
        vertex(t, x1, y1, z0, side, shift);
        if (top) {
            t.setNormal(0F, -1F, 0F);
            vertex(t, x0, y0, z1, PLAIN, 0F);
            vertex(t, x1, y0, z1, PLAIN, 0F);
            vertex(t, x1, y0, z0, PLAIN, 0F);
            vertex(t, x0, y0, z0, PLAIN, 0F);
        }
        if (bottom) {
            t.setNormal(0F, 1F, 0F);
            vertex(t, x0, y1, z0, PLAIN, 0F);
            vertex(t, x1, y1, z0, PLAIN, 0F);
            vertex(t, x1, y1, z1, PLAIN, 0F);
            vertex(t, x0, y1, z1, PLAIN, 0F);
        }
        t.draw();
    }

    private static void vertex(Tessellator t, float x, float y, float z, int view, float shift) {
        float u;
        float v = clamp(4F * y, 0F, 64F);
        switch (view) {
            case FRONT:
                u = 32F + 4F * (x + shift);
                break;
            case BACK:
                u = 32F - 4F * (x + shift);
                v += 64F;
                break;
            case SIDE:
                u = 64F + clamp(4F * (z + 2F), 0F, 16F);
                break;
            case SLEEVE_SIDE:
                u = 80F + clamp(4F * (z + 2F), 0F, 16F);
                break;
            default:
                u = 96F + clamp(8F + 1.7F * x, 0F, 16F);
                v = clamp(8F + 2.6F * z, 0F, 16F);
                break;
        }
        if (view == FRONT || view == BACK) {
            // Stay on the own part of the picture: torso 16 to 48, arms beside it.
            u = shift == 0F ? clamp(u, 16F, 48F) : u < 32F ? clamp(u, 0F, 16F) : clamp(u, 48F, 64F);
        }
        t.addVertexWithUV(x * S, y * S, z * S, u / TEXTURE, v / TEXTURE);
    }

    private static float clamp(float value, float min, float max) {
        float edge = 0.05F;
        return Math.max(min + edge, Math.min(max - edge, value));
    }
}
