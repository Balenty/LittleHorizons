package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Decoration and furniture standing on Playmats and Underpads, see {@link TileEntityMatDecor}. What lies underneath is
 * one
 * number, called mat: 0..3 are the Playmats, {@link #UNDERPAD}..{@link #COUNT} - 1 the stain levels of an Underpad, and
 * -1 is nothing.
 */
public final class MatDecor {

    /** Render id of the decoration blocks: draws the mat underneath (set by the client proxy, -1 = nothing). */
    public static int renderId = -1;

    /** The clean Underpad; the stain levels follow. */
    public static final int UNDERPAD = BlockPlaymat.VARIANTS.length;
    public static final int COUNT = UNDERPAD + BlockUnderpad.MAX_STAIN + 1;

    private MatDecor() {}

    /** The mat under the decoration at this position, or -1. */
    public static int matAt(IBlockAccess world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityMatDecor ? ((TileEntityMatDecor) te).mat : -1;
    }

    /** True if a Playmat (not an Underpad) lies here, with or without decoration on it. */
    public static boolean isMat(IBlockAccess world, int x, int y, int z) {
        if (world.getBlock(x, y, z) == LHBlocks.PLAYMAT) return true;
        int mat = matAt(world, x, y, z);
        return mat >= 0 && mat < UNDERPAD;
    }

    /** Stain level of the Underpad lying here, with or without something on it, or -1 without an Underpad. */
    public static int stainAt(IBlockAccess world, int x, int y, int z) {
        if (world.getBlock(x, y, z) == LHBlocks.UNDERPAD) {
            return Math.min(BlockUnderpad.MAX_STAIN, world.getBlockMetadata(x, y, z));
        }
        return Math.max(-1, matAt(world, x, y, z) - UNDERPAD);
    }

    /** Changes the stain level of the Underpad lying here. */
    static void setStain(World world, int x, int y, int z, int stain) {
        if (world.getBlock(x, y, z) == LHBlocks.UNDERPAD) {
            world.setBlockMetadataWithNotify(x, y, z, stain, 2);
            return;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityMatDecor)) return;
        ((TileEntityMatDecor) te).mat = UNDERPAD + stain;
        te.markDirty();
        world.markBlockForUpdate(x, y, z);
    }

    /** A Playmat or Underpad with nothing on it, where decoration and furniture can be placed. */
    static boolean isFreeMat(IBlockAccess world, int x, int y, int z) {
        return freeMat(world, x, y, z) >= 0;
    }

    /** The mat lying here with nothing on it, or -1. */
    static int freeMat(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == LHBlocks.PLAYMAT) return world.getBlockMetadata(x, y, z) % BlockPlaymat.VARIANTS.length;
        return block == LHBlocks.UNDERPAD ? UNDERPAD + stainAt(world, x, y, z) : -1;
    }

    /** Puts a mat here, replacing what is there. An Underpad without solid ground becomes an item. */
    static boolean lay(World world, int x, int y, int z, int mat, int flags) {
        if (mat < UNDERPAD) return world.setBlock(x, y, z, LHBlocks.PLAYMAT, mat, flags);
        int stain = mat - UNDERPAD;
        if (LHBlocks.UNDERPAD.canBlockStay(world, x, y, z)) {
            return world.setBlock(x, y, z, LHBlocks.UNDERPAD, stain, flags);
        }
        boolean removed = world.setBlock(x, y, z, Blocks.air, 0, flags);
        if (!world.isRemote) LHBlocks.UNDERPAD.dropBlockAsItem(world, x, y, z, stain, 0);
        return removed;
    }

    /** Puts the mat back after its decoration is gone. */
    public static void restore(World world, int x, int y, int z, int mat) {
        if (mat >= 0 && world.isAirBlock(x, y, z)) lay(world, x, y, z, mat, 3);
    }

    /** Places the decoration into the block of a mat and keeps the mat. */
    static boolean place(ItemBlock item, Block decor, ItemStack stack, EntityPlayer player, World world, int x, int y,
        int z, int side, float hitX, float hitY, float hitZ) {
        if (stack.stackSize <= 0 || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (decor == LHBlocks.HIGH_CHAIR && !BlockHighChair.hasRoomAbove(world, x, y, z)) return false;
        AxisAlignedBB box = decor.getCollisionBoundingBoxFromPool(world, x, y, z);
        if (box != null && !world.checkNoEntityCollision(box)) return false;
        int mat = freeMat(world, x, y, z);
        int meta = item.getMetadata(stack.getItemDamage());
        if (decor == LHBlocks.PLAYPEN_RAIL) meta |= BlockPlaypenRail.ON_MAT;
        if (!item.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, meta)) return false;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityMatDecor) {
            ((TileEntityMatDecor) te).mat = mat;
            te.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
        world.playSoundEffect(
            x + 0.5D,
            y + 0.5D,
            z + 0.5D,
            decor.stepSound.func_150496_b(),
            (decor.stepSound.getVolume() + 1.0F) / 2.0F,
            decor.stepSound.getPitch() * 0.8F);
        stack.stackSize--;
        return true;
    }
}
