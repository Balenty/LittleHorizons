package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The designs of Mittens, Booties, Grippy Socks and Bonnet: Plain White and the first six of {@link OnesieDesign},
 * which
 * also exist as diapers. Item damage = index = circuit number. scripts/GenerateClothes.java draws the icons.
 */
public final class ClothesDesign {

    public static final int COUNT = 7;

    private ClothesDesign() {}

    /** Damage values of unknown designs are shown as Plain White. */
    static int clamp(int index) {
        return index >= 0 && index < COUNT ? index : 0;
    }

    static String displayName(Item item, ItemStack stack) {
        return StatCollector.translateToLocal(item.getUnlocalizedName() + ".name") + " ("
            + StatCollector.translateToLocal("onesie.littlehorizons." + OnesieDesign.key(clamp(stack.getItemDamage())))
            + ")";
    }

    @SideOnly(Side.CLIENT)
    static void addSubItems(Item item, List<ItemStack> list) {
        for (int i = 0; i < COUNT; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @SideOnly(Side.CLIENT)
    static IIcon[] registerIcons(IIconRegister reg, String key) {
        IIcon[] icons = new IIcon[COUNT];
        for (int i = 0; i < COUNT; i++) {
            icons[i] = reg.registerIcon(LittleHorizonsMod.MODID + ":clothes/" + key + "_" + OnesieDesign.key(i));
        }
        return icons;
    }
}
