package com.littlehorizons.mod.client.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.client.ClientEvents;
import com.littlehorizons.mod.client.ClientHud;
import com.littlehorizons.mod.metabolism.MetabolismPreset;
import com.littlehorizons.mod.metabolism.MetabolismSettings;
import com.littlehorizons.mod.metabolism.MetabolismType;
import com.littlehorizons.mod.metabolism.Pang;
import com.littlehorizons.mod.network.ClientState;
import com.littlehorizons.mod.network.MessageAllowLock;
import com.littlehorizons.mod.network.MessageRelease;
import com.littlehorizons.mod.network.MessageRequestState;
import com.littlehorizons.mod.network.MessageSetSettings;
import com.littlehorizons.mod.network.MessageState;
import com.littlehorizons.mod.network.NetworkHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Metabolism window: settings of both types (sliders) plus live status. Simple vanilla-style replacement for the
 * original mod's custom GUI. The state comes from the server about once per second.
 */
@SideOnly(Side.CLIENT)
public class GuiMetabolism extends GuiScreen implements SettingSlider.Listener {

    private static final int ID_TOGGLE = 100;
    private static final int ID_SLIDER = 200;
    private static final int ID_DONE = 1;
    private static final int ID_HUD = 120;
    private static final int ID_MOVE = 121;
    private static final int ID_LOCK = 122;
    private static final int ID_LEASH = 123;
    private static final int ID_PRESET = 130;
    private static final int ID_RELEASE = 140;

    private static final int COL_W = 150;
    /** The on/off switch and the Let Go button share one row. */
    private static final int HALF_W = 74;
    private static final int SETTINGS = 5;

    // control, interval (seconds), controlDecay, intervalDecay, intensity
    private static final String[] LABELS = { "control", "interval", "controlDecay", "intervalDecay", "intensity" };
    private static final double[] MIN = { 0.0, MetabolismSettings.MIN_INTERVAL, -0.01, 0.0, 0.0 };
    private static final double[] MAX = { 1.0, MetabolismSettings.MAX_INTERVAL, 0.0, 1.0, 1.0 };
    private static final String[] FORMAT = { "%.2f", "%.0f", "%.5f", "%.2f", "%.2f" };

    private final SettingSlider[][] sliders = new SettingSlider[MessageState.TYPES][SETTINGS];
    private final GuiButton[] toggles = new GuiButton[MessageState.TYPES];
    private final GuiButton[] releaseButtons = new GuiButton[MessageState.TYPES];
    private final double[][] values = new double[MessageState.TYPES][SETTINGS];
    private final boolean[] enabled = new boolean[MessageState.TYPES];

    private GuiButton hudButton;
    private GuiButton lockButton;
    private boolean allowLock;
    private GuiButton leashButton;
    private boolean allowLeash;
    private final GuiButton[] presetButtons = new GuiButton[MetabolismPreset.values().length];
    private boolean loaded;
    /** Ordinal of the preset an operator forced, -1 = none: then the settings can only be looked at. */
    private int forced = -1;
    private int ticks;

    public GuiMetabolism() {
        MetabolismType[] types = MetabolismType.values();
        for (int t = 0; t < MessageState.TYPES; t++) {
            MetabolismSettings d = MetabolismSettings.of(types[t]);
            values[t][0] = d.control;
            values[t][1] = d.interval;
            values[t][2] = d.controlDecay;
            values[t][3] = d.intervalDecay;
            values[t][4] = d.intensity;
        }
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("gui.littlehorizons." + key);
    }

    private int top() {
        // 22 px more than the old layout: a row of preset buttons sits above the two columns
        return Math.max(4, (height - 236) / 2) + 22;
    }

    private int columnX(int t) {
        return t == 0 ? width / 2 - COL_W - 5 : width / 2 + 5;
    }

    private String hudText() {
        return tr("hud") + ": " + (ClientHud.visible ? tr("on") : tr("off"));
    }

    private String lockText() {
        return tr("allowlock") + ": " + (allowLock ? tr("on") : tr("off"));
    }

    private String leashText() {
        return tr("allowleash") + ": " + (allowLeash ? tr("on") : tr("off"));
    }

