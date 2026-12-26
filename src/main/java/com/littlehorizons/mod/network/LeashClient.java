package com.littlehorizons.mod.network;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side: who is held on a Toddler Leash by whom, and the current pull on the own player. The server refreshes the
 * pairs twice per second, old entries are dropped. Plain data, no client classes.
 */
public final class LeashClient {

    private static final long EXPIRE_MS = 10000L;
    /** Bridges small gaps between the pull packets, which come once per tick. */
    private static final long PULL_EXPIRE_MS = 150L;

    /** Leashed entity id -> { holder entity id, time }. */
    private static final Map<Integer, long[]> LEASHES = new ConcurrentHashMap<Integer, long[]>();
    private static volatile MessageLeashPull pull;
    private static volatile long pullTime;

    private LeashClient() {}

    public static void set(int leashedId, int holderId) {
        if (holderId >= 0) {
            LEASHES.put(leashedId, new long[] { holderId, System.currentTimeMillis() });
        } else {
            LEASHES.remove(leashedId);
            if (LEASHES.isEmpty()) pull = null;
        }
    }

    public static void clearPullIfUnleashed(int localEntityId) {
        if (!LEASHES.containsKey(localEntityId)) pull = null;
    }

    public static void clear() {
        LEASHES.clear();
        pull = null;
        pullTime = 0L;
    }

    public static boolean isHeldBy(int leashedId, int holderId) {
        long[] entry = LEASHES.get(leashedId);
        return entry != null && entry[0] == holderId && System.currentTimeMillis() - entry[1] <= EXPIRE_MS;
    }

    public static boolean isEmpty() {
        return LEASHES.isEmpty();
    }

    /** Current pairs: leashed entity id -> holder entity id. */
    public static Map<Integer, Integer> pairs() {
        long now = System.currentTimeMillis();
        Map<Integer, Integer> result = new HashMap<Integer, Integer>();
        for (Iterator<Map.Entry<Integer, long[]>> it = LEASHES.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<Integer, long[]> entry = it.next();
            if (now - entry.getValue()[1] > EXPIRE_MS) {
                it.remove();
            } else {
                result.put(entry.getKey(), (int) entry.getValue()[0]);
            }
        }
        return result;
    }

    static void setPull(MessageLeashPull message) {
        pullTime = System.currentTimeMillis();
        pull = message;
    }

    /** The pull to apply in this tick, or null. */
    public static MessageLeashPull currentPull() {
        MessageLeashPull current = pull;
        return current != null && System.currentTimeMillis() - pullTime <= PULL_EXPIRE_MS ? current : null;
    }
}
