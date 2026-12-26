package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/**
 * Placing and removing the furniture that is two blocks long (Changing Table and Crib). Each half can stand on the
 * ground or share its block with a Playmat or Underpad, which comes back when the furniture is gone.
 */
public final class MatFurniture {

    /** Block with a head and a foot half. Directions 0-3 are south, west, north, east. */
    public interface TwoHalves {

        /** Direction from the foot to the head half. */
        int headDirection(int meta);

        boolean isHead(int meta);
    }

    private static final int[] DX = BlockChangingTable.DX;
    private static final int[] DZ = BlockChangingTable.DZ;

    private MatFurniture() {}

    /** Color or style of the furniture at this position. */
    static int variantAt(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityMatFurniture ? ((TileEntityMatFurniture) te).getVariant() : 0;
    }

    /**
     * Server side: places both halves, or nothing at all if one of them has no room.
     *
     * @param step direction 0-3 from the clicked half to the other one
     */
    static boolean place(Block block, ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        int step, int clickedMeta, int otherMeta, float pitch) {
        Block clicked = world.getBlock(x, y, z);
        if (!MatDecor.isFreeMat(world, x, y, z) && !clicked.isReplaceable(world, x, y, z)) {
            if (side != 1) return false; // only on top of a block, like a bed
            y++;
        }
        int ox = x + DX[step];
        int oz = z + DZ[step];
        if (stack.stackSize <= 0 || !player.canPlayerEdit(x, y, z, side, stack)
            || !player.canPlayerEdit(ox, y, oz, side, stack)) return false;
        if (!hasRoom(world, x, y, z) || !hasRoom(world, ox, y, oz)) return false;

        int mat = MatDecor.freeMat(world, x, y, z);
        int otherMat = MatDecor.freeMat(world, ox, y, oz);
        AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, x, y, z);
        if (box != null && !world.checkNoEntityCollision(box)) return false;
        AxisAlignedBB otherBox = block.getCollisionBoundingBoxFromPool(world, ox, y, oz);
        if (otherBox != null && !world.checkNoEntityCollision(otherBox)) return false;
        if (!world.setBlock(x, y, z, block, clickedMeta, 3)) return false;
        if (!world.setBlock(ox, y, oz, block, otherMeta, 3)) {
            clear(world, x, y, z, mat, 3);
            return false;
        }
        int variant = stack.getItemDamage();
        init(world, x, y, z, variant, mat);
        init(world, ox, y, oz, variant, otherMat);
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "dig.wood", 1.0F, pitch);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    private static boolean hasRoom(World world, int x, int y, int z) {
        if (y < 1 || y >= world.getHeight()) return false;
        Block block = world.getBlock(x, y, z);
        return (MatDecor.isFreeMat(world, x, y, z) || block.isReplaceable(world, x, y, z))
            && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    private static void init(World world, int x, int y, int z, int variant, int mat) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityMatFurniture)) return;
        ((TileEntityMatFurniture) te).setVariant(variant);
        ((TileEntityMatFurniture) te).mat = mat;
        te.markDirty();
        world.markBlockForUpdate(x, y, z);
    }

    /** Leaves the mat, or air without one. */
    private static boolean clear(World world, int x, int y, int z, int mat, int flags) {
        return mat >= 0 ? MatDecor.lay(world, x, y, z, mat, flags) : world.setBlock(x, y, z, Blocks.air, 0, flags);
    }

    /** Position {x, z} of the other half, or null if it is gone. */
    static int[] otherHalf(World world, Block block, int x, int y, int z) {
        TwoHalves halves = (TwoHalves) block;
        int meta = world.getBlockMetadata(x, y, z);
        int dir = halves.headDirection(meta);
        int sign = halves.isHead(meta) ? -1 : 1;
        int ox = x + sign * DX[dir];
        int oz = z + sign * DZ[dir];
        if (world.getBlock(ox, y, oz) != block) return null;
        int other = world.getBlockMetadata(ox, y, oz);
        return halves.headDirection(other) == dir && halves.isHead(other) != halves.isHead(meta) ? new int[] { ox, oz }
            : null;
    }

    /** Position {x, z} of the foot half and then of the head half, or null without complete furniture here. */
    static int[][] footAndHead(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (!(block instanceof TwoHalves)) return null;
        int[] here = { x, z };
        int[] other = otherHalf(world, block, x, y, z);
        if (other == null) return null;
        return ((TwoHalves) block).isHead(world.getBlockMetadata(x, y, z)) ? new int[][] { other, here }
            : new int[][] { here, other };
    }

    /** Removes the furniture on purpose. The client only predicts the half that was hit, the server sends the rest. */
    static boolean remove(World world, Block block, int x, int y, int z, boolean drop) {
        int mat = MatDecor.takeMat(world, x, y, z);
        if (world.isRemote) return clear(world, x, y, z, mat, 3);
        int variant = variantAt(world, x, y, z);
        int[] other = otherHalf(world, block, x, y, z);
        // Both halves go before any neighbor hears about it.
        boolean removed;
        if (other != null) {
            int otherMat = MatDecor.takeMat(world, other[0], y, other[1]);
            removed = clear(world, x, y, z, mat, 2);
            clear(world, other[0], y, other[1], otherMat, 2);
            world.notifyBlocksOfNeighborChange(other[0], y, other[1], block);
            world.notifyBlocksOfNeighborChange(x, y, z, block);
        } else {
            removed = clear(world, x, y, z, mat, 3);
        }
        if (removed && drop) drop(world, block, x, y, z, variant);
        return removed;
    }

    /**
     * An explosion removes its blocks one by one in any order. Only this half goes here, so that the explosion does not
     * hit the mat that the other half leaves behind; if it misses the other half, that one follows a tick later.
     */
    static void explode(World world, Block block, int x, int y, int z) {
        int mat = MatDecor.takeMat(world, x, y, z);
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            boolean dropped = te instanceof TileEntityMatFurniture && ((TileEntityMatFurniture) te).itemDropped;
            int[] other = otherHalf(world, block, x, y, z);
            if (other != null) {
                TileEntity otherTe = world.getTileEntity(other[0], y, other[1]);
                if (otherTe instanceof TileEntityMatFurniture) ((TileEntityMatFurniture) otherTe).itemDropped = true;
            }
            if (!dropped) drop(world, block, x, y, z, variantAt(world, x, y, z));
        }
        clear(world, x, y, z, mat, 3);
    }

    /** A half without the other one goes a tick later, see {@link #explode}. */
    static void onNeighborChange(World world, Block block, int x, int y, int z) {
        MatDecor.checkMatSupport(world, x, y, z);
        if (!world.isRemote && otherHalf(world, block, x, y, z) == null) {
            world.scheduleBlockUpdate(x, y, z, block, 1);
        }
    }

    static void onTick(World world, Block block, int x, int y, int z) {
        if (world.isRemote || otherHalf(world, block, x, y, z) != null) return;
        TileEntity te = world.getTileEntity(x, y, z);
        remove(
            world,
            block,
            x,
            y,
            z,
            !(te instanceof TileEntityMatFurniture && ((TileEntityMatFurniture) te).itemDropped));
    }

    private static void drop(World world, Block block, int x, int y, int z, int variant) {
        if (world.isRemote || !world.getGameRules()
            .getGameRuleBooleanValue("doTileDrops")) return;
        float spread = 0.7F;
        EntityItem item = new EntityItem(
            world,
            x + world.rand.nextFloat() * spread + (1.0F - spread) * 0.5D,
            y + world.rand.nextFloat() * spread + (1.0F - spread) * 0.5D,
            z + world.rand.nextFloat() * spread + (1.0F - spread) * 0.5D,
            new ItemStack(block, 1, variant));
        item.delayBeforeCanPickup = 10;
        world.spawnEntityInWorld(item);
    }
}
