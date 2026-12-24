package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Hanging rotating Baby Mobile in 4 themes (meta 0..3). When placed above a Changing Table, changing grants Speed I
 * for 15 minutes ("nimble pup") and plays gentle lullaby chimes.
 */
public class BlockBabyMobile extends BlockContainer {

    public static final String[] VARIANTS = { "stars", "clouds", "hearts", "forest" };

    public BlockBabyMobile() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".baby_mobile");
        setHardness(0.5F);
        setStepSound(soundTypeWood);
        setBlockBounds(0.15F, 0.15F, 0.15F, 0.85F, 1.0F, 0.85F);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityBabyMobile();
    }

    @Override
    public int getRenderType() {
        return -1;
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

    /** Right-click starts/stops spinning and the gentle music-box lullaby (bit 2 = paused). */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!world.isRemote) {
            int meta = world.getBlockMetadata(x, y, z);
            int next = meta ^ 4;
            world.setBlockMetadataWithNotify(x, y, z, next, 3);
            if ((next & 4) == 0) {
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "note.harp", 0.35F, 1.0F);
            } else {
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.click", 0.3F, 0.85F);
            }
        }
        return true;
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
