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
 * Old intermediate product: designs are now printed directly on the diaper, so this can no longer be made and is hidden
 * in NEI and the creative tab. What players still have can be used up in the Assembler with a diaper, String or Glue
 * and
 * a programmed circuit (which picks the design). The item damage value is the dye (see MotiveColors).
 */
public class ItemMotive extends Item {

    public final boolean plastic;

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    private final String textureName;

    public ItemMotive(boolean plastic) {
        this.plastic = plastic;
        this.textureName = "motive_" + (plastic ? "plastic" : "cloth");
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + textureName);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    public String registryName() {
        return textureName;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        MotiveColors.Dye dye = MotiveColors.dye(stack.getItemDamage());
        return StatCollector.translateToLocal(getUnlocalizedName(stack) + ".name") + " ("
            + (dye != null ? dye.label : "?")
            + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        MotiveColors.Dye dye = MotiveColors.dye(stack.getItemDamage());
        if (dye == null) return;
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.motive.old"));
        tooltip.add(
            StatCollector.translateToLocal(
                plastic ? "tooltip.littlehorizons.motive.plastic" : "tooltip.littlehorizons.motive.cloth"));
        for (MotiveColors.Entry entry : MotiveColors.designsOf(stack.getItemDamage())) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.motive.circuit",
                    entry.circuit,
                    entry.design.displayName));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icon = reg.registerIcon(LittleHorizonsMod.MODID + ":" + textureName);
        itemIcon = icon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        MotiveColors.Dye dye = MotiveColors.dye(stack.getItemDamage());
        return dye != null ? dye.tint : 0xFFFFFF;
    }
}
