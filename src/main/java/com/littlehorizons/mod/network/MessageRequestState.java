package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.littlehorizons.mod.metabolism.ForcedPreset;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> server: "send me my metabolism state". */
public class MessageRequestState implements IMessage {

    /** True when the player opened the Metabolism window, false for the regular HUD update. */
    private boolean window;

    public MessageRequestState() {}

    public MessageRequestState(boolean window) {
        this.window = window;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        window = buf.isReadable() && buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(window);
    }

    public static class Handler implements IMessageHandler<MessageRequestState, IMessage> {

        @Override
        public IMessage onMessage(final MessageRequestState message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            NetworkHandler.runOnServerThread(player, new Runnable() {

                @Override
                public void run() {
                    if (message.window) {
                        Progress.mark(player, Progress.METABOLISM_WINDOW);
                        // Nothing can be changed while a preset is forced, so looking at it counts for the quest.
                        if (ForcedPreset.appliedTo(player) != null) {
                            Progress.mark(player, Progress.METABOLISM_SETTINGS);
                        }
                    }
                    NetworkHandler.sendState(player);
                }
            });
            return null;
        }
    }
}
