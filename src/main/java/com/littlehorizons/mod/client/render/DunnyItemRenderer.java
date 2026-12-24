package com.littlehorizons.mod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Draws the dunny as an item (inventory, held, dropped). The transforms for held and dropped items are
 * estimates and may need adjusting after a look in game.
 */
@SideOnly(Side.CLIENT)
public class DunnyItemRenderer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true; // behave like a block: isometric view in the inventory, block-like bobbing as an entity
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(RenderDunny.TEXTURE);
        GL11.glPushMatrix();
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0F, -0.5F, 0F); // origin is the block centre, the model's origin is its floor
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
        // Same flips as the world renderer: model space is y-down and its front points to -z.
        GL11.glTranslatef(0F, 1.5F, 0F);
        GL11.glScalef(1F, -1F, -1F);
        RenderDunny.drawModel();
        GL11.glPopMatrix();
    }
}
