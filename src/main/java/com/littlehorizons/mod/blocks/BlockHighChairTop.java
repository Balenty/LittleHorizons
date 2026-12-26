package com.littlehorizons.mod.blocks;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.table.HighChair;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Invisible upper half of a {@link BlockHighChair} (metadata = facing). It keeps the space free, carries the collision
 * box of the backrest and passes all clicks on. There is no item for it.
 */
public class BlockHighChairTop extends Block {

    private static final double HEIGHT = 0.75D;

    public BlockHighChairTop() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".high_chair");
        setHardness(0.8F);
        setStepSound(soundTypeWood);
        // Below the eyes of the sitting player, so that a look at the tray hits the block from outside.
        setBlockBounds(0.03F, 0.0F, 0.03F, 0.97F, (float) HEIGHT, 0.97F);
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    /** Only the backrest blocks the way. */
    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        int facing = world.getBlockMetadata(x, y, z) & 3;
        int dx = BlockHighChair.DX[facing];
        int dz = BlockHighChair.DZ[facing];
        double x0 = dx > 0 ? 0.03D : dx < 0 ? 0.81D : 0.06D;
        double x1 = dx > 0 ? 0.19D : dx < 0 ? 0.97D : 0.94D;
        double z0 = dz > 0 ? 0.03D : dz < 0 ? 0.81D : 0.06D;
        double z1 = dz > 0 ? 0.19D : dz < 0 ? 0.97D : 0.94D;
        return AxisAlignedBB.getBoundingBox(x + x0, y, z + z0, x + x1, y + HEIGHT, z + z1);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity collider) {
        AxisAlignedBB box = getCollisionBoundingBoxFromPool(world, x, y, z);
        if (mask.intersectsWith(box)) list.add(box);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return HighChair.onClicked(world, x, y - 1, z, player);
    }

    /** Without the lower half this block goes away. The lower half drops the item, see there. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && world.getBlock(x, y - 1, z) != LHBlocks.HIGH_CHAIR) world.setBlockToAir(x, y, z);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (player != null && player.capabilities.isCreativeMode
            && world.getBlock(x, y - 1, z) == LHBlocks.HIGH_CHAIR) {
            // Takes this half along, without a drop.
            return BlockHighChair.remove(world, x, y - 1, z);
        }
        return super.removedByPlayer(world, player, x, y, z, willHarvest);
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(LHBlocks.HIGH_CHAIR);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(LHBlocks.HIGH_CHAIR, 1, BlockHighChair.styleOf(world.getBlockMetadata(x, y - 1, z)));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("planks_oak");
    }
}
