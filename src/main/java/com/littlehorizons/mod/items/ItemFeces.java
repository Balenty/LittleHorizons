package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Feces: what messy diapers turn into when they are washed or recycled. Fluid Extractor: methane. Chemical Reactor
 * (with ash and water): fertilizer. The icon is borrowed from Forestry's Compost when Forestry is installed,
 * otherwise our own simple icon is used.
 */
public class ItemFeces extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon fallbackIcon;

    @SideOnly(Side.CLIENT)
    private static Item compost;
    @SideOnly(Side.CLIENT)
    private static boolean compostChecked;

    public ItemFeces() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".feces");
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.feces"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        fallbackIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":feces");
        itemIcon = fallbackIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        if (!compostChecked) {
            compostChecked = true;
            Object item = Item.itemRegistry.getObject("Forestry:fertilizerBio"); // Compost
            if (item instanceof Item) compost = (Item) item;
        }
        if (compost != null) {
            IIcon icon = compost.getIconFromDamage(0);
            if (icon != null) return icon;
        }
        return fallbackIcon != null ? fallbackIcon : itemIcon;
    }
}