    private static boolean isOver(GuiButton b, int mouseX, int mouseY) {
        return b != null && mouseX >= b.xPosition
            && mouseX < b.xPosition + b.width
            && mouseY >= b.yPosition
            && mouseY < b.yPosition + b.height;
    }

    private String toggleText(int t) {
        return tr("enabled") + ": " + (enabled[t] ? tr("on") : tr("off"));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        buttonList.clear();
        int top = top();
        MetabolismPreset[] presets = MetabolismPreset.values();
        int presetW = 74;
        int presetX = width / 2 - (presetW * presets.length + 4 * (presets.length - 1)) / 2;
        for (int i = 0; i < presets.length; i++) {
            presetButtons[i] = new GuiButton(
                ID_PRESET + i,
                presetX + i * (presetW + 4),
                top - 10,
                presetW,
                18,
                tr("preset." + presets[i].key));
            buttonList.add(presetButtons[i]);
        }
        for (int t = 0; t < MessageState.TYPES; t++) {
            int x = columnX(t);
            toggles[t] = new GuiButton(ID_TOGGLE + t, x, top + 28, HALF_W, 18, toggleText(t));
            buttonList.add(toggles[t]);
            releaseButtons[t] = new GuiButton(ID_RELEASE + t, x + COL_W - HALF_W, top + 28, HALF_W, 18, tr("release"));
            buttonList.add(releaseButtons[t]);
            for (int i = 0; i < SETTINGS; i++) {
                sliders[t][i] = new SettingSlider(
                    ID_SLIDER + t * 10 + i,
                    x,
                    top + 50 + i * 20,
                    COL_W,
                    18,
                    t,
                    i,
                    tr(LABELS[i]),
                    MIN[i],
                    MAX[i],
                    FORMAT[i],
                    values[t][i],
                    this);
                buttonList.add(sliders[t][i]);
            }
        }
        hudButton = new GuiButton(ID_HUD, width / 2 - 155, top + 192, 48, 20, hudText());
        buttonList.add(hudButton);
        buttonList.add(new GuiButton(ID_MOVE, width / 2 - 105, top + 192, 56, 20, tr("movehud")));
        lockButton = new GuiButton(ID_LOCK, width / 2 - 47, top + 192, 106, 20, lockText());
        buttonList.add(lockButton);
        leashButton = new GuiButton(ID_LEASH, width / 2 + 61, top + 192, 60, 20, leashText());
        buttonList.add(leashButton);
        updateLock();
        updateRelease();
        buttonList.add(new GuiButton(ID_DONE, width / 2 + 123, top + 192, 32, 20, tr("done")));
        requestState();
    }

    /** Presets, switches and sliders only work while no preset is forced; the forced one is highlighted. */
    private void updateLock() {
        MetabolismPreset[] presets = MetabolismPreset.values();
        for (int i = 0; i < presets.length; i++) {
            presetButtons[i].enabled = forced < 0;
            presetButtons[i].displayString = (i == forced ? "\u00a7e" : "") + tr("preset." + presets[i].key);
        }
        for (int t = 0; t < MessageState.TYPES; t++) {
            toggles[t].enabled = forced < 0;
            for (int i = 0; i < SETTINGS; i++) sliders[t][i].enabled = forced < 0;
        }
    }

    /** Let Go works during an urge with a diaper on, for operators always. The server checks it again. */
    private void updateRelease() {
        MessageState st = ClientState.latest;
        for (int t = 0; t < MessageState.TYPES; t++) {
            if (releaseButtons[t] == null) continue;
            boolean urge = st != null && st.hasDiaper
                && st.enabled[t]
                && (st.pang[t] == Pang.Minor.ordinal() || st.pang[t] == Pang.Major.ordinal());
            releaseButtons[t].enabled = urge || st != null && st.releaseAnytime;
        }
    }

