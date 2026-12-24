package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Low slatted rail around a play area, in the four Crib styles (metadata bits 0..1). Connects and blocks like a fence:
 * it looks 15/16 high, but nobody can jump over it. Metadata bit 2 = shares the block with a Playmat or Underpad, see
 * {@link MatDecor}. Only then it has a tile entity, so long fences on the floor cost nothing.
 */
public class BlockPlaypenRail extends Block {

    /** { frame, slats } per style, as on the Crib. */
    public static final int[][] COLORS = { { 0xF5F5F7, 0xE2E4EA }, { 0xC49562, 0xA87A48 }, { 0x8CCCF0, 0x6DB5DE },
        { 0xF5AFC8, 0xE394B2 } };
    public static final float HEIGHT = 0.9375F;
    /** Height of the collision, also of the closed gate: like a vanilla fence. */
    static final double COLLISION_HEIGHT = 1.5D;
    static final int ON_MAT = 4;
    /** Shared with the Playpen Gate, set by the client proxy. */
    public static int renderId = 0;

    public BlockPlaypenRail() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".playpen_rail");
        setHardness(0.8F);
        setStepSound(soundTypeWood);
        setCreativeTab(ItemDiaper.TAB);
    }

    /** Connected sides: +X, -X, +Z, -Z. */
    public static boolean[] connections(IBlockAccess world, int x, int y, int z) {
        return new boolean[] { connects(world, x + 1, y, z, false), connects(world, x - 1, y, z, false),
            connects(world, x, y, z + 1, true), connects(world, x, y, z - 1, true) };
    }

    private static boolean connects(IBlockAccess world, int x, int y, int z, boolean alongZ) {
        Block block = world.getBlock(x, y, z);
        if (block == LHBlocks.PLAYPEN_RAIL) return true;
        if (block == LHBlocks.PLAYPEN_GATE) {
            return BlockPlaypenGate.isAlongZ(world.getBlockMetadata(x, y, z)) == alongZ;
        }
        return block.getMaterial()
            .isOpaque() && block.renderAsNormalBlock()
            && block.getMaterial() != Material.gourd;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        boolean[] c = connections(world, x, y, z);
        setBlockBounds(c[1] ? 0F : 0.44F, 0F, c[3] ? 0F : 0.44F, c[0] ? 1F : 0.56F, HEIGHT, c[2] ? 1F : 0.56F);
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0F, 0F, 0.44F, 1F, HEIGHT, 0.56F);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity collider) {
        boolean[] c = connections(world, x, y, z);
        AxisAlignedBB alongX = AxisAlignedBB
            .getBoundingBox(x + (c[1] ? 0 : 0.44), y, z + 0.44, x + (c[0] ? 1 : 0.56), y + COLLISION_HEIGHT, z + 0.56);
        if (mask.intersectsWith(alongX)) list.add(alongX);
        if (!c[2] && !c[3]) return;
        AxisAlignedBB alongZ = AxisAlignedBB
            .getBoundingBox(x + 0.44, y, z + (c[3] ? 0 : 0.44), x + 0.56, y + COLLISION_HEIGHT, z + (c[2] ? 1 : 0.56));
        if (mask.intersectsWith(alongZ)) list.add(alongZ);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(x + minX, y, z + minZ, x + maxX, y + COLLISION_HEIGHT, z + maxZ);
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return (meta & ON_MAT) != 0;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return hasTileEntity(meta) ? new TileEntityPlaypen() : null;
    }

    /** The Playmat or Underpad underneath stays. */
    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        int mat = MatDecor.matAt(world, x, y, z);
        boolean removed = super.removedByPlayer(world, player, x, y, z, willHarvest);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        int mat = MatDecor.matAt(world, x, y, z);
        super.onBlockExploded(world, x, y, z, explosion);
        MatDecor.restore(world, x, y, z, mat);
    }

    @Override
    public int getRenderType() {
        return renderId;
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
        return COLORS[world.getBlockMetadata(x, y, z) & 3][0]; // particles
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return COLORS[meta & 3][0];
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
        for (int i = 0; i < COLORS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
