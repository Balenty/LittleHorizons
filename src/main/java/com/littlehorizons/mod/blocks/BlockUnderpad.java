package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Absorbent protective pad (Chux / bed pad) placed like a carpet. Absorbs unlimited wet accidents / leaks while
 * standing on it (preventing slippery Urine Puddles) and gradually discolors across metadata stages 0..3.
 */
public class BlockUnderpad extends Block {

    public static final int MAX_STAIN = 3;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockUnderpad() {
        super(Material.carpet);
        setBlockName(LittleHorizonsMod.MODID + ".underpad");
        setHardness(0.2F);
        setResistance(1.0F);
        setStepSound(soundTypeCloth);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
        setCreativeTab(ItemDiaper.TAB);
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
        return Math.max(0, Math.min(MAX_STAIN, meta));
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return y > 0 && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
        }
    }

    /**
     * Server side: absorbs a wet accident/spill indefinitely and discolors up to {@link #MAX_STAIN}. The pad may have
     * decoration or furniture on it.
     */
    public static void absorb(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int stain = MatDecor.stainAt(world, x, y, z);
        if (stain >= 0 && stain < MAX_STAIN) MatDecor.setStain(world, x, y, z, stain + 1);
    }

    /**
     * Server side: a wet accident of somebody who stands or sits at this position (for lying see
     * {@link BlockUrinePuddle}). On furniture with two halves the pad under the other half takes over once the one
     * here is fully stained. Returns false without an Underpad.
     */
    static boolean absorbAt(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == LHBlocks.HIGH_CHAIR_TOP) y--;
        if (absorbFresh(world, x, y, z)) return true;
        if (block instanceof MatFurniture.TwoHalves) {
            int[] other = MatFurniture.otherHalf(world, block, x, y, z);
            if (other != null
                && (absorbFresh(world, other[0], y, other[1]) || MatDecor.stainAt(world, other[0], y, other[1]) >= 0)) {
                return true;
            }
        }
        return MatDecor.stainAt(world, x, y, z) >= 0;
    }

    /** Server side: absorbs only if an Underpad lies here that is not fully stained yet. */
    static boolean absorbFresh(World world, int x, int y, int z) {
        int stain = MatDecor.stainAt(world, x, y, z);
        if (stain < 0 || stain >= MAX_STAIN) return false;
        absorb(world, x, y, z);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[MAX_STAIN + 1];
        for (int i = 0; i <= MAX_STAIN; i++) {
            icons[i] = reg.registerIcon(LittleHorizonsMod.MODID + ":underpad_" + i);
        }
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (icons == null) return blockIcon;
        int idx = Math.max(0, Math.min(MAX_STAIN, meta));
        return icons[idx];
    }
}
