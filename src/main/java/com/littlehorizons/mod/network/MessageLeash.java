package com.littlehorizons.mod.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> client: a player is held on a Toddler Leash by another one (holder -1 = leash taken off). */
public class MessageLeash implements IMessage {

    private int leashedId;
    private int holderId;

    public MessageLeash() {}

    public MessageLeash(int leashedId, int holderId) {
        this.leashedId = leashedId;
        this.holderId = holderId;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(leashedId);
        buf.writeInt(holderId);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        leashedId = buf.readInt();
        holderId = buf.readInt();
    }

    public static class Handler implements IMessageHandler<MessageLeash, IMessage> {

        @Override
        public IMessage onMessage(MessageLeash message, MessageContext ctx) {
            LeashClient.set(message.leashedId, message.holderId);
            return null;
        }
    }
}