    /** Fills the sliders and switches with the preset and sends both types to the server. */
    private void applyPreset(MetabolismPreset preset) {
        for (int t = 0; t < MessageState.TYPES; t++) {
            enabled[t] = preset.enabled(t);
            values[t][0] = preset.control(t);
            values[t][1] = preset.interval(t);
            values[t][2] = preset.controlDecay(t);
            values[t][3] = preset.intervalDecay(t);
            values[t][4] = preset.intensity(t);
            for (int i = 0; i < SETTINGS; i++) {
                sliders[t][i].setValue(values[t][i]);
            }
            toggles[t].displayString = toggleText(t);
            sendSettings(t);
        }
    }

    private void requestState() {
        NetworkHandler.CHANNEL.sendToServer(new MessageRequestState(true));
    }

    private void sendSettings(int t) {
        if (forced >= 0) return; // the server would refuse it
        MessageSetSettings m = new MessageSetSettings();
        m.type = t;
        m.reset = false;
        m.enabled = enabled[t];
        m.control = sliders[t][0].getValue();
        m.interval = (int) Math.round(sliders[t][1].getValue());
        m.controlDecay = sliders[t][2].getValue();
        m.intervalDecay = sliders[t][3].getValue();
        m.intensity = sliders[t][4].getValue();
        NetworkHandler.CHANNEL.sendToServer(m);
    }

