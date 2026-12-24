package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Simple material item with its molecular formula as tooltip, like GregTech's materials. */
public class ItemFormula extends Item {

    public static final String ACRYLIC_ACID = "C3H4O2";
    public static final String SODIUM_POLYACRYLATE = "C3H3NaO2";
    public static final String WET_SODIUM_POLYACRYLATE = "C3H3NaO2 + H2O";
    public static final String SURFACE_CROSSLINKED_SAP = "(C3H3NaO2)4(C2H4O2)";
    public static final String GRAPHENE_SAP = "(C3H3NaO2)4(C2H4O2)(SO3)C";

    private final String formula;

    public ItemFormula(String key, String formula) {
        this.formula = formula;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setTextureName(LittleHorizonsMod.MODID + ":" + key);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(format(formula));
    }

    /** Digits as subscripts, with GregTech's own glyphs if it is installed. */
    public static String format(String formula) {
        StringBuilder out = new StringBuilder();
        for (char c : formula.toCharArray()) {
            if (c >= '0' && c <= '9') {
                out.append(subscript(c - '0'));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static String subscript(int digit) {
        try {
            return (String) Class.forName("gregtech.api.util.GTUtility")
                .getMethod("toSubscript", long.class)
                .invoke(null, (long) digit);
        } catch (Throwable t) {
            return String.valueOf((char) ('\u2080' + digit));
        }
    }
}
