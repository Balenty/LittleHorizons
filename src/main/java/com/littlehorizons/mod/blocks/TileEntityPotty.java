package com.littlehorizons.mod.blocks;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Color, facing and contents of a Potty. The contents stay in the item when it is picked up. */
public class TileEntityPotty extends TileEntityMatDecor {

    /** How often the Potty can be used before it must be emptied. */
    public static final int CAPACITY = 4;

    private static final String USES = "PottyUses";
    private static final String MESSY = "PottyMessy";
    /** Only there if it differs from the uses. Potties from before this key have none: all their uses were Wet. */
    private static final String WET = "PottyWet";

    public int color;
    public int facing;
    public int uses;
    /** How many of the uses were Wet; only a machine makes Ammonia of them. */
    public int wet;
    /** How many of the uses were Messy; each gives 1 Feces when the Potty is emptied. */
    public int messy;

    public static int usesOf(ItemStack stack) {
        return stack.hasTagCompound() ? clampUses(
            stack.getTagCompound()
                .getInteger(USES))
            : 0;
    }

    public static int wetOf(ItemStack stack) {
        int uses = usesOf(stack);
        return uses > 0 && stack.getTagCompound()
            .hasKey(WET) ? part(
                stack.getTagCompound()
                    .getInteger(WET),
                uses) : uses;
    }

    public static int messyOf(ItemStack stack) {
        return stack.hasTagCompound() ? part(
            stack.getTagCompound()
                .getInteger(MESSY),
            usesOf(stack)) : 0;
    }

    /** False for a renamed Potty and the like; machines must not destroy those. */
    public static boolean hasOnlyPottyData(ItemStack stack) {
        if (!stack.hasTagCompound()) return true;
        for (Object key : stack.getTagCompound()
            .func_150296_c()) {
            if (!USES.equals(key) && !WET.equals(key) && !MESSY.equals(key)) return false;
        }
        return true;
    }

    private static int part(int value, int uses) {
        return Math.max(0, Math.min(uses, value));
    }

    private static int clampUses(int uses) {
        return Math.max(0, Math.min(CAPACITY, uses));
    }

    /** An empty Potty carries no data at all, so it stacks with new ones. */
    public static void setContents(ItemStack stack, int uses, int wet, int messy) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.removeTag(USES);
        tag.removeTag(WET);
        tag.removeTag(MESSY);
        if (uses > 0) tag.setInteger(USES, uses);
        if (wet != uses) tag.setInteger(WET, wet);
        if (messy > 0) tag.setInteger(MESSY, messy);
        stack.setTagCompound(tag.hasNoTags() ? null : tag);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("color", (byte) color);
        tag.setByte("facing", (byte) facing);
        tag.setByte("uses", (byte) uses);
        tag.setByte("wet", (byte) wet);
        tag.setByte("messy", (byte) messy);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        color = tag.getByte("color") & 15;
        facing = tag.getByte("facing") & 3;
        uses = clampUses(tag.getByte("uses"));
        wet = tag.hasKey("wet") ? part(tag.getByte("wet"), uses) : uses;
        messy = part(tag.getByte("messy"), uses);
    }
}
