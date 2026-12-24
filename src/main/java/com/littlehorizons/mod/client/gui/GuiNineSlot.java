package com.littlehorizons.mod.client.gui;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Compact 2-row (18-slot) vanilla-style chest GUI shared by the Diaper Bag and Diaper Pail. */
@SideOnly(Side.CLIENT)
public class GuiNineSlot extends GuiContainer {

    private static final ResourceLocation CHEST_TEX = new ResourceLocation("textures/gui/container/generic_54.png");
    private final String titleKey;
    private final int slotCount;

    public GuiNineSlot(Container container, String titleKey) {
        super(container);
        this.titleKey = titleKey;
        this.slotCount = Math.max(0, container.inventorySlots.size() - 36);
        this.xSize = 176;
        this.ySize = 150;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocal(titleKey), 8, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 94, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager()
            .bindTexture(CHEST_TEX);
        int x = (width - xSize) / 2;
        int y = (height - ySize) / 2;
        // Top header + 2 rows of 9 slots (height 53px), then player inventory (height 97px from y=125 in generic_54).
        drawTexturedModalRect(x, y, 0, 0, xSize, 53);
        drawTexturedModalRect(x, y + 53, 0, 125, xSize, 97);
        // Hide unused slot frames on row 2 (e.g. 13-slot Diaper Bag leaves 5 slots unused on row 2).
        if (slotCount > 9 && slotCount < 18) {
            int usedOnRow2 = slotCount - 9;
            drawRect(x + 7 + usedOnRow2 * 18, y + 35, x + 7 + 9 * 18, y + 53, 0xFFC6C6C6);
        }
    }
}
