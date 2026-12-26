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
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Decorative stacked colorful nursery Toy Blocks in 4 color themes. */
public class BlockToyBlocks extends BlockContainer {

    public static final String[] VARIANTS = { "primary", "pastel", "rainbow", "wood" };

    public BlockToyBlocks() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".toy_blocks");
        setHardness(0.5F);
        setStepSound(soundTypeWood);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.65F, 0.9F);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityToyBlocks();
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
    public int damageDropped(int meta) {
        return Math.floorMod(meta, VARIANTS.length);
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
        if (te instanceof TileEntityToyBlocks) {
            ((TileEntityToyBlocks) te).facing = facing;
            te.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityToyBlocks)) return false;
        if (!world.isRemote) {
            TileEntityToyBlocks tb = (TileEntityToyBlocks) te;
            tb.facing = (tb.facing + 1) & 3;
            tb.markDirty();
            world.markBlockForUpdate(x, y, z);
            world.playSoundEffect(x + 0.5, y + 0.3, z + 0.5, "dig.wood", 0.5F, 1.2F);
        }
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (isWrench(player.getHeldItem())) {
            return rotateBlock(world, x, y, z, ForgeDirection.UP);
        }
        return false;
    }

    /** True if {@code stack} is any GregTech or modded Wrench (OreDict or name check, soft dependency). */
    public static boolean isWrench(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        int wrenchId = OreDictionary.getOreID("craftingToolWrench");
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == wrenchId) return true;
        }
        String name = stack.getUnlocalizedName();
        if (name != null && name.toLowerCase()
            .contains("wrench")) return true;
        return stack.getItem()
            .getClass()
            .getName()
            .toLowerCase()
            .contains("wrench");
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
        for (int i = 0; i < VARIANTS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
