package com.littlehorizons.mod.network;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayerMP;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/**
 * Network layer for the metabolism window. The metabolism runs on the server, so the client asks for the state
 * (MessageRequestState -> MessageState) and sends changed settings back (MessageSetSettings).
 */
public final class NetworkHandler {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE
        .newSimpleChannel(LittleHorizonsMod.MODID);

    /** Packets arrive on a network thread; the work is done on the server thread at the end of the tick. */
    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();
    /** Tasks per player since the last tick. A normal client sends one or two; more than the limit are dropped. */
    private static final Map<UUID, AtomicInteger> COUNTS = new ConcurrentHashMap<UUID, AtomicInteger>();
    private static final int MAX_PER_TICK = 20;

    private NetworkHandler() {}

    public static void init() {
        CHANNEL.registerMessage(MessageRequestState.Handler.class, MessageRequestState.class, 0, Side.SERVER);
        CHANNEL.registerMessage(MessageSetSettings.Handler.class, MessageSetSettings.class, 1, Side.SERVER);
        CHANNEL.registerMessage(MessageState.Handler.class, MessageState.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(MessageLying.Handler.class, MessageLying.class, 3, Side.CLIENT);
        CHANNEL.registerMessage(MessageShelfLabel.Handler.class, MessageShelfLabel.class, 4, Side.SERVER);
        CHANNEL.registerMessage(MessageAllowLock.Handler.class, MessageAllowLock.class, 5, Side.SERVER);
        CHANNEL.registerMessage(MessageLeash.Handler.class, MessageLeash.class, 6, Side.CLIENT);
        CHANNEL.registerMessage(MessageLeashPull.Handler.class, MessageLeashPull.class, 7, Side.CLIENT);
        CHANNEL.registerMessage(MessageRelease.Handler.class, MessageRelease.class, 8, Side.SERVER);
        CHANNEL.registerMessage(MessageSize.Handler.class, MessageSize.class, 9, Side.CLIENT);
    }

    public static void runOnServerThread(EntityPlayerMP player, Runnable task) {
        UUID id = player.getUniqueID();
        AtomicInteger count = COUNTS.get(id);
        if (count == null) {
            count = new AtomicInteger();
            COUNTS.put(id, count); // the packets of one player all come in on the same thread
        }
        if (count.incrementAndGet() <= MAX_PER_TICK) TASKS.add(task);
    }

    /** The server has stopped. */
    public static void clear() {
        TASKS.clear();
        COUNTS.clear();
    }

    /** Called from the server tick event. */
    public static void drain() {
        COUNTS.clear();
        Runnable task;
        while ((task = TASKS.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException e) {
                // One bad packet must not take the server down.
                FMLLog.getLogger()
                    .error("[LittleHorizons] a packet could not be handled", e);
            }
        }
    }

    public static void sendState(EntityPlayerMP player) {
        CHANNEL.sendTo(MessageState.of(player), player);
    }
}
