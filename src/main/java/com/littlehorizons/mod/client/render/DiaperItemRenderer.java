package com.littlehorizons.mod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders diaper icons in inventory slots with a GTNH-style percentage readout of remaining capacity (green -> yellow
 * -> orange -> red, showing "0%" in red whenever wetness or messiness has reached its maximum). Leaves the item's
 * damage value completely free for the 16 designs.
 */
@SideOnly(Side.CLIENT)
public class DiaperItemRenderer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.INVENTORY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        IIcon icon = stack.getIconIndex();
        if (icon == null) return;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int rgb = stack.getItem()
            .getColorFromItemStack(stack, 0);
        GL11.glColor4f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, 1.0F);
        drawIcon(icon);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        Undergarment u = Undergarment.of(stack);
        if (u != null && !u.isUnlimited() && (u.getLiquids() > 0 || u.getSolids() > 0)) {
            int pct;
            if (u.getLiquids() >= u.getMaxLiquids() || u.getSolids() >= u.getMaxSolids()) {
                pct = 0;
            } else {
                double fill = Math.max(u.getLiquidsPercent(), u.getSolidsPercent());
                pct = Math.max(1, Math.min(99, (int) Math.round((1.0D - fill) * 100.0D)));
            }
            int color;
            if (pct >= 70) {
                color = 0x55FF55;
            } else if (pct >= 40) {
                color = 0xFFFF55;
            } else if (pct >= 15) {
                color = 0xFFAA00;
            } else {
                color = 0xFF5555;
            }
            String text = pct + "%";
            FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glPushMatrix();
            GL11.glScalef(0.5F, 0.5F, 1.0F);
            int tw = fr.getStringWidth(text);
            int tx = Math.max(0, (32 - tw) / 2);
            fr.drawStringWithShadow(text, tx, 23, color);
            GL11.glPopMatrix();
        }
        GL11.glPopAttrib();
    }

    private static void drawIcon(IIcon icon) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(0.0D, 16.0D, 0.0D, icon.getMinU(), icon.getMaxV());
        t.addVertexWithUV(16.0D, 16.0D, 0.0D, icon.getMaxU(), icon.getMaxV());
        t.addVertexWithUV(16.0D, 0.0D, 0.0D, icon.getMaxU(), icon.getMinV());
        t.addVertexWithUV(0.0D, 0.0D, 0.0D, icon.getMinU(), icon.getMinV());
        t.draw();
    }
}
