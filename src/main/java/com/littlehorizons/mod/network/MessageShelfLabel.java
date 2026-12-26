package com.littlehorizons.mod.network;

import java.nio.charset.StandardCharsets;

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

    private static final int MAX_WIRE_BYTES = 128;

    public int x;
    public int y;
    public int z;
    public boolean canceled;
    public String label = "";

    public MessageShelfLabel() {}

    public MessageShelfLabel(int x, int y, int z, String label) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.label = label == null ? "" : TileEntityDiaperShelf.sanitizeLabel(label);
    }

    public static MessageShelfLabel cancel(int x, int y, int z) {
        MessageShelfLabel m = new MessageShelfLabel(x, y, z, "");
        m.canceled = true;
        return m;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeBoolean(canceled);
        if (!canceled) {
            byte[] bytes = label.getBytes(StandardCharsets.UTF_8);
            int len = Math.min(bytes.length, MAX_WIRE_BYTES);
            ByteBufUtils.writeVarInt(buf, len, 2);
            buf.writeBytes(bytes, 0, len);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        canceled = buf.readBoolean();
        if (canceled) {
            label = "";
            return;
        }
        int len = ByteBufUtils.readVarInt(buf, 2);
        if (len <= 0 || len > buf.readableBytes() || len > MAX_WIRE_BYTES) {
            label = "";
            if (len > 0) buf.skipBytes(Math.min(len, buf.readableBytes()));
            return;
        }
        byte[] bytes = new byte[len];
        buf.readBytes(bytes);
        label = new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * Runs on the server thread; only players who opened the label box of this shelf and stand next to it may rename
     * it.
     */
    private static void apply(EntityPlayerMP player, MessageShelfLabel m) {
        if (m.canceled) {
            BlockDiaperShelf.cancelLabel(player, m.x, m.y, m.z);
            return;
        }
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
