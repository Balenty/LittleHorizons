package com.littlehorizons.mod.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> leashed client, every tick while the Toddler Leash is taut: horizontal speed towards the caretaker. */
public class MessageLeashPull implements IMessage {

    public float motionX;
    public float motionZ;
    /** Hop onto a step in the way. */
    public boolean hop;

    public MessageLeashPull() {}

    public MessageLeashPull(float motionX, float motionZ, boolean hop) {
        this.motionX = motionX;
        this.motionZ = motionZ;
        this.hop = hop;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(motionX);
        buf.writeFloat(motionZ);
        buf.writeBoolean(hop);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        motionX = buf.readFloat();
        motionZ = buf.readFloat();
        hop = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<MessageLeashPull, IMessage> {

        @Override
        public IMessage onMessage(MessageLeashPull message, MessageContext ctx) {
            LeashClient.setPull(message); // applied on the client thread, see ClientEvents
            return null;
        }
    }
}
