package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Reusable ItemBlock for multi-variant nursery blocks (Baby Mobile, Plushie, Nightlight, Playmat, Toy Blocks). */
public class ItemVariantBlock extends ItemBlock {

    private final String[] variants;
    private final String variantPrefix;

    public ItemVariantBlock(Block block, String[] variants, String variantPrefix) {
        super(block);
        this.variants = variants;
        this.variantPrefix = variantPrefix;
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return Math.max(0, Math.min(variants.length - 1, damage));
    }

    /** Decoration, the High Chair and the playpen can be put on a Playmat or Underpad, both then share the block. */
    private boolean isForMat(World world, int x, int y, int z) {
        return MatDecor.isFreeMat(world, x, y, z)
            && (field_150939_a == LHBlocks.PLUSHIE || field_150939_a == LHBlocks.TOY_BLOCKS
                || field_150939_a == LHBlocks.NIGHTLIGHT
                || field_150939_a == LHBlocks.HIGH_CHAIR
                || field_150939_a == LHBlocks.POTTY
                || field_150939_a == LHBlocks.PLAYPEN_RAIL
                || field_150939_a == LHBlocks.PLAYPEN_GATE);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (isForMat(world, x, y, z)) {
            return MatDecor.place(this, field_150939_a, stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }

    /** Client check before the click is sent. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return isForMat(world, x, y, z) || super.func_150936_a(world, x, y, z, side, player, stack);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int meta = getMetadata(stack.getItemDamage());
        String base = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        String var = StatCollector.translateToLocal(variantPrefix + variants[meta]);
        return base + " (" + var + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < variants.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }
}
