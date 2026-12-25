package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Diaper Pail can also be put on a Playmat or Underpad, both then share the block. */
public class ItemDiaperPail extends ItemBlock {

    public ItemDiaperPail(Block block) {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (MatDecor.isFreeMat(world, x, y, z)) {
            return MatDecor.place(this, field_150939_a, stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }

    /** Client check before the click is sent. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return MatDecor.isFreeMat(world, x, y, z) || super.func_150936_a(world, x, y, z, side, player, stack);
    }
}
