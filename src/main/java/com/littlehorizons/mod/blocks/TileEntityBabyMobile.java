package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * TileEntity for {@link BlockBabyMobile}. While running (block meta bit 2 == 0):
 * <ul>
 * <li>Client: advances rotation angle &amp; bob phase smoothly; freezes at the exact angle when paused (no snapping).
 * <li>Server: plays a soft music-box lullaby note sequence while a player is within 8 blocks.
 * </ul>
 */
public class TileEntityBabyMobile extends TileEntity {

    // Soft pentatonic lullaby pitches (Twinkle / music-box feel)
    private static final float[] LULLABY = { 0.75F, 0.75F, 1.12F, 1.12F, 1.26F, 1.26F, 1.12F, 0.0F, 1.00F, 1.00F, 0.94F,
        0.94F, 0.84F, 0.84F, 0.75F, 0.0F };

    /** Client-side smooth animation state (freezes cleanly when paused). */
    public float animTicks;
    public float prevAnimTicks;

    private int tick;
    private int noteIndex;

    @Override
    public boolean canUpdate() {
        return true;
    }

    /** Keep the frozen animation angle when toggling pause/play changes metadata. */
    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) return;
        boolean paused = (getBlockMetadata() & 4) != 0;
        if (worldObj.isRemote) {
            prevAnimTicks = animTicks;
            if (!paused) animTicks += 1.0F;
            return;
        }
        if (paused) return;
        if (++tick % 18 != 0) return;
        if (worldObj.getClosestPlayer(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, 8.0D) == null) return;
        float pitch = LULLABY[noteIndex];
        noteIndex = (noteIndex + 1) % LULLABY.length;
        if (pitch > 0.0F) {
            worldObj.playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, "note.harp", 0.22F, pitch);
        }
    }
}
