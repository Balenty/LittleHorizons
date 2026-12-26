package com.littlehorizons.mod.blocks;

import java.util.List;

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
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Cozy nursery Nightlight in 4 shapes (Moon, Star, Cloud, Heart). Meta bits 0..1 = shape (0..3), bit 2 (4) = turned
 * off. Right-click toggles light on/off.
 */
public class BlockNightlight extends BlockContainer {

    public static final String[] VARIANTS = { "moon", "star", "cloud", "heart" };

    public BlockNightlight() {
        super(Material.glass);
        setBlockName(LittleHorizonsMod.MODID + ".nightlight");
        setHardness(0.4F);
        setStepSound(soundTypeGlass);
        setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.55F, 0.75F);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityNightlight();
    }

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
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        return (world.getBlockMetadata(x, y, z) & 4) == 0 ? 12 : 0;
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 3;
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
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 2.5D) & 3;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityNightlight) {
            ((TileEntityNightlight) te).facing = facing;
            te.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityNightlight)) return false;
        if (!world.isRemote) {
            TileEntityNightlight nl = (TileEntityNightlight) te;
            nl.facing = (nl.facing + 1) & 3;
            nl.markDirty();
            world.markBlockForUpdate(x, y, z);
            world.playSoundEffect(x + 0.5, y + 0.3, z + 0.5, "random.click", 0.4F, 1.2F);
        }
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (BlockToyBlocks.isWrench(player.getHeldItem())) {
            return rotateBlock(world, x, y, z, ForgeDirection.UP);
        }
        if (!world.isRemote) {
            int meta = world.getBlockMetadata(x, y, z);
            world.setBlockMetadataWithNotify(x, y, z, meta ^ 4, 3);
            world.playSoundEffect(x + 0.5, y + 0.3, z + 0.5, "random.click", 0.4F, (meta & 4) == 0 ? 0.85F : 1.15F);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("glowstone");
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < VARIANTS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
