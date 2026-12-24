package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Loose Baby Powder (refined from Talc or Flour). Cannot be applied directly; pack 32 into a {@link ItemBabyPowderTin}
 * to use. The icon is borrowed from Botania's White Floral Powder when Botania is installed, otherwise our fallback
 * powder icon is used.
 */
public class ItemBabyPowder extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon fallbackIcon;

    @SideOnly(Side.CLIENT)
    private static Item botaniaDye;
    @SideOnly(Side.CLIENT)
    private static boolean botaniaChecked;

    public ItemBabyPowder() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".baby_powder");
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            Chat.warn(player, "message.littlehorizons.powder.need_tin");
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.baby_powder"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        fallbackIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_powder");
        itemIcon = fallbackIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        if (!botaniaChecked) {
            botaniaChecked = true;
            Object dye = Item.itemRegistry.getObject("Botania:dye"); // meta 0 = White Floral Powder
            if (dye instanceof Item) botaniaDye = (Item) dye;
        }
        if (botaniaDye != null) {
            IIcon icon = botaniaDye.getIconFromDamage(0);
            if (icon != null) return icon;
        }
        return fallbackIcon != null ? fallbackIcon : itemIcon;
    }
}
