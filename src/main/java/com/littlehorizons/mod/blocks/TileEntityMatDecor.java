package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Decoration and furniture that can stand on a Playmat or Underpad: Plushie, Toy Blocks, Nightlight, High Chair,
 * Changing Table, Crib, Playpen Rail, Playpen Gate and Diaper Pail. It shares the block with the mat, so the tile
 * entity
 * remembers which mat lies underneath. Everything is synced to the clients.
 */
public abstract class TileEntityMatDecor extends TileEntity {

    /** What lies underneath, see {@link MatDecor}, or -1 for nothing (also for blocks from before this existed). */
    public int mat = -1;

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** Keep the stored mat and block state when metadata changes (e.g. opening a Playpen Gate or wrenching a Rail). */
    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock || !newBlock.hasTileEntity(newMeta);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (mat >= 0) tag.setByte("mat", (byte) (mat + 1));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        mat = Math.min(MatDecor.COUNT, tag.getByte("mat") & 255) - 1;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int before = mat;
        readFromNBT(pkt.func_148857_g());
        // The mat is part of the chunk mesh, which has to be rebuilt.
        if (mat != before) worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }
}
