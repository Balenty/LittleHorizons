package com.littlehorizons.mod.blocks;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.table.HighChair;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * High Chair in the four Crib styles. Metadata: bits 0..1 = style, bits 2..3 = facing (the tray side, towards the
 * player who placed it). The upper half is a {@link BlockHighChairTop}. All clicks are handled in {@link HighChair}.
 * It can share its block with a Playmat, see {@link MatDecor}.
 */
public class BlockHighChair extends BlockContainer {

    /** Horizontal direction the tray points to for each facing. */
    public static final int[] DX = { 0, -1, 0, 1 };
    public static final int[] DZ = { 1, 0, -1, 0 };

    public BlockHighChair() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".high_chair");
        setHardness(0.8F);
        setStepSound(soundTypeWood);
        setBlockBounds(0.03F, 0.0F, 0.03F, 0.97F, 1.0F, 0.97F);
        setCreativeTab(ItemDiaper.TAB);
    }

    public static int styleOf(int meta) {
        return meta & 3;
    }

    public static int facingOf(int meta) {
        return meta >> 2 & 3;
    }

    /** Player yaw that looks over the tray. */
    public static float yawOf(int facing) {
        return 90.0F * (facing & 3);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityHighChair();
    }

    /** The world renderer only draws the Playmat underneath; the TileEntitySpecialRenderer draws the model. */
    @Override
    public int getRenderType() {
        return MatDecor.renderId;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && hasRoomAbove(world, x, y, z);
    }

    /** True if the upper half fits. */
    static boolean hasRoomAbove(World world, int x, int y, int z) {
        return y < world.getHeight() - 1 && world.getBlock(x, y + 1, z)
            .isReplaceable(world, x, y + 1, z);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 2.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, stack.getItemDamage() & 3 | facing << 2, 2);
        world.setBlock(x, y + 1, z, LHBlocks.HIGH_CHAIR_TOP, facing, 3);
    }

    /**
     * Without the upper half the chair goes a tick later: an explosion that hits the upper half first must not hit the
     * mat that the chair leaves behind.
     */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        MatDecor.checkMatSupport(world, x, y, z);
        if (!world.isRemote && world.getBlock(x, y + 1, z) != LHBlocks.HIGH_CHAIR_TOP) {
            world.scheduleBlockUpdate(x, y, z, this, 1);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || world.getBlock(x, y + 1, z) == LHBlocks.HIGH_CHAIR_TOP) return;
        dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
        remove(world, x, y, z);
    }

    /** Removes the chair without dropping it (the tray is emptied in any case). The Playmat underneath stays. */
    static boolean remove(World world, int x, int y, int z) {
        int mat = MatDecor.takeMat(world, x, y, z);
        boolean removed = world.setBlockToAir(x, y, z);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return remove(world, x, y, z);
    }

    /** The item always drops, see {@link #onBlockExploded}. */
    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
        remove(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityHighChair && !world.isRemote) {
            for (int i = 0; i < TileEntityHighChair.PLACES; i++) {
                ItemStack stack = ((TileEntityHighChair) te).get(i);
                if (stack != null) {
                    world.spawnEntityInWorld(
                        new net.minecraft.entity.item.EntityItem(world, x + 0.5D, y + 0.9D, z + 0.5D, stack.copy()));
                }
            }
        }
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
        if (world.getBlock(x, y + 1, z) == LHBlocks.HIGH_CHAIR_TOP) world.setBlockToAir(x, y + 1, z);
    }

    @Override
    public int damageDropped(int meta) {
        return styleOf(meta);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return styleOf(world.getBlockMetadata(x, y, z));
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return HighChair.onClicked(world, x, y, z, player);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("planks_oak");
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < BlockCrib.VARIANTS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
