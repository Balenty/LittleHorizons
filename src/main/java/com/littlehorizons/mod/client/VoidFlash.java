package com.littlehorizons.mod.client;

import java.util.HashMap;
import java.util.Map;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Void Diaper appearance: it swallows everything, so the HUD and the worn model show it clean. Only right after an
 * accident (the stored wet / messy count went up) it looks wet / messy for {@link #FLASH_MS} ms.
 */
@SideOnly(Side.CLIENT)
public final class VoidFlash {

    public static final long FLASH_MS = 3000L;

    private static final class Track {

        int liquids = -1;
        int solids = -1;
        long wetUntil;
        long messUntil;
    }

    private static final Map<Integer, Track> TRACKS = new HashMap<Integer, Track>();

    private VoidFlash() {}

    /** Entity ids start again in every world. */
    public static void clear() {
        TRACKS.clear();
    }

    /** Returns {wetVisible, messVisible} for that entity's void diaper with these stored counts. */
    public static boolean[] update(int entityId, int liquids, int solids) {
        Track t = TRACKS.get(entityId);
        long now = System.currentTimeMillis();
        if (t == null) {
            t = new Track();
            TRACKS.put(entityId, t);
        } else {
            if (t.liquids >= 0 && liquids > t.liquids) t.wetUntil = now + FLASH_MS;
            if (t.solids >= 0 && solids > t.solids) t.messUntil = now + FLASH_MS;
        }
        t.liquids = liquids;
        t.solids = solids;
        return new boolean[] { now < t.wetUntil, now < t.messUntil };
    }
}
