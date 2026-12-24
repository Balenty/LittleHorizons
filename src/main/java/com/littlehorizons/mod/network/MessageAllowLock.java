package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.ToddlerLeash;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> server: whether other players may use Lockable Plastic Pants / the Toddler Leash on the sender. */
public class MessageAllowLock implements IMessage {

    public static final int PANTS = 0;
    public static final int LEASH = 1;

    private int what;
    private boolean allowed;

    public MessageAllowLock() {}

    public MessageAllowLock(int what, boolean allowed) {
        this.what = what;
        this.allowed = allowed;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(what);
        buf.writeBoolean(allowed);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        what = buf.readByte();
        allowed = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<MessageAllowLock, IMessage> {

        @Override
        public IMessage onMessage(final MessageAllowLock message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            NetworkHandler.runOnServerThread(player, new Runnable() {

                @Override
                public void run() {
                    if (message.what == LEASH) {
                        ToddlerLeash.setAllowed(player, message.allowed);
                    } else {
                        LockedPants.setAllowed(player, message.allowed);
                    }
                    NetworkHandler.sendState(player);
                }
            });
            return null;
        }
    }
}
