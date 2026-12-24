package com.littlehorizons.mod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.blocks.LHBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Rotates the Underpad vertically when rendered inside a frame or on a Tinkers' Construct Drying Rack
 * ({@link RenderItem#renderInFrame}), so it hangs flat against the wall instead of sticking out horizontally.
 */
@SideOnly(Side.CLIENT)
public class UnderpadItemRenderer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.ENTITY && RenderItem.renderInFrame;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        RenderBlocks rb = (data != null && data.length > 0 && data[0] instanceof RenderBlocks) ? (RenderBlocks) data[0]
            : RenderBlocks.getInstance();

        GL11.glPushMatrix();
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        // DryingRackSpecialRender already scales 2x and translates ItemBlocks upward by +0.2125.
        // Rotating 90 deg around Y aligns it parallel to the rack bar/wall, then 90 deg around X hangs it vertically.
        // BlockUnderpad sits at y=[0..0.0625] -> centered at y=-0.46875 in renderBlockAsItem, so shift +0.46875 on Y
        // after scaling to pull it back flush under the rack bar instead of floating in front.
        GL11.glTranslatef(0.0F, 0.02F, 0.0F);
        GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(0.95F, 0.95F, 0.95F);
        GL11.glTranslatef(0.0F, 0.46875F, 0.0F);
        rb.renderBlockAsItem(LHBlocks.UNDERPAD, item.getItemDamage(), 1.0F);
        GL11.glPopMatrix();
    }
}
