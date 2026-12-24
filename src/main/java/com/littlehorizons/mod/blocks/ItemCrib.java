package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Places both halves of {@link BlockCrib} using standard {@code BlockBed} metadata (foot = dir, head = dir | 8). */
public class ItemCrib extends ItemBlock {

    private final Block crib;

    public ItemCrib(Block block) {
        super(block);
        this.crib = block;
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return damage & 3;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int meta = stack.getItemDamage() & 3;
        String base = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        String var = StatCollector.translateToLocal("crib.littlehorizons." + BlockCrib.VARIANTS[meta]);
        return base + " (" + var + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < BlockCrib.VARIANTS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        int dir = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        return MatFurniture.place(crib, stack, player, world, x, y, z, side, dir, dir, dir | 8, 0.9F);
    }

    /** Client check before the click is sent. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return MatDecor.isFreeMat(world, x, y, z) || super.func_150936_a(world, x, y, z, side, player, stack);
    }
}
