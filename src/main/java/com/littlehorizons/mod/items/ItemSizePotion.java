package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.SizeEffect;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Potion of Shrinking / Potion of Growth, see {@link SizeEffect}. Gives the Glass Bottle back. */
public class ItemSizePotion extends Item {

    private final int size;
    private final String key;

    public ItemSizePotion(String key, int size) {
        this.key = key;
        this.size = size;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setTextureName(LittleHorizonsMod.MODID + ":" + key);
        setMaxStackSize(1);
        if (LHConfig.sizePotions) setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.drink;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) SizeEffect.drink(player, size);
        if (player.capabilities.isCreativeMode) return stack;
        return --stack.stackSize <= 0 ? new ItemStack(Items.glass_bottle) : stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons." + key, LHConfig.sizePotionHours));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.size_potion"));
    }
}
