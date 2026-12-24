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

import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Places the two parts of the changing table like a bed: the head part where you click (on the top of a block), the
 * foot part one block towards you. Both spots must be free (a Playmat or Underpad may lie there) and have solid ground
 * below. Item
 * damage 0..15 encodes the
 * wool color.
 */
public class ItemChangingTable extends ItemBlock {

    private final Block table;

    public ItemChangingTable(Block block) {
        super(block);
        this.table = block;
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return damage & 15;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int meta = stack.getItemDamage() & 15;
        String base = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        String color = StatCollector.translateToLocal("color.littlehorizons." + ItemPacifier.COLOR_KEYS[meta]);
        return base + " (" + color + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < ItemPacifier.COLOR_KEYS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        int facing = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        return MatFurniture.place(table, stack, player, world, x, y, z, side, facing + 2 & 3, facing, facing | 4, 0.8F);
    }

    /** Client check before the click is sent. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return MatDecor.isFreeMat(world, x, y, z) || super.func_150936_a(world, x, y, z, side, player, stack);
    }
}
