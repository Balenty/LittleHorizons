package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockWall;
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
 * it looks 15/16 high, but nobody can jump over it. A right-click with a wrench switches one side on or off, see
 * {@link #sideAt}. Metadata bit 2 = shares the block with a Playmat or Underpad, see {@link MatDecor}, bit 3 = sides
 * were
 * set with a wrench. Only with one of these bits it has a tile entity, so long fences on the floor cost nothing.
 */
public class BlockPlaypenRail extends Block {

    /** { frame, slats } per style, as on the Crib. */
    public static final int[][] COLORS = { { 0xF5F5F7, 0xE2E4EA }, { 0xC49562, 0xA87A48 }, { 0x8CCCF0, 0x6DB5DE },
        { 0xF5AFC8, 0xE394B2 } };
    public static final float HEIGHT = 0.9375F;
    /** Height of the collision, also of the closed gate: like a vanilla fence. */
    static final double COLLISION_HEIGHT = 1.5D;
    static final int ON_MAT = 4;
    private static final int WRENCHED = 8;
    /** Offsets of the sides: +X, -X, +Z, -Z. A side and its opposite differ in bit 0. */
    private static final int[] SIDE_X = { 1, -1, 0, 0 };
    private static final int[] SIDE_Z = { 0, 0, 1, -1 };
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
        TileEntityPlaypen own = settings(world, x, y, z);
        boolean[] sides = new boolean[4];
        for (int side = 0; side < 4; side++) {
            if (own != null && own.isForcedOn(side)) sides[side] = true;
            else if (own == null || !own.isForcedOff(side)) sides[side] = connectsByItself(world, x, y, z, side);
        }
        return sides;
    }

    /** What the side does without a wrench: like a fence, and like the rail next to it if that one was set. */
    private static boolean connectsByItself(IBlockAccess world, int x, int y, int z, int side) {
        int nx = x + SIDE_X[side];
        int nz = z + SIDE_Z[side];
        boolean alongZ = side >= 2;
        Block block = world.getBlock(nx, y, nz);
        if (block == LHBlocks.PLAYPEN_RAIL) {
            TileEntityPlaypen neighbor = settings(world, nx, y, nz);
            return neighbor == null || !neighbor.isForcedOff(side ^ 1);
        }
        if (block == LHBlocks.PLAYPEN_GATE) {
            return BlockPlaypenGate.isAlongZ(world.getBlockMetadata(nx, y, nz)) == alongZ;
        }
        if (block instanceof BlockFenceGate) return (world.getBlockMetadata(nx, y, nz) & 1) != 0 == alongZ;
        if (block instanceof BlockFence || block instanceof BlockWall) return true;
        return block.getMaterial()
            .isOpaque() && block.renderAsNormalBlock()
            && block.getMaterial() != Material.gourd;
    }

    /** The sides of the rail at this position that were set with a wrench, or null if there are none. */
    private static TileEntityPlaypen settings(IBlockAccess world, int x, int y, int z) {
        if ((world.getBlockMetadata(x, y, z) & WRENCHED) == 0) return null;
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityPlaypen ? (TileEntityPlaypen) te : null;
    }

    /** The side meant by a click: the arm that was hit, or on the post the clicked face. */
    private static int sideAt(int face, float hitX, float hitZ) {
        float dx = hitX - 0.5F;
        float dz = hitZ - 0.5F;
        if (face >= 2 && Math.max(Math.abs(dx), Math.abs(dz)) < 0.15F) {
            return face == 5 ? 0 : face == 4 ? 1 : face == 3 ? 2 : 3;
        }
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? 0 : 1;
        return dz > 0 ? 2 : 3;
    }

    /** Right-click with a wrench: the side connects if it did not, and the other way round. */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int face, float hitX,
        float hitY, float hitZ) {
        if (!BlockToyBlocks.isWrench(player.getHeldItem())) return false;
        if (world.isRemote) return true;
        int side = sideAt(face, hitX, hitZ);
        int nx = x + SIDE_X[side];
        int nz = z + SIDE_Z[side];
        boolean on = !connections(world, x, y, z)[side];
        // A rail next to this one must not keep its own opinion about the shared side.
        TileEntityPlaypen neighbor = world.getBlock(nx, y, nz) == this ? settings(world, nx, y, nz) : null;
        if (neighbor != null) {
            neighbor.setAutomatic(side ^ 1);
            neighbor.markDirty();
            world.markBlockForUpdate(nx, y, nz);
        }
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & WRENCHED) == 0) world.setBlockMetadataWithNotify(x, y, z, meta | WRENCHED, 2);
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPlaypen)) return true;
        TileEntityPlaypen own = (TileEntityPlaypen) te;
        own.setAutomatic(side);
        if (connectsByItself(world, x, y, z, side) != on) own.force(side, on);
        own.markDirty();
        world.markBlockForUpdate(x, y, z);
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "dig.wood", 0.5F, 1.2F);
        return true;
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
        return (meta & (ON_MAT | WRENCHED)) != 0;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return hasTileEntity(meta) ? new TileEntityPlaypen() : null;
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
