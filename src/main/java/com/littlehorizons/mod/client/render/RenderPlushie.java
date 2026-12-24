package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.TileEntityPlushie;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Cute seated 3D plushie TESR + item renderer for 5 animals: Teddy, Wolf, Husky, Tiger, Cat. */
@SideOnly(Side.CLIENT)
public class RenderPlushie extends TileEntitySpecialRenderer implements IItemRenderer {

    // Palette per animal: { body, belly/muzzle, earInner/accent, nose, eye }
    private static final int[][] PALETTE = { { 0xA66E3E, 0xE6C39A, 0xD94343, 0x3A2416, 0x1A1A1A }, // 0 Teddy
        { 0x8E949E, 0xE4E8EE, 0x626770, 0x222226, 0x222226 }, // 1 Wolf
        { 0x526175, 0xF5F8FC, 0xD6E6F5, 0x1D2228, 0x4FC3F7 }, // 2 Husky (ice-blue eyes!)
        { 0xE6852E, 0xFAF2E6, 0x222024, 0x2B1D1D, 0x2A6B38 }, // 3 Tiger (black stripes)
        { 0xF0B27A, 0xFFF5EB, 0xF5A3B7, 0xE87A96, 0x3D9E5A } // 4 Cat (soft tabby + pink ears/nose)
    };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int variant = 0;
        int facing = 0;
        if (te instanceof TileEntityPlushie) {
            TileEntityPlushie p = (TileEntityPlushie) te;
            variant = p.variant % PALETTE.length;
            facing = p.facing & 3;
        }
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + RenderMatDecor.lift(te), z + 0.5);
        GL11.glRotatef(-90.0F * facing, 0F, 1F, 0F);
        drawPlushie(variant);
        GL11.glPopMatrix();
    }

    public static void drawPlushie(int variant) {
        int v = Math.max(0, Math.min(PALETTE.length - 1, variant));
        int body = PALETTE[v][0];
        int belly = PALETTE[v][1];
        int accent = PALETTE[v][2];
        int nose = PALETTE[v][3];
        int eye = PALETTE[v][4];

        RenderUtil.beginColorBoxes();

        // Seated chubby body (faces +Z)
        RenderUtil.boxRgb(-0.15, 0.02, -0.12, 0.15, 0.32, 0.12, body);
        // Soft belly patch on front
        RenderUtil.boxRgb(-0.10, 0.06, 0.115, 0.10, 0.27, 0.132, belly);

        // Two seated legs sticking forward (+Z) with paw pads
        RenderUtil.boxRgb(-0.16, 0.00, 0.06, -0.05, 0.11, 0.25, body);
        RenderUtil.boxRgb(0.05, 0.00, 0.06, 0.16, 0.11, 0.25, body);
        RenderUtil.boxRgb(-0.145, 0.015, 0.245, -0.065, 0.095, 0.26, belly);
        RenderUtil.boxRgb(0.065, 0.015, 0.245, 0.145, 0.095, 0.26, belly);

        // Two cute arms slightly angled forward
        RenderUtil.boxRgb(-0.22, 0.16, -0.04, -0.15, 0.28, 0.12, body);
        RenderUtil.boxRgb(0.15, 0.16, -0.04, 0.22, 0.28, 0.12, body);

        // Tail on the back (-Z)
        if (v == 0) {
            // Teddy: small round pom tail
            RenderUtil.boxRgb(-0.045, 0.05, -0.18, 0.045, 0.14, -0.12, body);
        } else {
            // Wolf / Husky / Tiger / Cat: fluffy curled tail
            RenderUtil.boxRgb(-0.045, 0.04, -0.24, 0.045, 0.13, -0.12, body);
            RenderUtil.boxRgb(-0.04, 0.12, -0.26, 0.04, 0.23, -0.18, v == 3 ? accent : belly);
        }

        // Cute big head
        RenderUtil.boxRgb(-0.16, 0.32, -0.14, 0.16, 0.60, 0.14, body);

        // Husky white facial mask
        if (v == 2) {
            RenderUtil.boxRgb(-0.12, 0.33, 0.135, 0.12, 0.50, 0.148, belly);
        }

        // Muzzle & nose
        double snoutZ = (v == 1 || v == 2) ? 0.24 : 0.21;
        RenderUtil.boxRgb(-0.075, 0.34, 0.14, 0.075, 0.44, snoutZ, belly);
        RenderUtil.boxRgb(-0.032, 0.405, snoutZ - 0.005, 0.032, 0.445, snoutZ + 0.018, nose);

        // Eyes with white shine pixel
        RenderUtil.boxRgb(-0.105, 0.46, 0.138, -0.055, 0.515, 0.152, eye);
        RenderUtil.boxRgb(0.055, 0.46, 0.138, 0.105, 0.515, 0.152, eye);
        RenderUtil.boxRgb(-0.10, 0.495, 0.145, -0.08, 0.512, 0.156, 0xFFFFFF);
        RenderUtil.boxRgb(0.06, 0.495, 0.145, 0.08, 0.512, 0.156, 0xFFFFFF);

        // Ears
        if (v == 0) {
            // Teddy: round ears + red bow tie!
            RenderUtil.boxRgb(-0.19, 0.56, -0.05, -0.09, 0.66, 0.05, body);
            RenderUtil.boxRgb(0.09, 0.56, -0.05, 0.19, 0.66, 0.05, body);
            RenderUtil.boxRgb(-0.165, 0.585, 0.04, -0.115, 0.635, 0.056, belly);
            RenderUtil.boxRgb(0.115, 0.585, 0.04, 0.165, 0.635, 0.056, belly);
            RenderUtil.boxRgb(-0.08, 0.28, 0.125, 0.08, 0.33, 0.155, accent);
        } else {
            // Pointed canine/feline ears
            RenderUtil.boxRgb(-0.155, 0.60, -0.04, -0.065, 0.69, 0.05, body);
            RenderUtil.boxRgb(0.065, 0.60, -0.04, 0.155, 0.69, 0.05, body);
            RenderUtil.boxRgb(-0.135, 0.69, -0.025, -0.085, 0.74, 0.035, body);
            RenderUtil.boxRgb(0.085, 0.69, -0.025, 0.135, 0.74, 0.035, body);
            RenderUtil.boxRgb(-0.135, 0.615, 0.042, -0.085, 0.68, 0.056, v == 4 ? accent : belly);
            RenderUtil.boxRgb(0.085, 0.615, 0.042, 0.135, 0.68, 0.056, v == 4 ? accent : belly);
        }

        // Tiger stripes
        if (v == 3) {
            RenderUtil.boxRgb(-0.165, 0.51, -0.06, 0.165, 0.54, -0.01, accent);
            RenderUtil.boxRgb(-0.165, 0.43, -0.12, 0.165, 0.46, -0.08, accent);
            RenderUtil.boxRgb(-0.155, 0.19, -0.05, 0.155, 0.22, 0.02, accent);
        }

        RenderUtil.endColorBoxes();
    }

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
            GL11.glTranslatef(0F, -0.45F, 0F);
            GL11.glScalef(1.25F, 1.25F, 1.25F);
            GL11.glRotatef(180F, 0F, 1F, 0F);
        } else {
            GL11.glTranslatef(0.5F, 0.15F, 0.5F);
            GL11.glScalef(0.95F, 0.95F, 0.95F);
        }
        drawPlushie(item.getItemDamage());
        GL11.glPopMatrix();
    }
}
