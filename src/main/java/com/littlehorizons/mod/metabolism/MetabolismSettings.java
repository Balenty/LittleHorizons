package com.littlehorizons.mod.metabolism;

/**
 * Default values and ranges. Based on the original mod, wet happens a bit more and mess a bit less often than there.
 */
public final class MetabolismSettings {

    public static final int MIN_INTERVAL = 10;
    public static final int MAX_INTERVAL = 3600;

    public final boolean enabled = false;
    public final double control;
    public final int interval;
    public final double controlDecay;
    public final double intervalDecay;
    public final double intensity;

    private MetabolismSettings(double control, int interval, double controlDecay, double intervalDecay,
        double intensity) {
        this.control = control;
        this.interval = interval;
        this.controlDecay = controlDecay;
        this.intervalDecay = intervalDecay;
        this.intensity = intensity;
    }

    private static final MetabolismSettings WET = new MetabolismSettings(0.6, 350, -0.0010, 0.5, 0.5);
    private static final MetabolismSettings MESS = new MetabolismSettings(0.75, 650, -0.0006, 0.5, 0.5);

    public static MetabolismSettings of(MetabolismType type) {
        return type == MetabolismType.Wet ? WET : MESS;
    }
}
