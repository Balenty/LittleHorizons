package com.littlehorizons.mod.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side: which players lie on a changing table and which way. The server refreshes this about once per
 * second, entries that were not refreshed for a few seconds are dropped. Plain data, no client classes.
 */
public final class LyingClient {

    private static final long EXPIRE_MS = 3500L;
    private static final Map<Integer, long[]> LYING = new ConcurrentHashMap<Integer, long[]>();

    private LyingClient() {}

    public static void set(int entityId, boolean lying, int facing) {
        if (lying) {
            LYING.put(entityId, new long[] { facing, System.currentTimeMillis() });
        } else {
            LYING.remove(entityId);
        }
    }

    public static void clear() {
        LYING.clear();
    }

    /** Facing 0-3, or -1 if the entity is not lying on a table. */
    public static int facingOf(int entityId) {
        long[] entry = LYING.get(entityId);
        if (entry == null) return -1;
        if (System.currentTimeMillis() - entry[1] > EXPIRE_MS) {
            LYING.remove(entityId);
            return -1;
        }
        return (int) entry[0];
    }
}
