package com.littlehorizons.mod.blocks;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;

/**
 * Remembers the mat under a Playpen Rail or Playpen Gate, and the sides of a rail that were set with a wrench. A rail
 * on
 * the floor with automatic sides has none, see {@link BlockPlaypenRail}.
 */
public class TileEntityPlaypen extends TileEntityMatDecor {

    /** Sides (bit = index in {@link BlockPlaypenRail#connections}) that always connect. */
    private int forcedOn;
    /** Sides that never connect. */
    private int forcedOff;

    boolean isForcedOn(int side) {
        return (forcedOn & 1 << side) != 0;
    }

    boolean isForcedOff(int side) {
        return (forcedOff & 1 << side) != 0;
    }

    /** Makes the side connect always or never. */
    void force(int side, boolean on) {
        setAutomatic(side);
        if (on) forcedOn |= 1 << side;
        else forcedOff |= 1 << side;
    }

    /** The neighbor decides again. */
    void setAutomatic(int side) {
        forcedOn &= ~(1 << side);
        forcedOff &= ~(1 << side);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (forcedOn != 0) tag.setByte("sidesOn", (byte) forcedOn);
        if (forcedOff != 0) tag.setByte("sidesOff", (byte) forcedOff);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        forcedOn = tag.getByte("sidesOn") & 15;
        forcedOff = tag.getByte("sidesOff") & 15;
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        super.onDataPacket(net, pkt);
        // The sides are part of the chunk mesh, also of the rails next to this one.
        worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }
}
