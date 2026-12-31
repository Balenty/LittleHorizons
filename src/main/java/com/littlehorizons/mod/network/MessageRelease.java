package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.metabolism.MetabolismType;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> server: the release key or a Let Go button was pressed. The server checks everything. */
public class MessageRelease implements IMessage {

    private boolean mess;

    public MessageRelease() {}

    public MessageRelease(boolean mess) {
        this.mess = mess;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(mess);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        mess = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<MessageRelease, IMessage> {

        @Override
        public IMessage onMessage(final MessageRelease message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            NetworkHandler.runOnServerThread(player, new Runnable() {

                @Override
                public void run() {
                    Metabolism.release(player, message.mess ? MetabolismType.Mess : MetabolismType.Wet);
                    NetworkHandler.sendState(player); // the window shows the result at once
                }
            });
            return null;
        }
    }
}
