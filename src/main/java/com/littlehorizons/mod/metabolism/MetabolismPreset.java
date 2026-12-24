package com.littlehorizons.mod.metabolism;

import java.util.Locale;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Ready-made settings for both metabolism types, chosen in the metabolism window. The wet and mess rows are
 * {enabled (0/1), control, interval, controlDecay, intervalDecay, intensity}; the defaults are the ones of
 * {@link MetabolismSettings}. The rows are tuned so that wetting happens about 1.9 times as often as messing:
 * then both values of a diaper (Wet = Messy x 1.75, rounded up) get full at about the same time. Check changes with
 * scripts/SimulateMetabolism.java.
 */
public enum MetabolismPreset {

    /** No diaper needed: the metabolism is off. */
    ADULT("adult", new double[] { 0, 0.6, 350, -0.0010, 0.5, 0.5 }, new double[] { 0, 0.75, 650, -0.0006, 0.5, 0.5 }),
    /** Only wetting. */
    TEEN("teen", new double[] { 1, 0.6, 350, -0.0010, 0.5, 0.5 }, new double[] { 0, 0.75, 650, -0.0006, 0.5, 0.5 }),
    /** Wetting and messing, with the default control. */
    TODDLER("toddler", new double[] { 1, 0.6, 350, -0.0010, 0.5, 0.5 },
        new double[] { 1, 0.75, 650, -0.0006, 0.5, 0.5 }),
    /**
     * Like Toddler, but accidents happen twice as often: half the interval, twice the control decay. The wet interval
     * is
     * 155 instead of 175, because urges and pauses keep their length and wetting would only be 1.8 times as frequent.
     */
    NEWBORN("newborn", new double[] { 1, 0.6, 155, -0.0020, 0.5, 0.5 },
        new double[] { 1, 0.75, 325, -0.0012, 0.5, 0.5 });

    /** Name of settings that match no preset, see {@link #nameOf}. */
    public static final String CUSTOM = "Custom";

    public final String key;
    private final double[][] rows;

    MetabolismPreset(String key, double[] wet, double[] mess) {
        this.key = key;
        this.rows = new double[][] { wet, mess };
    }

    /** type 0 = wet, 1 = mess. */
    public boolean enabled(int type) {
        return rows[type][0] > 0;
    }

    public double control(int type) {
        return rows[type][1];
    }

    public int interval(int type) {
        return (int) rows[type][2];
    }

    public double controlDecay(int type) {
        return rows[type][3];
    }

    public double intervalDecay(int type) {
        return rows[type][4];
    }

    public double intensity(int type) {
        return rows[type][5];
    }

    /** English name for chat and log. */
    public String title() {
        return key.substring(0, 1)
            .toUpperCase(Locale.ROOT) + key.substring(1);
    }

    /** Null if there is no preset with this key. */
    public static MetabolismPreset byKey(String key) {
        for (MetabolismPreset preset : values()) {
            if (preset.key.equalsIgnoreCase(key)) return preset;
        }
        return null;
    }

    /** Title of the preset with these rows, or {@link #CUSTOM}. */
    static String nameOf(double[][] settings) {
        for (MetabolismPreset preset : values()) {
            if (preset.matches(settings)) return preset.title();
        }
        return CUSTOM;
    }

    /** Title of the preset the player has, or {@link #CUSTOM}. */
    public static String nameOf(EntityPlayer player) {
        return nameOf(SettingsNotice.read(player));
    }

    public boolean matches(EntityPlayer player) {
        return matches(SettingsNotice.read(player));
    }

    private boolean matches(double[][] settings) {
        for (int type = 0; type < rows.length; type++) {
            for (int i = 0; i < rows[type].length; i++) {
                if (Math.abs(rows[type][i] - settings[type][i]) > 0.000001) return false;
            }
        }
        return true;
    }

    /** Server side: gives the player the settings of this preset and restarts the state machine. */
    void applyTo(EntityPlayer player) {
        for (MetabolismType type : MetabolismType.values()) {
            int row = type.ordinal();
            MetabolismState state = MetabolismState.load(player, type);
            state.enabled = enabled(row);
            state.control = control(row);
            state.interval = interval(row);
            state.controlDecay = controlDecay(row);
            state.intervalDecay = intervalDecay(row);
            state.intensity = intensity(row);
            state.resetState();
            state.save(player);
        }
    }
}