    @Override
    public void onSliderReleased(SettingSlider slider) {
        values[slider.type][slider.index] = slider.getValue();
        sendSettings(slider.type);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ID_DONE) {
            mc.displayGuiScreen(null);
        } else if (button.id >= ID_PRESET && button.id < ID_PRESET + MetabolismPreset.values().length) {
            applyPreset(MetabolismPreset.values()[button.id - ID_PRESET]);
        } else if (button.id == ID_HUD) {
            ClientHud.visible = !ClientHud.visible;
            LHConfig.hudEnabled = ClientHud.visible;
            LHConfig.saveHud();
            hudButton.displayString = hudText();
        } else if (button.id == ID_LOCK) {
            allowLock = !allowLock;
            lockButton.displayString = lockText();
            NetworkHandler.CHANNEL.sendToServer(new MessageAllowLock(MessageAllowLock.PANTS, allowLock));
        } else if (button.id == ID_LEASH) {
            allowLeash = !allowLeash;
            leashButton.displayString = leashText();
            NetworkHandler.CHANNEL.sendToServer(new MessageAllowLock(MessageAllowLock.LEASH, allowLeash));
        } else if (button.id >= ID_RELEASE && button.id < ID_RELEASE + MessageState.TYPES) {
            int t = button.id - ID_RELEASE;
            NetworkHandler.CHANNEL.sendToServer(new MessageRelease(MetabolismType.values()[t] == MetabolismType.Mess));
        } else if (button.id == ID_MOVE) {
            mc.displayGuiScreen(new GuiHudPosition(this));
        } else if (button.id >= ID_TOGGLE && button.id < ID_TOGGLE + MessageState.TYPES) {
            int t = button.id - ID_TOGGLE;
            enabled[t] = !enabled[t];
            toggles[t].displayString = toggleText(t);
            sendSettings(t);
        }
    }

    @Override
    public void updateScreen() {
        ticks++;
        if (ticks % 20 == 0) requestState();

        MessageState st = ClientState.latest;
        updateRelease();
        if (st == null) return;
        allowLock = st.allowLock;
        if (lockButton != null) lockButton.displayString = lockText();
        allowLeash = st.allowLeash;
        if (leashButton != null) leashButton.displayString = leashText();
        for (int t = 0; t < MessageState.TYPES; t++) {
            enabled[t] = st.enabled[t];
            if (toggles[t] != null) toggles[t].displayString = toggleText(t);
        }
        if (forced != st.forcedPreset) {
            forced = st.forcedPreset;
            loaded = false; // show the new values
            if (toggles[0] != null) updateLock();
        }
        if (!loaded) {
            loaded = true;
            for (int t = 0; t < MessageState.TYPES; t++) {
                values[t][0] = st.control[t];
                values[t][1] = st.interval[t];
                values[t][2] = st.controlDecay[t];
                values[t][3] = st.intervalDecay[t];
                values[t][4] = st.intensity[t];
                for (int i = 0; i < SETTINGS; i++) {
                    if (sliders[t][i] != null) sliders[t][i].setValue(values[t][i]);
                }
            }
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) {
        super.keyTyped(typed, keyCode); // Escape closes
        if (keyCode == ClientEvents.KEY_OPEN.getKeyCode()) mc.displayGuiScreen(null);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false; // keep the world (and the live values) running in single player
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int top = top();
        // The headline is the title; it turns into the description of the preset the mouse is over.
        String headline = tr("title");
        int headColor = 0xFFFFFF;
        MetabolismPreset[] presets = MetabolismPreset.values();
        if (forced >= 0 && forced < presets.length) {
            headline = StatCollector
                .translateToLocalFormatted("gui.littlehorizons.preset.forced", tr("preset." + presets[forced].key));
            headColor = 0xFFAA33;
        }
        for (int i = 0; i < presets.length; i++) {
            if (isOver(presetButtons[i], mouseX, mouseY)) {
                headline = tr("preset." + presets[i].key + ".desc");
                headColor = 0xFFFF88;
            }
        }
        if (isOver(lockButton, mouseX, mouseY)) {
            headline = tr("allowlock.desc");
            headColor = 0xFFFF88;
        }
        if (isOver(leashButton, mouseX, mouseY)) {
            headline = tr("allowleash.desc");
            headColor = 0xFFFF88;
        }
        for (int t = 0; t < MessageState.TYPES; t++) {
            if (isOver(releaseButtons[t], mouseX, mouseY)) {
                headline = tr(t == 0 ? "release.wet.desc" : "release.mess.desc");
                headColor = 0xFFFF88;
            }
        }
        drawCenteredString(fontRendererObj, headline, width / 2, top - 22, headColor);
        MessageState st = ClientState.latest;

        for (int t = 0; t < MessageState.TYPES; t++) {
            int cx = columnX(t) + COL_W / 2;
            drawCenteredString(fontRendererObj, tr(t == 0 ? "wet" : "mess"), cx, top + 16, 0xFFFFFF);
            if (st == null) continue;
            if (!st.enabled[t]) {
                drawCenteredString(fontRendererObj, tr("state.off"), cx, top + 154, 0x888888);
            } else {
                Pang[] pangs = Pang.values();
                String name = tr("pang." + pangs[Math.max(0, Math.min(pangs.length - 1, st.pang[t]))].name());
                drawCenteredString(
                    fontRendererObj,
                    StatCollector.translateToLocalFormatted("gui.littlehorizons.state", name, st.pangDuration[t]),
                    cx,
                    top + 154,
                    0xDDDDDD);
                drawCenteredString(
                    fontRendererObj,
                    StatCollector.translateToLocalFormatted(
                        "gui.littlehorizons.current",
                        String.format("%.3f", st.currentControl[t]),
                        String.format("%.0f", st.currentInterval[t]),
                        st.tickCount[t]),
                    cx,
                    top + 165,
                    0xAAAAAA);
            }
        }

        String diaper;
        if (st == null) {
            diaper = tr("loading");
        } else if (!st.hasDiaper) {
            diaper = tr("nodiaper");
        } else {
            diaper = st.unlimitedDiaper
                ? StatCollector.translateToLocalFormatted("gui.littlehorizons.diaper.void", st.liquids, st.solids)
                : StatCollector.translateToLocalFormatted(
                    "gui.littlehorizons.diaper",
                    st.liquids,
                    st.maxLiquids,
                    st.solids,
                    st.maxSolids);
            if (st.rashProtectSeconds > 0) {
                int min = st.rashProtectSeconds / 60;
                int sec = st.rashProtectSeconds % 60;
                String kindKey = st.rashProtectKind == com.littlehorizons.mod.effects.DiaperEffects.PROTECT_CREAM
                    ? "gui.littlehorizons.protect.cream"
                    : "gui.littlehorizons.protect.powder";
                diaper = diaper + "  \u00a7b"
                    + StatCollector.translateToLocalFormatted(kindKey, String.format("%d:%02d", min, sec));
            }
        }
        drawCenteredString(fontRendererObj, diaper, width / 2, top + 180, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
