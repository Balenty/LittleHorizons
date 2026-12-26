package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.littlehorizons.mod.metabolism.ForcedPreset;
import com.littlehorizons.mod.metabolism.MetabolismPreset;
import com.littlehorizons.mod.metabolism.MetabolismSettings;
import com.littlehorizons.mod.metabolism.MetabolismState;
import com.littlehorizons.mod.metabolism.MetabolismType;
import com.littlehorizons.mod.metabolism.SettingsNotice;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> server: new settings for one metabolism type, or a reset to defaults. Values are validated here. */
public class MessageSetSettings implements IMessage {

    public int type; // 0 = wet, 1 = mess
    public boolean reset;
    public boolean enabled;
    public double control;
    public int interval;
    public double controlDecay;
    public double intervalDecay;
    public double intensity;

    public MessageSetSettings() {}

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(type);
        buf.writeBoolean(reset);
        buf.writeBoolean(enabled);
        buf.writeDouble(control);
        buf.writeInt(interval);
        buf.writeDouble(controlDecay);
        buf.writeDouble(intervalDecay);
        buf.writeDouble(intensity);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        type = buf.readByte();
        reset = buf.readBoolean();
        enabled = buf.readBoolean();
        control = buf.readDouble();
        interval = buf.readInt();
        controlDecay = buf.readDouble();
        intervalDecay = buf.readDouble();
        intensity = buf.readDouble();
    }

    private static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    /** Same ranges as the /metabolism command. Runs on the server thread. */
    private static void apply(EntityPlayerMP player, MessageSetSettings m) {
        MetabolismType[] types = MetabolismType.values();
        if (m.type < 0 || m.type >= types.length) return;
        MetabolismPreset forced = ForcedPreset.appliedTo(player);
        if (forced != null) {
            SettingsNotice.rejected(player, forced);
            NetworkHandler.sendState(player);
            return;
        }
        SettingsNotice.beforeChange(player);
        MetabolismState s = MetabolismState.load(player, types[m.type]);
        if (m.reset) {
            s.resetAll();
        } else {
            s.enabled = m.enabled;
            s.control = clamp(m.control, 0.0, 1.0);
            s.interval = (int) clamp(m.interval, MetabolismSettings.MIN_INTERVAL, MetabolismSettings.MAX_INTERVAL);
            s.controlDecay = clamp(m.controlDecay, -0.01, 0.0);
            s.intervalDecay = clamp(m.intervalDecay, 0.0, 1.0);
            s.intensity = clamp(m.intensity, 0.0, 1.0);
            s.resetState(); // restart the state machine with the new settings, like the command
        }
        s.save(player);
        Progress.mark(player, Progress.METABOLISM_SETTINGS);
        NetworkHandler.sendState(player);
    }

    public static class Handler implements IMessageHandler<MessageSetSettings, IMessage> {

        @Override
        public IMessage onMessage(final MessageSetSettings message, MessageContext ctx) {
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
