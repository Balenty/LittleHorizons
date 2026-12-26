package com.littlehorizons.mod.network;

/** Last state received from the server. Plain data, so it is safe to load on a dedicated server, too. */
public final class ClientState {

    public static volatile MessageState latest;
    /** Client wall-clock end timestamp (ms) of an active diaper-rash sting animation in the HUD. */
    public static volatile long rashStingUntilMs;

    private ClientState() {}

    public static void clear() {
        latest = null;
        rashStingUntilMs = 0L;
    }
}
