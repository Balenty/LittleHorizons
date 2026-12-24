package com.littlehorizons.mod.undergarment;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.items.ItemDiaper;

/** The item a quest asks for when any printed cloth (or plastic) diaper will do: every design, type and booster. */
public final class PrintedDiaper {

    private static final String TAG = "littlehorizonsAnyPrinted";

    private PrintedDiaper() {}

    /** A printed diaper as icon, with a name that says what counts. */
    public static ItemStack any(boolean plastic) {
        ItemStack stack = Undergarment.createClean(
            plastic ? DiaperType.PLASTIC : DiaperType.CLOTH,
            DiaperDesign.byId(plastic ? "diaper_peekabudragon" : "diaper_petals"));
        NBTTagCompound tag = stack.getTagCompound();
        tag.setBoolean(TAG, true);
        stack.setStackDisplayName(
            StatCollector.translateToLocal("quest.littlehorizons.printed_" + (plastic ? "plastic" : "cloth")));
        return stack;
    }

    public static boolean isAny(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemDiaper
            && stack.hasTagCompound()
            && stack.getTagCompound()
                .getBoolean(TAG);
    }

    /** Whether {@code stack} is one of the diapers that {@code any} stands for. */
    public static boolean matches(ItemStack any, ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemDiaper
            && Undergarment.typeOf(stack).plastic == Undergarment.typeOf(any).plastic
            && Undergarment.designOf(stack)
                .index() > 0;
    }
}
