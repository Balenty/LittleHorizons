package com.littlehorizons.mod.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> client: a player lies down on / gets up from a changing table. */
public class MessageLying implements IMessage {

    public int entityId;
    public boolean lying;
    public int facing;

    public MessageLying() {}

    public MessageLying(int entityId, boolean lying, int facing) {
        this.entityId = entityId;
        this.lying = lying;
        this.facing = facing;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeBoolean(lying);
        buf.writeByte(facing);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        lying = buf.readBoolean();
        facing = buf.readByte();
    }

    public static class Handler implements IMessageHandler<MessageLying, IMessage> {

        @Override
        public IMessage onMessage(MessageLying message, MessageContext ctx) {
            LyingClient.set(message.entityId, message.lying, message.facing);
            return null;
        }
    }
}
