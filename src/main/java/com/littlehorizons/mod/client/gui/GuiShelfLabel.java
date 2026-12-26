package com.littlehorizons.mod.client.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;

import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;
import com.littlehorizons.mod.network.MessageShelfLabel;
import com.littlehorizons.mod.network.NetworkHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Small text box for naming a Diaper Shelf (opened with sneak + right-click), similar to renaming a backpack. */
@SideOnly(Side.CLIENT)
public class GuiShelfLabel extends GuiScreen {

    private static final int ID_DONE = 0;
    private static final int ID_CANCEL = 1;

    private final int x;
    private final int y;
    private final int z;
    private final String initial;
    private GuiTextField field;
    private boolean sent;

    public GuiShelfLabel(int x, int y, int z, String initial) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.initial = initial == null ? "" : initial;
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("gui.littlehorizons.shelf_label." + key);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        String text = field != null ? field.getText() : initial;
        field = new GuiTextField(fontRendererObj, width / 2 - 100, height / 2 - 10, 200, 20);
        field.setMaxStringLength(TileEntityDiaperShelf.MAX_LABEL_LENGTH);
        field.setText(text);
        field.setFocused(true);
        buttonList.clear();
        buttonList.add(new GuiButton(ID_DONE, width / 2 - 100, height / 2 + 18, 98, 20, tr("done")));
        buttonList.add(new GuiButton(ID_CANCEL, width / 2 + 2, height / 2 + 18, 98, 20, tr("cancel")));
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (!sent) NetworkHandler.CHANNEL.sendToServer(MessageShelfLabel.cancel(x, y, z));
    }

    @Override
    public void updateScreen() {
        field.updateCursorCounter();
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            save();
        } else if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
        } else {
            field.textboxKeyTyped(c, key);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        field.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ID_DONE) {
            save();
        } else if (button.id == ID_CANCEL) {
            mc.displayGuiScreen(null);
        }
    }

    private void save() {
        sent = true;
        NetworkHandler.CHANNEL.sendToServer(new MessageShelfLabel(x, y, z, field.getText()));
        mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, tr("title"), width / 2, height / 2 - 40, 0xFFFFFF);
        drawCenteredString(fontRendererObj, tr("hint"), width / 2, height / 2 - 26, 0xAAAAAA);
        field.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
