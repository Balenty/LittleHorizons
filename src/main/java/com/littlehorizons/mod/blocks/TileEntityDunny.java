package com.littlehorizons.mod.blocks;

import net.minecraft.tileentity.TileEntity;

import com.littlehorizons.mod.LHSounds;

/** Lets the block be drawn by a TileEntitySpecialRenderer (custom model) and paces the flush sound. Saves nothing. */
public class TileEntityDunny extends TileEntity {

    /** Length of the flush sound at its lowest pitch, in ticks. */
    private static final int FLUSH_TICKS = 60;

    /** Playback volume of the flush sound. Below 1 only the loudness changes, not the range. */
    private static final float FLUSH_VOLUME = 0.35F;

    private long nextFlush;

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** Server side: plays the flush for everyone nearby, unless the last one is still running (held right-click). */
    public void flush() {
        long now = worldObj.getTotalWorldTime();
        // The second check covers a world time that was set back.
        if (now < nextFlush && nextFlush - now <= FLUSH_TICKS) return;
        nextFlush = now + FLUSH_TICKS;
        float pitch = 0.95F + worldObj.rand.nextFloat() * 0.1F;
        worldObj
            .playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, LHSounds.DUNNY_FLUSH, FLUSH_VOLUME, pitch);
    }
}
