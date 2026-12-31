package com.littlehorizons.mod.client;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.network.SizeClient;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Shows a working Potion of Shrinking / Growth beside the inventory, below the potion effects of the game and with the
 * same look. Only drawn: there is no real {@code Potion} behind it, so it needs no potion id.
 */
@SideOnly(Side.CLIENT)
public final class SizeBuff {

    private static final ResourceLocation FRAME = new ResourceLocation("textures/gui/container/inventory.png");
    private static final ResourceLocation SHRINKING = icon("shrinking");
    private static final ResourceLocation GROWTH = icon("growth");

    private static final int LEFT = 124;
    private static final int WIDTH = 140;
    private static final int HEIGHT = 32;

    private static Field guiLeft;
    private static Field guiTop;

    private SizeBuff() {}

    private static ResourceLocation icon(String name) {
        return new ResourceLocation(LittleHorizonsMod.MODID, "textures/gui/effects/" + name + ".png");
    }

    /** Inside {@code drawScreen}, while the origin is the upper left corner of the window. */
    public static void draw(GuiContainer gui) {
        int seconds = secondsLeft(gui);
        if (seconds <= 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean small = SizeClient.isSmall(mc.thePlayer.getEntityId());
        int x = -LEFT;
        int y = rowY(mc);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        mc.getTextureManager()
            .bindTexture(FRAME);
        Gui.func_146110_a(x, y, 0, 166, WIDTH, HEIGHT, 256, 256);
        mc.getTextureManager()
            .bindTexture(small ? SHRINKING : GROWTH);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
        String name = I18n.format("effect.littlehorizons." + (small ? "shrinking" : "growth"));
        mc.fontRenderer.drawStringWithShadow(name, x + 28, y + 6, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow(time(seconds), x + 28, y + 16, 0x7F7F7F);
        GL11.glPopAttrib();
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /** For NEI: true if this place of its item lists is needed here. */
    public static boolean covers(GuiContainer gui, int x, int y, int width, int height) {
        if (secondsLeft(gui) <= 0) return false;
        try {
            if (guiLeft == null) {
                guiLeft = ReflectionHelper.findField(GuiContainer.class, "guiLeft", "field_147003_i");
                guiTop = ReflectionHelper.findField(GuiContainer.class, "guiTop", "field_147009_r");
            }
            int left = guiLeft.getInt(gui) - LEFT;
            int top = guiTop.getInt(gui) + rowY(Minecraft.getMinecraft());
            return x + width > left && x < left + WIDTH && y + height > top && y < top + HEIGHT;
        } catch (Exception e) {
            return false;
        }
    }

    private static int secondsLeft(GuiContainer gui) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(gui instanceof InventoryEffectRenderer) || mc.thePlayer == null) return 0;
        return SizeClient.secondsOf(mc.thePlayer.getEntityId());
    }

    /** The game puts more than five effects closer together, the last one then stays at 132. */
    private static int rowY(Minecraft mc) {
        return Math.min(
            5,
            mc.thePlayer.getActivePotionEffects()
                .size())
            * 33;
    }

    private static String time(int seconds) {
        int hours = seconds / 3600;
        int minutes = seconds / 60 % 60;
        return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, seconds % 60)
            : String.format("%d:%02d", minutes, seconds % 60);
    }
}
