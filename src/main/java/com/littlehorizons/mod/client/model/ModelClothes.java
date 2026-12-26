package com.littlehorizons.mod.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.items.ItemFootwear;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Worn Mittens, Booties, Grippy Socks and Bonnet. They have no textures of their own: the cloth is the back view of the
 * onesie with the same design (see {@link ModelOnesie}), where the pattern has no main motif, and ribbons, cuffs and
 * soles have the color of its sleeve hem. So a set always matches.
 *
 * The footwear is armor, vanilla draws it through this model. Mittens and Bonnet are Baubles and drawn by ClientEvents.
 */
@SideOnly(Side.CLIENT)
public final class ModelClothes extends ModelBiped {

    private static final float S = 0.0625F;
    private static final float TEXTURE = 128F;
    /** Cloth pattern in the texture: middle of the torso seen from behind, below the neckline. */
    private static final float PATTERN_U = 32F;
    private static final float PATTERN_V = 74F;
    private static final float PATTERN_WIDTH = 20F;
    private static final float PATTERN_HEIGHT = 38F;
    /** A pixel of the sleeve hem. */
    private static final float TRIM_U = 8F;
    private static final float TRIM_V = 16.5F;

    private static final int FRONT = 1;
    private static final int BACK = 2;
    private static final int LEFT = 4;
    private static final int RIGHT = 8;
    private static final int TOP = 16;
    private static final int BOTTOM = 32;
    private static final int ALL = 63;

    private static final ModelClothes FOOTWEAR = new ModelClothes();

    private boolean grippy;

    private ModelClothes() {
        super(0.0F);
    }

    // ---- footwear (armor) ------------------------------------------------------------------------------------

