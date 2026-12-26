package com.littlehorizons.mod.blocks;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.table.TableChange;
import com.littlehorizons.mod.table.TableLying;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The changing table. Right-click an empty table while wearing a diaper to lie down on it (no sleeping, no spawn
 * point, no skipping the night). Someone else holding a fresh diaper clicks the table to swap diapers, see
 * {@link TableChange}. Two blocks long like a bed, placed by {@link ItemChangingTable}.
 */
public class BlockChangingTable extends BlockContainer implements MatFurniture.TwoHalves {

    /** Height of the pad in blocks (14 of 16 pixels). */
    public static final double TOP = 14.0 / 16.0;

    /**
     * Direction of the head end for each facing 0-3 (south, west, north, east). The table has two blocks like a bed:
     * the head part (with the pillow) and the foot part one block behind it, opposite to this direction. Metadata:
     * bits 0-1 the facing, bit 2 (value 4) marks the foot part.
     */
    public static final int[] DX = { 0, -1, 0, 1 };
    public static final int[] DZ = { 1, 0, -1, 0 };

    public static boolean isFoot(int meta) {
        return (meta & 4) != 0;
    }

    @Override
    public int headDirection(int meta) {
        return meta & 3;
    }

    @Override
    public boolean isHead(int meta) {
        return !isFoot(meta);
    }

    public BlockChangingTable() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".changing_table");
        setHardness(1.0F);
        setResistance(5.0F);
        setStepSound(soundTypeWood);
        setCreativeTab(ItemDiaper.TAB);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, (float) TOP, 1.0F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityChangingTable();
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
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":changing_table_particle"); // break particles only
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < ItemPacifier.COLOR_KEYS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    /** Drops are handled manually with the stored TileEntity color so the wool color is preserved. */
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

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return MatFurniture.variantAt(world, x, y, z);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(this, 1, MatFurniture.variantAt(world, x, y, z));
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) return false;
        if (world.isRemote) return true;
        // Both parts work the same; the bookkeeping is done at the head part.
        int meta = world.getBlockMetadata(x, y, z);
        if (isFoot(meta)) {
            x += DX[meta & 3];
            z += DZ[meta & 3];
            if (world.getBlock(x, y, z) != this) return true;
        }
        EntityPlayer lying = TableLying.lyingOn(world, x, y, z);
        if (lying == null) {
            if (player.isRiding() || TableLying.isLying(player)) return true; // already seated or lying somewhere else
            if (Undergarment.worn(player) == null) {
                Chat.warn(player, "message.littlehorizons.table.nodiaper");
                return true;
            }
            TableLying.start(player, world, x, y, z, world.getBlockMetadata(x, y, z) & 3);
        } else if (lying == player) {
            TableLying.stop(player, true);
        } else {
            TableChange.tryChange(lying, player);
        }
        return true;
    }
}
