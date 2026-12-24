package com.littlehorizons.mod.client.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.client.ClientHud;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Lets the player drag the HUD to the place they want. On closing, the nearest screen corner and the distance to it
 * are saved in the config, so the position stays sensible when the window size changes.
 */
@SideOnly(Side.CLIENT)
public class GuiHudPosition extends GuiScreen {

    private static final int ID_DONE = 1;
    private static final int ID_RESET = 2;
    private static final int ID_SMALLER = 3;
    private static final int ID_BIGGER = 4;
    private static final int ID_CHARACTER = 5;

    private GuiButton charButton;

    private final GuiScreen parent;
    private int px;
    private int py;
    private boolean dragging;
    private int grabX;
    private int grabY;

    public GuiHudPosition(GuiScreen parent) {
        this.parent = parent;
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("gui.littlehorizons." + key);
    }

    private int boxW() {
        return ClientHud.hudWidth(LHConfig.hudSize);
    }

    private int boxH() {
        return ClientHud.hudHeight(LHConfig.hudSize);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        ClientHud.editing = true;
        px = ClientHud.originX(width, LHConfig.hudSize);
        py = ClientHud.originY(height, LHConfig.hudSize);
        clampPos();
        buttonList.clear();
        int y = height - 28;
        charButton = new GuiButton(ID_CHARACTER, width / 2 - 85, y - 24, 170, 20, characterButtonLabel());
        buttonList.add(charButton);
        buttonList.add(new GuiButton(ID_SMALLER, width / 2 - 155, y, 70, 20, tr("hudpos.smaller")));
        buttonList.add(new GuiButton(ID_BIGGER, width / 2 - 80, y, 70, 20, tr("hudpos.bigger")));
        buttonList.add(new GuiButton(ID_RESET, width / 2 - 5, y, 90, 20, tr("hudpos.reset")));
        buttonList.add(new GuiButton(ID_DONE, width / 2 + 90, y, 65, 20, tr("done")));
    }

    private static String characterButtonLabel() {
        String active = ClientHud.characterFolder();
        String name = StatCollector.translateToLocal("gui.littlehorizons.hudchar." + active);
        return StatCollector.translateToLocalFormatted("gui.littlehorizons.hudpos.character", name);
    }

    private void clampPos() {
        px = Math.max(0, Math.min(width - boxW(), px));
        py = Math.max(0, Math.min(height - boxH(), py));
    }

    /** Takes the nearest corner and stores the distance to it. */
    private void apply() {
        boolean right = px + boxW() / 2 >= width / 2;
        boolean bottom = py + boxH() / 2 >= height / 2;
        LHConfig.hudCorner = (bottom ? 2 : 0) + (right ? 1 : 0);
        LHConfig.hudOffsetX = Math.max(0, right ? width - boxW() - px : px);
        LHConfig.hudOffsetY = Math.max(0, bottom ? height - boxH() - py : py);
        LHConfig.saveHud();
    }

    private boolean inside(int mx, int my) {
        return mx >= px && mx < px + boxW() && my >= py && my < py + boxH();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && inside(mouseX, mouseY)) {
            dragging = true;
            grabX = mouseX - px;
            grabY = mouseY - py;
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int lastButton, long timeSinceClick) {
        if (dragging) {
            px = mouseX - grabX;
            py = mouseY - grabY;
            clampPos();
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        if (dragging && which == 0) {
            dragging = false;
            return;
        }
        super.mouseMovedOrUp(mouseX, mouseY, which);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) {
        int step = isShiftKeyDown() ? 10 : 1;
        if (keyCode == Keyboard.KEY_LEFT) px -= step;
        else if (keyCode == Keyboard.KEY_RIGHT) px += step;
        else if (keyCode == Keyboard.KEY_UP) py -= step;
        else if (keyCode == Keyboard.KEY_DOWN) py += step;
        else {
            super.keyTyped(typed, keyCode); // Escape closes
            return;
        }
        clampPos();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ID_DONE) {
            mc.displayGuiScreen(parent);
        } else if (button.id == ID_RESET) {
            px = 4;
            py = 4;
            clampPos();
        } else if (button.id == ID_SMALLER || button.id == ID_BIGGER) {
            int size = LHConfig.hudSize + (button.id == ID_BIGGER ? 4 : -4);
            LHConfig.hudSize = Math.max(16, Math.min(128, size));
            clampPos();
        } else if (button.id == ID_CHARACTER) {
            String cur = ClientHud.characterFolder();
            int idx = 0;
            for (int i = 0; i < ClientHud.CHARACTERS.length; i++) {
                if (ClientHud.CHARACTERS[i].equals(cur)) {
                    idx = (i + 1) % ClientHud.CHARACTERS.length;
                    break;
                }
            }
            LHConfig.hudCharacter = ClientHud.CHARACTERS[idx];
            if (charButton != null) charButton.displayString = characterButtonLabel();
        }
    }

    @Override
    public void onGuiClosed() {
        apply();
        ClientHud.editing = false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, tr("hudpos.title"), width / 2, 8, 0xFFFFFF);
        drawCenteredString(fontRendererObj, tr("hudpos.hint"), width / 2, 20, 0xAAAAAA);

        int w = boxW();
        int h = boxH();
        int frame = dragging ? 0xFFFFFF55 : (inside(mouseX, mouseY) ? 0xFFFFFFFF : 0x99FFFFFF);
        drawRect(px - 1, py - 1, px + w + 1, py, frame);
        drawRect(px - 1, py + h, px + w + 1, py + h + 1, frame);
        drawRect(px - 1, py, px, py + h, frame);
        drawRect(px + w, py, px + w + 1, py + h, frame);

        // Preview: White Wolf with light-blue pacifier, split Major Wet | Minor Messy bubble,
        // boosted wet diaper, and Rash Cream badge + timer so the full HUD footprint is visible.
        ClientHud.drawHud(
            mc,
            px,
            py,
            LHConfig.hudSize,
            true,
            true,
            4,
            3,
            true,
            true,
            0xFFFFFF,
            false,
            1,
            true,
            false,
            false,
            false,
            3,
            com.littlehorizons.mod.effects.DiaperEffects.PROTECT_CREAM,
            900,
            false);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
