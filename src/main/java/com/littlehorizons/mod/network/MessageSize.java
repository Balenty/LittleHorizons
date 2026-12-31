package com.littlehorizons.mod.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Server -> client: how big a player is drawn and for how many seconds, see
 * {@link com.littlehorizons.mod.effects.SizeEffect}.
 */
public class MessageSize implements IMessage {

    private int entityId;
    private int size;
    private int seconds;

    public MessageSize() {}

    public MessageSize(int entityId, int size, int seconds) {
        this.entityId = entityId;
        this.size = size;
        this.seconds = seconds;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeByte(size);
        buf.writeInt(seconds);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        size = buf.readByte();
        seconds = buf.readInt();
    }

    public static class Handler implements IMessageHandler<MessageSize, IMessage> {

        @Override
        public IMessage onMessage(MessageSize message, MessageContext ctx) {
            SizeClient.set(message.entityId, message.size, message.seconds);
            return null;
        }
    }
}
