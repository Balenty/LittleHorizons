package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> server: new label for a Diaper Shelf, entered in the label screen (sneak + right-click). */
public class MessageShelfLabel implements IMessage {

    public int x;
    public int y;
    public int z;
    public String label = "";

    public MessageShelfLabel() {}

    public MessageShelfLabel(int x, int y, int z, String label) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.label = label == null ? "" : label;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        ByteBufUtils.writeUTF8String(buf, label);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        label = ByteBufUtils.readUTF8String(buf);
    }

    /**
     * Runs on the server thread; only players who opened the label box of this shelf and stand next to it may rename
     * it.
     */
    private static void apply(EntityPlayerMP player, MessageShelfLabel m) {
        if (!BlockDiaperShelf.finishLabel(player, m.x, m.y, m.z)) return;
        if (player.getDistanceSq(m.x + 0.5D, m.y + 0.5D, m.z + 0.5D) > 64.0D) return;
        TileEntity te = player.worldObj.getTileEntity(m.x, m.y, m.z);
        if (te instanceof TileEntityDiaperShelf) {
            ((TileEntityDiaperShelf) te).setLabel(m.label);
        }
    }

    public static class Handler implements IMessageHandler<MessageShelfLabel, IMessage> {

        @Override
        public IMessage onMessage(final MessageShelfLabel message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            NetworkHandler.runOnServerThread(player, new Runnable() {

                @Override
                public void run() {
                    apply(player, message);
                }
            });
            return null;
        }
    }
}
