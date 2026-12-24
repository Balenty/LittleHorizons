package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.undergarment.ToddlerLeash;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Leads another player with a full diaper to the Changing Table, see {@link ToddlerLeash}. */
public class ItemToddlerLeash extends Item {

    public ItemToddlerLeash() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".toddler_leash");
        setTextureName(LittleHorizonsMod.MODID + ":toddler_leash");
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        // The client also sends a normal item use after a click on a player; do not add a second message then.
        if (!world.isRemote && !ToddlerLeash.clickedRecently(player)) {
            Chat.warn(player, "message.littlehorizons.leash.notself");
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        for (int i = 1; i <= 3; i++) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.leash." + i));
        }
    }
}
