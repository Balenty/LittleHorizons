package com.littlehorizons.mod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the changing table as an item. Same transforms as the dunny; held/dropped ones are estimates. */
@SideOnly(Side.CLIENT)
public class TableItemRenderer implements IItemRenderer {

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
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(RenderChangingTable.TEXTURE);
        GL11.glPushMatrix();
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0F, -0.5F, 0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0F, -0.35F, 0F);
                GL11.glScalef(0.75F, 0.75F, 0.75F);
                break;
            case EQUIPPED:
            case EQUIPPED_FIRST_PERSON:
            default:
                GL11.glTranslatef(0.5F, 0.0F, 0.5F);
                GL11.glScalef(0.7F, 0.7F, 0.7F);
                break;
        }
        GL11.glTranslatef(0F, 1.5F, 0F);
        GL11.glScalef(1F, -1F, -1F);
        RenderChangingTable.drawModel(false, true, item.getItemDamage() & 15);
        GL11.glPopMatrix();
    }
}
