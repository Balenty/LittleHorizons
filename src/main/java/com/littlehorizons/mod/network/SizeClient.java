package com.littlehorizons.mod.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client side: how big each player is drawn, with a smooth change. Plain data, no client classes. */
public final class SizeClient {

    private static final float SMALL_SCALE = 0.75F;
    private static final float BIG_SCALE = 1.25F;
    private static final float CHANGE_MS = 1000F;

    private static final class Entry {

        final float from;
        final float to;
        final long start;

        Entry(float from, float to, long start) {
            this.from = from;
            this.to = to;
            this.start = start;
        }
    }

    private static final Map<Integer, Entry> SIZES = new ConcurrentHashMap<Integer, Entry>();

    /** Time left, only while a potion works. */
    private static final Map<Integer, Integer> SECONDS = new ConcurrentHashMap<Integer, Integer>();

    private SizeClient() {}

    /** Comes in every second while a potion works, so an unchanged size must not start the change again. */
    public static void set(int entityId, int size, int seconds) {
        if (size == 0) SECONDS.remove(entityId);
        else SECONDS.put(entityId, seconds);
        float to = size < 0 ? SMALL_SCALE : size > 0 ? BIG_SCALE : 1F;
        Entry entry = SIZES.get(entityId);
        if ((entry == null ? 1F : entry.to) == to) return;
        SIZES.put(entityId, new Entry(scaleOf(entityId), to, System.currentTimeMillis()));
    }

    public static void clear() {
        SIZES.clear();
        SECONDS.clear();
    }

    /** 0 = no potion works. */
    public static int secondsOf(int entityId) {
        Integer seconds = SECONDS.get(entityId);
        return seconds == null ? 0 : seconds;
    }

    public static boolean isSmall(int entityId) {
        Entry entry = SIZES.get(entityId);
        return entry != null && entry.to < 1F;
    }

    /** 1 = normal size. */
    public static float scaleOf(int entityId) {
        Entry entry = SIZES.get(entityId);
        if (entry == null) return 1F;
        float t = Math.max(0F, Math.min(1F, (System.currentTimeMillis() - entry.start) / CHANGE_MS));
        return entry.from + (entry.to - entry.from) * t * t * (3F - 2F * t);
    }
}
