package com.littlehorizons.mod.network;

import net.minecraft.entity.player.EntityPlayer;

import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.metabolism.ForcedPreset;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.metabolism.MetabolismPreset;
import com.littlehorizons.mod.metabolism.MetabolismState;
import com.littlehorizons.mod.metabolism.MetabolismType;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.ToddlerLeash;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> client: settings and live state of both metabolism types plus the worn diaper. Index 0 = wet, 1 = mess. */
public class MessageState implements IMessage {

    public static final int TYPES = 2;

    public boolean[] enabled = new boolean[TYPES];
    public double[] control = new double[TYPES];
    public int[] interval = new int[TYPES];
    public double[] controlDecay = new double[TYPES];
    public double[] intervalDecay = new double[TYPES];
    public double[] intensity = new double[TYPES];
    public int[] pang = new int[TYPES];
    public int[] pangDuration = new int[TYPES];
    public int[] tickCount = new int[TYPES];
    public double[] currentControl = new double[TYPES];
    public double[] currentInterval = new double[TYPES];

    public boolean hasDiaper;
    public boolean plasticDiaper;
    /** Void Diaper: unlimited capacity (maxLiquids / maxSolids are meaningless then). */
    public boolean unlimitedDiaper;
    public int boosterType;
    public int liquids, maxLiquids, solids, maxSolids;
    /** The part of liquids that is only water. */
    public int water;
    public int rashProtectKind;
    public int rashProtectSeconds;
    public int rashStingTicks;
    public int pacifierMeta = -1;
    /** Other players may put Lockable Plastic Pants on this player. */
    public boolean allowLock;
    /** Other players may put this player on the Toddler Leash. */
    public boolean allowLeash;
    /** Ordinal of the preset an operator forced on this player, -1 = none. */
    public int forcedPreset = -1;
    /** Operators may let go at any time, everybody else only during an urge. */
    public boolean releaseAnytime;

    public MessageState() {}

    public static MessageState of(EntityPlayer player) {
        MessageState m = new MessageState();
        MetabolismType[] types = MetabolismType.values();
        for (int i = 0; i < TYPES; i++) {
            MetabolismState s = MetabolismState.load(player, types[i]);
            m.enabled[i] = s.enabled;
            m.control[i] = s.control;
            m.interval[i] = s.interval;
            m.controlDecay[i] = s.controlDecay;
            m.intervalDecay[i] = s.intervalDecay;
            m.intensity[i] = s.intensity;
            m.pang[i] = s.pang.ordinal();
            m.pangDuration[i] = s.pangDuration;
            m.tickCount[i] = s.tickCount;
            m.currentControl[i] = s.currentControl;
            m.currentInterval[i] = s.currentInterval;
        }
        Undergarment u = Undergarment.worn(player);
        m.hasDiaper = u != null;
        if (u != null) {
            m.plasticDiaper = u.type().plastic;
            m.unlimitedDiaper = u.isUnlimited();
            m.boosterType = u.getBoosterType();
            m.liquids = u.getLiquids();
            m.water = u.getWater();
            m.maxLiquids = u.getMaxLiquids();
            m.solids = u.getSolids();
            m.maxSolids = u.getMaxSolids();
        }
        m.rashProtectSeconds = DiaperEffects.getRashProtectionSeconds(player);
        m.rashProtectKind = DiaperEffects.getRashProtectionKind(player);
        m.rashStingTicks = DiaperEffects.getRashStingTicks(player);
        m.pacifierMeta = BaublesIntegration.getWornPacifierMeta(player);
        m.allowLock = LockedPants.isAllowed(player);
        m.allowLeash = ToddlerLeash.isAllowed(player);
        MetabolismPreset forced = ForcedPreset.appliedTo(player);
        m.forcedPreset = forced == null ? -1 : forced.ordinal();
        m.releaseAnytime = Metabolism.canReleaseAnytime(player);
        return m;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        for (int i = 0; i < TYPES; i++) {
            buf.writeBoolean(enabled[i]);
            buf.writeDouble(control[i]);
            buf.writeInt(interval[i]);
            buf.writeDouble(controlDecay[i]);
            buf.writeDouble(intervalDecay[i]);
            buf.writeDouble(intensity[i]);
            buf.writeByte(pang[i]);
            buf.writeInt(pangDuration[i]);
            buf.writeInt(tickCount[i]);
            buf.writeDouble(currentControl[i]);
            buf.writeDouble(currentInterval[i]);
        }
        buf.writeBoolean(hasDiaper);
        buf.writeBoolean(plasticDiaper);
        buf.writeBoolean(unlimitedDiaper);
        buf.writeByte(boosterType);
        buf.writeInt(liquids);
        buf.writeInt(water);
        buf.writeInt(maxLiquids);
        buf.writeInt(solids);
        buf.writeInt(maxSolids);
        buf.writeByte(rashProtectKind);
        buf.writeInt(rashProtectSeconds);
        buf.writeByte(rashStingTicks);
        buf.writeByte(pacifierMeta);
        buf.writeBoolean(allowLock);
        buf.writeBoolean(allowLeash);
        buf.writeByte(forcedPreset);
        buf.writeBoolean(releaseAnytime);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        for (int i = 0; i < TYPES; i++) {
            enabled[i] = buf.readBoolean();
            control[i] = buf.readDouble();
            interval[i] = buf.readInt();
            controlDecay[i] = buf.readDouble();
            intervalDecay[i] = buf.readDouble();
            intensity[i] = buf.readDouble();
            pang[i] = buf.readByte();
            pangDuration[i] = buf.readInt();
            tickCount[i] = buf.readInt();
            currentControl[i] = buf.readDouble();
            currentInterval[i] = buf.readDouble();
        }
        hasDiaper = buf.readBoolean();
        plasticDiaper = buf.readBoolean();
        unlimitedDiaper = buf.readBoolean();
        boosterType = buf.readUnsignedByte();
        liquids = buf.readInt();
        water = buf.readInt();
        maxLiquids = buf.readInt();
        solids = buf.readInt();
        maxSolids = buf.readInt();
        rashProtectKind = buf.readByte();
        rashProtectSeconds = buf.readInt();
        rashStingTicks = buf.readUnsignedByte();
        pacifierMeta = buf.readByte();
        allowLock = buf.readBoolean();
        allowLeash = buf.readBoolean();
        forcedPreset = buf.readByte();
        releaseAnytime = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<MessageState, IMessage> {

        @Override
        public IMessage onMessage(MessageState message, MessageContext ctx) {
            ClientState.latest = message; // just stores it; the window reads it on the client thread
            ClientState.rashStingUntilMs = message.rashStingTicks > 0
                ? System.currentTimeMillis() + message.rashStingTicks * 50L
                : 0L;
            return null;
        }
    }
}
