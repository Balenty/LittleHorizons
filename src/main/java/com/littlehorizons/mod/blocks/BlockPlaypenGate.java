package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Gate for the {@link BlockPlaypenRail}. A right-click opens and closes it from both sides, there is no latch.
 * Closed it blocks like a fence. Metadata: bits 0..1 = style, bit 2 = runs along Z instead of X, bit 3 = open. The tile
 * entity remembers the mat underneath, see {@link MatDecor}.
 */
public class BlockPlaypenGate extends Block {

    private static final int ALONG_Z = 4;
    private static final int OPEN = 8;

    public BlockPlaypenGate() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".playpen_gate");
        setHardness(0.8F);
        setStepSound(soundTypeWood);
        setCreativeTab(ItemDiaper.TAB);
    }

    public static boolean isAlongZ(int meta) {
        return (meta & ALONG_Z) != 0;
    }

    public static boolean isOpen(int meta) {
        return (meta & OPEN) != 0;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int direction = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        int meta = stack.getItemDamage() & 3 | ((direction & 1) == 0 ? 0 : ALONG_Z);
        world.setBlockMetadataWithNotify(x, y, z, meta, 3);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        world.setBlockMetadataWithNotify(x, y, z, world.getBlockMetadata(x, y, z) ^ OPEN, 2);
        world.playAuxSFXAtEntity(player, 1003, x, y, z, 0);
        return true;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (isAlongZ(world.getBlockMetadata(x, y, z))) {
            setBlockBounds(0.4F, 0F, 0F, 0.6F, BlockPlaypenRail.HEIGHT, 1F);
        } else {
            setBlockBounds(0F, 0F, 0.4F, 1F, BlockPlaypenRail.HEIGHT, 0.6F);
        }
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0F, 0F, 0.4F, 1F, BlockPlaypenRail.HEIGHT, 0.6F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        if (isOpen(world.getBlockMetadata(x, y, z))) return null;
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB
            .getBoundingBox(x + minX, y, z + minZ, x + maxX, y + BlockPlaypenRail.COLLISION_HEIGHT, z + maxZ);
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TileEntityPlaypen();
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return isOpen(world.getBlockMetadata(x, y, z));
    }

    /** The Playmat or Underpad underneath stays. */
    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        int mat = MatDecor.takeMat(world, x, y, z);
        boolean removed = super.removedByPlayer(world, player, x, y, z, willHarvest);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        int mat = MatDecor.takeMat(world, x, y, z);
        super.onBlockExploded(world, x, y, z, explosion);
        MatDecor.restore(world, x, y, z, mat);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        MatDecor.checkMatSupport(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public int getRenderType() {
        return BlockPlaypenRail.renderId;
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
    public int damageDropped(int meta) {
        return meta & 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return BlockPlaypenRail.COLORS[world.getBlockMetadata(x, y, z) & 3][0]; // particles
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return BlockPlaypenRail.COLORS[meta & 3][0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":white");
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < BlockPlaypenRail.COLORS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