    /**
     * The armor model of Booties or Grippy Socks; the texture comes from {@link ItemFootwear#getArmorTexture}. It keeps
     * the current color, because vanilla draws it again for the hurt overlay and the enchantment glint.
     */
    public static ModelBiped footwear(boolean grippy, Entity wearer) {
        FOOTWEAR.grippy = grippy;
        FOOTWEAR.isSneak = wearer != null && wearer.isSneaking();
        return FOOTWEAR;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        boolean cull = begin();
        GL11.glPushMatrix();
        if (isChild) { // same as in ModelBiped
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0F, 24F * scale, 0F);
        }
        drawFoot(bipedRightLeg, true);
        drawFoot(bipedLeftLeg, false);
        GL11.glPopMatrix();
        end(cull);
    }

    private void drawFoot(ModelRenderer leg, boolean right) {
        // The feet touch each other, so their inner sides stay close to the leg and one foot is slightly larger.
        float i = right ? 0.62F : 0.66F;
        float in = 0.08F;
        float x0 = -2F - (right ? i : in);
        float x1 = 2F + (right ? in : i);
        GL11.glPushMatrix();
        leg.postRender(S);
        if (grippy) {
            cloth(x0, 6.4F, -2F - i, x1, 12.1F, 2F + i, ALL & ~TOP);
            cuff(x0, 5.2F, i + 0.1F, x1, 6.6F, right);
            // Rubber dots on the sole
            for (int k = 0; k < 6; k++) {
                float x = k % 2 == 0 ? -1.4F : 0.5F;
                float z = -2F + k / 2 * 1.6F;
                trim(x, 11.9F, z, x + 0.9F, 12.3F, z + 0.9F);
            }
        } else {
            cloth(x0, 8.8F, -2F - i, x1, 11.7F, 2F + i, ALL & ~TOP);
            cuff(x0, 7.6F, i + 0.35F, x1, 9.0F, right);
            // Round toe cap and sole
            trim(x0 + 0.35F, 9.9F, -3.4F, x1 - 0.35F, 11.7F, -2F - i);
            trim(x0 - 0.05F, 11.65F, -2.75F, x1 + 0.05F, 12.1F, 2.1F + i);
        }
        GL11.glPopMatrix();
    }

    private static void cuff(float x0, float y0, float i, float x1, float y1, boolean right) {
        float more = 0.12F;
        trim(right ? x0 - more : x0, y0, -2F - i, right ? x1 : x1 + more, y1, 2F + i);
    }

    // ---- Baubles ---------------------------------------------------------------------------------------------

    /** Called inside the player's model matrix, after the pose of {@code pose} was set. */
    public static void renderMittens(ModelBiped pose, int design) {
        ModelOnesie.bind(design);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        boolean cull = begin();
        drawMitten(pose.bipedRightArm, true);
        drawMitten(pose.bipedLeftArm, false);
        end(cull);
    }

    /** Called right after vanilla drew the right arm of {@code pose} in first person, with the same matrix. */
    public static void renderFirstPersonMitten(ModelBiped pose, int design) {
        ModelOnesie.bind(design);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        boolean cull = begin();
        drawMitten(pose.bipedRightArm, true);
        end(cull);
    }

    private static void drawMitten(ModelRenderer arm, boolean right) {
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
        float i = 0.38F;
        GL11.glPushMatrix();
        arm.postRender(S);
        cloth(x0 - i, 6.6F, -2F - i, x1 + i, 10.5F, 2F + i, ALL & ~TOP);
        trim(x0 - 0.6F, 5.6F, -2.6F, x1 + 0.6F, 6.8F, 2.6F);
        // Thumb on the front edge
        float middle = (x0 + x1) / 2F + (right ? 0.4F : -0.4F);
        cloth(middle - 0.8F, 7.2F, -3.5F, middle + 0.8F, 9.4F, -2F - i, ALL & ~BACK);
        GL11.glPopMatrix();
    }

    /** Called inside the player's model matrix, after the pose of {@code pose} was set. */
    public static void renderBonnet(ModelBiped pose, int design) {
        ModelOnesie.bind(design);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        boolean cull = begin();
        GL11.glPushMatrix();
        pose.bipedHead.postRender(S);
        // Open at the face and at the neck, outside of the hat layer of the skin
        cloth(-4.7F, -8.7F, -3.6F, 4.7F, -0.6F, 4.7F, ALL & ~FRONT & ~BOTTOM);
        cloth(-3.7F, -7.8F, 4.7F, 3.7F, -1.4F, 5.5F, ALL & ~FRONT);
        // Ruffle around the face
        for (int k = 0; k < 7; k++) {
            float out = k % 2 == 0 ? 0F : 0.35F;
            float x = -5.25F + k * 1.5F;
            trim(x, -9.2F - out, -4.8F - out, x + 1.5F, -8.05F, -3.5F);
        }
        for (int k = 0; k < 5; k++) {
            float out = k % 2 == 0 ? 0.35F : 0F;
            float y = -8.05F + k * 1.5F;
            trim(-5.2F - out, y, -4.8F - out, -4.05F, y + 1.5F, -3.5F);
            trim(4.05F, y, -4.8F - out, 5.2F + out, y + 1.5F, -3.5F);
        }
        // Ribbon under the chin with a bow
        trim(-4.8F, -0.55F, -4.2F, -4.1F, 0.7F, -3.6F);
        trim(4.1F, -0.55F, -4.2F, 4.8F, 0.7F, -3.6F);
        trim(-4.8F, 0.1F, -4.15F, 4.8F, 0.7F, -3.65F);
        trim(-0.6F, 0.6F, -4.8F, 0.6F, 1.8F, -3.6F);
        trim(-2.6F, 0.3F, -4.5F, -0.6F, 2.1F, -3.9F);
        trim(0.6F, 0.3F, -4.5F, 2.6F, 2.1F, -3.9F);
        trim(-1.5F, 1.8F, -4.4F, -0.5F, 3.4F, -4.0F);
        trim(0.5F, 1.8F, -4.4F, 1.5F, 3.4F, -4.0F);
        GL11.glPopMatrix();
        end(cull);
    }

    // ---- drawing ---------------------------------------------------------------------------------------------

    private static boolean begin() {
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        return cull;
    }

    private static void end(boolean cull) {
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void cloth(float x0, float y0, float z0, float x1, float y1, float z1, int faces) {
        box(x0, y0, z0, x1, y1, z1, faces, true);
    }

    private static void trim(float x0, float y0, float z0, float x1, float y1, float z1) {
        box(x0, y0, z0, x1, y1, z1, ALL, false);
    }

    /** Box in model pixels, y down, front = -z. */
    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, int faces, boolean pattern) {
        Tessellator t = Tessellator.instance;
        float w = pattern ? x1 - x0 : 0F;
        float h = pattern ? y1 - y0 : 0F;
        float d = pattern ? z1 - z0 : 0F;
        t.startDrawingQuads();
        if ((faces & FRONT) != 0) {
            t.setNormal(0F, 0F, -1F);
            quad(t, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, w, h);
        }
        if ((faces & BACK) != 0) {
            t.setNormal(0F, 0F, 1F);
            quad(t, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, w, h);
        }
        if ((faces & LEFT) != 0) {
            t.setNormal(-1F, 0F, 0F);
            quad(t, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, d, h);
        }
        if ((faces & RIGHT) != 0) {
            t.setNormal(1F, 0F, 0F);
            quad(t, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, d, h);
        }
        if ((faces & TOP) != 0) {
            t.setNormal(0F, -1F, 0F);
            quad(t, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, w, d);
        }
        if ((faces & BOTTOM) != 0) {
            t.setNormal(0F, 1F, 0F);
            quad(t, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, w, d);
        }
        t.draw();
    }

    /** Corners in the order top left, top right, bottom right, bottom left; size 0 = plain hem color. */
    private static void quad(Tessellator t, float ax, float ay, float az, float bx, float by, float bz, float cx,
        float cy, float cz, float dx, float dy, float dz, float width, float height) {
        float u0 = TRIM_U;
        float u1 = TRIM_U;
        float v0 = TRIM_V;
        float v1 = TRIM_V;
        if (width > 0F && height > 0F) {
            // 4 texture pixels per model pixel like the onesie, a bit fewer on the large faces of the Bonnet
            float density = Math.min(4F, Math.min(PATTERN_WIDTH / width, PATTERN_HEIGHT / height));
            u0 = PATTERN_U - width * density / 2F;
            u1 = PATTERN_U + width * density / 2F;
            v0 = PATTERN_V;
            v1 = PATTERN_V + height * density;
        }
        t.addVertexWithUV(ax * S, ay * S, az * S, u0 / TEXTURE, v0 / TEXTURE);
        t.addVertexWithUV(bx * S, by * S, bz * S, u1 / TEXTURE, v0 / TEXTURE);
        t.addVertexWithUV(cx * S, cy * S, cz * S, u1 / TEXTURE, v1 / TEXTURE);
        t.addVertexWithUV(dx * S, dy * S, dz * S, u0 / TEXTURE, v1 / TEXTURE);
    }
}
