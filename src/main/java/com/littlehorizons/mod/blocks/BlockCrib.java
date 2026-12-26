package com.littlehorizons.mod.blocks;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Functional 2-block nursery Crib in 4 styles (White, Oak, Pastel Blue, Pastel Pink). Extends {@link BlockBed} so
 * sleeping, spawn point setting, and LittleHorizonsMod bedwetting work identically to a vanilla bed, while rendering as
 * a
 * 3D slatted crib via {@link com.littlehorizons.mod.client.render.RenderCrib}.
 */
public class BlockCrib extends BlockBed implements ITileEntityProvider, MatFurniture.TwoHalves {

    public static final String[] VARIANTS = { "white", "oak", "pastel_blue", "pastel_pink" };

    @Override
    public int headDirection(int meta) {
        return getDirection(meta);
    }

    @Override
    public boolean isHead(int meta) {
        return isBlockHeadOfBed(meta);
    }

    public BlockCrib() {
        setBlockName(LittleHorizonsMod.MODID + ".crib");
        setHardness(0.8F);
        setStepSound(soundTypeWood);
        setCreativeTab(ItemDiaper.TAB);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.95F, 1.0F);
        isBlockContainer = true;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCrib();
    }

    /** The world renderer only draws the Playmat underneath. */
    @Override
    public int getRenderType() {
        return MatDecor.renderId;
    }

    @Override
    public boolean isBed(IBlockAccess world, int x, int y, int z, EntityLivingBase player) {
        return true;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.95F, 1.0F);
    }

    @Override
    public net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return net.minecraft.util.AxisAlignedBB.getBoundingBox(x, y, z, x + 1.0D, y + 0.95D, z + 1.0D);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("planks_oak");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < VARIANTS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return MatFurniture.remove(world, this, x, y, z, player == null || !player.capabilities.isCreativeMode);
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        MatFurniture.explode(world, this, x, y, z);
    }

    /** If the other half is gone, this half goes, too. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        MatFurniture.onNeighborChange(world, this, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        MatFurniture.onTick(world, this, x, y, z);
    }

    /** The bed would remove its other half here in Creative; {@link #removedByPlayer} does that and keeps the mats. */
    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta, EntityPlayer player) {}

    /** Pistons cannot crush it, the mat underneath would be lost. */
    @Override
    public int getMobilityFlag() {
        return 2;
    }

    /** Where beds explode, the Playmats are put back before the explosion. */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote
            || world.provider.canRespawnHere() && world.getBiomeGenForCoords(x, z) != BiomeGenBase.hell) {
            return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        }
        MatFurniture.remove(world, this, x, y, z, false);
        world.newExplosion(null, x + 0.5D, y + 0.5D, z + 0.5D, 5.0F, true, true);
        return true;
    }

    /** Vanilla takes a Playmat or Underpad for an obstacle, but they are only as thick as a carpet. */
    @Override
    public ChunkCoordinates getBedSpawnPosition(IBlockAccess access, int x, int y, int z, EntityPlayer player) {
        ChunkCoordinates free = super.getBedSpawnPosition(access, x, y, z, player);
        if (free != null || !(access instanceof World)) return free;
        World world = (World) access;
        int[] toHead = field_149981_a[getDirection(world.getBlockMetadata(x, y, z))];
        for (int half = 0; half <= 1; half++) {
            int cx = x - toHead[0] * half;
            int cz = z - toHead[1] * half;
            for (int px = cx - 1; px <= cx + 1; px++) {
                for (int pz = cz - 1; pz <= cz + 1; pz++) {
                    if (MatDecor.isFreeMat(world, px, y, pz) && World.doesBlockHaveSolidTopSurface(world, px, y - 1, pz)
                        && !world.getBlock(px, y + 1, pz)
                            .getMaterial()
                            .isOpaque()) {
                        return new ChunkCoordinates(px, y, pz);
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
        world.removeTileEntity(x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return MatFurniture.variantAt(world, x, y, z);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(this, 1, MatFurniture.variantAt(world, x, y, z));
    }
}
