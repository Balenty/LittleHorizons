package com.littlehorizons.mod.metabolism;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Per-player metabolism data for one type (wet or mess). Replaces the original's Forge capability.
 * Stored in the player's persisted NBT, which survives death and relogging in 1.7.10.
 */
public final class MetabolismState {

    private static final String ROOT = "littlehorizons";
    /**
     * Counts the changes of the preset values: 1 = mess slowed down, 2 = wet sped up, 3 = new Newborn. Older data is
     * updated once.
     */
    private static final String REVISION = "rev";
    private static final int CURRENT_REVISION = 3;
    /**
     * Old values per type (wet, mess): {control, interval, controlDecay, revision that replaced them}. The first row is
     * the default / Toddler, all others are Newborn.
     */
    private static final double[][][] OLD_VALUES = {
        { { 0.6, 400, -0.0009, 2 }, { 0.25, 200, -0.0015, 2 }, { 0.25, 200, -0.00165, 3 } },
        { { 0.75, 600, -0.0007, 1 }, { 0.3, 300, -0.0012, 1 }, { 0.3, 300, -0.0010, 3 } } };

    public boolean enabled;
    public double control;
    public int interval;
    public double controlDecay;
    public double intervalDecay;
    public double intensity;

    public Pang pang = Pang.None;
    public double currentInterval;
    public double currentControl;
    public int pangDuration;
    public int tickCount;
    /** Control won back in a play area since the last reset: makes up for the decay. */
    public double controlBonus;

    /** Pressure from eating and drinking: lowers the effective control, fades away over time. */
    public double pressure;
    /** Seconds until the extra urge after a meal starts, 0 = none pending. */
    public int urgeCountdown;

    private final MetabolismType type;

    private MetabolismState(MetabolismType type) {
        this.type = type;
        resetAll();
    }

    /** Back to default settings and a fresh state machine. */
    public void resetAll() {
        MetabolismSettings d = MetabolismSettings.of(type);
        enabled = d.enabled;
        control = d.control;
        interval = d.interval;
        controlDecay = d.controlDecay;
        intervalDecay = d.intervalDecay;
        intensity = d.intensity;
        pressure = 0;
        urgeCountdown = 0;
        resetState();
    }

    /** Fresh state machine, keeping the settings. */
    public void resetState() {
        pang = Pang.None;
        currentInterval = interval;
        currentControl = control;
        pangDuration = 0;
        tickCount = 0;
        controlBonus = 0;
    }

    private static NBTTagCompound root(EntityPlayer player, boolean create) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            if (!create) return null;
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(ROOT, 10)) {
            if (!create) return null;
            persisted.setTag(ROOT, new NBTTagCompound());
        }
        return persisted.getCompoundTag(ROOT);
    }

    public static MetabolismState load(EntityPlayer player, MetabolismType type) {
        MetabolismState s = new MetabolismState(type);
        NBTTagCompound root = root(player, false);
        if (root == null || !root.hasKey(type.key(), 10)) return s;
        NBTTagCompound t = root.getCompoundTag(type.key());
        if (t.hasKey("enabled")) s.enabled = t.getBoolean("enabled");
        if (t.hasKey("control")) s.control = t.getDouble("control");
        if (t.hasKey("interval")) s.interval = t.getInteger("interval");
        if (t.hasKey("controlDecay")) s.controlDecay = t.getDouble("controlDecay");
        if (t.hasKey("intervalDecay")) s.intervalDecay = t.getDouble("intervalDecay");
        if (t.hasKey("intensity")) s.intensity = t.getDouble("intensity");
        s.updateOldPreset(t.getInteger(REVISION));
        s.pang = Pang.from(t.getString("pang"));
        s.currentControl = t.hasKey("currentControl") ? t.getDouble("currentControl") : s.control;
        s.currentInterval = t.hasKey("currentInterval") ? t.getDouble("currentInterval") : s.interval;
        s.pangDuration = t.getInteger("pangDuration");
        s.tickCount = t.getInteger("tickCount");
        s.controlBonus = t.getDouble("controlBonus");
        s.pressure = t.getDouble("pressure");
        s.urgeCountdown = t.getInteger("urgeCountdown");
        return s;
    }

    /** The settings live in the player data. Exact old preset values become the new ones, custom values stay. */
    private void updateOldPreset(int revision) {
        if (intervalDecay != 0.5 || intensity != 0.5) return;
        int row = type.ordinal();
        for (int i = 0; i < OLD_VALUES[row].length; i++) {
            double[] old = OLD_VALUES[row][i];
            if (revision >= (int) old[3] || Math.abs(control - old[0]) > 0.00001
                || interval != (int) old[1]
                || Math.abs(controlDecay - old[2]) > 0.000001) continue;
            MetabolismPreset preset = i == 0 ? MetabolismPreset.TODDLER : MetabolismPreset.NEWBORN;
            control = preset.control(row);
            interval = preset.interval(row);
            controlDecay = preset.controlDecay(row);
            return;
        }
    }

    public void save(EntityPlayer player) {
        NBTTagCompound root = root(player, true);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(REVISION, CURRENT_REVISION);
        t.setBoolean("enabled", enabled);
        t.setDouble("control", control);
        t.setInteger("interval", interval);
        t.setDouble("controlDecay", controlDecay);
        t.setDouble("intervalDecay", intervalDecay);
        t.setDouble("intensity", intensity);
        t.setString("pang", pang.name());
        t.setDouble("currentControl", currentControl);
        t.setDouble("currentInterval", currentInterval);
        t.setInteger("pangDuration", pangDuration);
        t.setInteger("tickCount", tickCount);
        t.setDouble("controlBonus", controlBonus);
        t.setDouble("pressure", pressure);
        t.setInteger("urgeCountdown", urgeCountdown);
        root.setTag(type.key(), t);
    }
}
