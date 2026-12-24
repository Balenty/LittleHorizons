package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Material item with a description from the lang file ({@code tooltip.littlehorizons.<key>}) and its formula below. */
public class ItemPolymer extends Item {

    private final String tooltipKey;
    private final String formula;

    public ItemPolymer(String key, String formula) {
        tooltipKey = "tooltip." + LittleHorizonsMod.MODID + "." + key;
        this.formula = formula;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setTextureName(LittleHorizonsMod.MODID + ":" + key);
        setMaxStackSize(64);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal(tooltipKey));
        tooltip.add(ItemFormula.format(formula));
    }
}
