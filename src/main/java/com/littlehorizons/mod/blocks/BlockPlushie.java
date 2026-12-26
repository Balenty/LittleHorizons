package com.littlehorizons.mod.blocks;

import java.util.ArrayList;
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
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.PlushieBonus;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Cuddly decorative 3D Plushie in 5 animal variants (Teddy, Wolf, Husky, Tiger, Cat). Right-click to cuddle it for
 * heart particles, a soft sound, and a cozy message.
 */
public class BlockPlushie extends BlockContainer {

    public static final String[] VARIANTS = { "teddy", "wolf", "husky", "tiger", "cat" };

    public BlockPlushie() {
        super(Material.cloth);
        setBlockName(LittleHorizonsMod.MODID + ".plushie");
        setHardness(0.4F);
        setStepSound(soundTypeCloth);
        setBlockBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.68F, 0.8F);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityPlushie();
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
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("wool_colored_white");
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
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 2.5D) & 3;
        int variant = Math.floorMod(stack.getItemDamage(), VARIANTS.length);
        world.setBlockMetadataWithNotify(x, y, z, variant, 2);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityPlushie) {
            TileEntityPlushie p = (TileEntityPlushie) te;
            p.variant = variant;
            p.facing = facing;
            p.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    private static int variantAt(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityPlushie ? Math.floorMod(((TileEntityPlushie) te).variant, VARIANTS.length) : 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int meta) {
        return Math.floorMod(meta, VARIANTS.length);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        TileEntity te = world.getTileEntity(x, y, z);
        int variant = te instanceof TileEntityPlushie ? ((TileEntityPlushie) te).variant : meta;
        return super.getDrops(world, x, y, z, Math.floorMod(variant, VARIANTS.length), fortune);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (willHarvest) return true; // removed in harvestBlock, the drops still need the tile entity
        int mat = MatDecor.takeMat(world, x, y, z);
        boolean removed = super.removedByPlayer(world, player, x, y, z, false);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        super.harvestBlock(world, player, x, y, z, meta);
        if (world.getBlock(x, y, z) != this) return; // already removed by the caller
        int mat = MatDecor.takeMat(world, x, y, z);
        world.setBlockToAir(x, y, z);
        MatDecor.restore(world, x, y, z, mat);
    }

    /** The item always drops, see {@link #onBlockExploded}. */
    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        dropBlockAsItem(world, x, y, z, variantAt(world, x, y, z), 0);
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
    public int getDamageValue(World world, int x, int y, int z) {
        return variantAt(world, x, y, z);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(this, 1, variantAt(world, x, y, z));
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPlushie)) return false;
        if (!world.isRemote) {
            TileEntityPlushie p = (TileEntityPlushie) te;
            p.facing = (p.facing + 1) & 3;
            p.markDirty();
            world.markBlockForUpdate(x, y, z);
            world.playSoundEffect(x + 0.5, y + 0.4, z + 0.5, "step.cloth", 0.5F, 1.2F);
        }
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (BlockToyBlocks.isWrench(player.getHeldItem())) {
            return rotateBlock(world, x, y, z, ForgeDirection.UP);
        }
        int variant = variantAt(world, x, y, z);
        if (world.isRemote) {
            Random rng = world.rand;
            for (int i = 0; i < 5; i++) {
                world.spawnParticle(
                    "heart",
                    x + 0.3 + rng.nextDouble() * 0.4,
                    y + 0.55 + rng.nextDouble() * 0.25,
                    z + 0.3 + rng.nextDouble() * 0.4,
                    0.0D,
                    0.05D,
                    0.0D);
            }
            return true;
        }
        PlushieBonus.rememberCuddle(player, x, y, z);
        world.playSoundEffect(x + 0.5, y + 0.4, z + 0.5, "step.cloth", 0.7F, 1.35F);
        // Translated by the client, in the player's own language.
        IChatComponent name = new ChatComponentTranslation("plushie.littlehorizons." + VARIANTS[variant]);
        Chat.flavor(player, "message.littlehorizons.plushie.cuddle", name);
        Progress.grant(player, LHAchievement.BEST_FRIENDS);
        return true;
    }
}
