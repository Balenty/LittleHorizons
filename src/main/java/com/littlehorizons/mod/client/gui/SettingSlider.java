package com.littlehorizons.mod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A horizontal slider built on GuiButton. Reports when the mouse button is released after dragging. */
@SideOnly(Side.CLIENT)
public class SettingSlider extends GuiButton {

    public interface Listener {

        void onSliderReleased(SettingSlider slider);
    }

    public final int type;
    public final int index;

    private final String label;
    private final double min;
    private final double max;
    private final String format;
    private final Listener listener;
    private double value;
    private boolean dragging;

    public SettingSlider(int id, int x, int y, int width, int height, int type, int index, String label, double min,
        double max, String format, double value, Listener listener) {
        super(id, x, y, width, height, "");
        this.type = type;
        this.index = index;
        this.label = label;
        this.min = min;
        this.max = max;
        this.format = format;
        this.listener = listener;
        setValue(value);
    }

    public double getValue() {
        return value;
    }

    public void setValue(double v) {
        value = Math.max(min, Math.min(max, v));
        updateText();
    }

    private void updateText() {
        displayString = label + ": " + String.format(format, value);
    }

    private double fraction() {
        return (value - min) / (max - min);
    }

    private void setFromMouse(int mouseX) {
        double t = (double) (mouseX - (xPosition + 4)) / (double) (width - 8);
        t = Math.max(0.0, Math.min(1.0, t));
        value = min + t * (max - min);
        if (format.equals("%.0f")) value = Math.round(value); // whole numbers, e.g. the interval
        updateText();
    }

    @Override
    public int getHoverState(boolean mouseOver) {
        return 0; // no hover highlight, the handle shows the position
    }

    @Override
    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        if (dragging) setFromMouse(mouseX);
        int handleX = xPosition + (int) (fraction() * (width - 8));
        drawRect(handleX, yPosition, handleX + 8, yPosition + height, 0xFF000000);
        drawRect(handleX + 1, yPosition + 1, handleX + 7, yPosition + height - 1, enabled ? 0xFFB0B0B0 : 0xFF606060);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (super.mousePressed(mc, mouseX, mouseY)) {
            dragging = true;
            setFromMouse(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        if (dragging) {
            dragging = false;
            listener.onSliderReleased(this);
        }
    }
}
