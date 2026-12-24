package com.littlehorizons.mod.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.integration.AppleCoreIntegration;

import cpw.mods.fml.common.Optional;
import squeek.applecore.api.food.FoodValues;
import squeek.applecore.api.food.IEdible;

/**
 * A container that is emptied sip by sip and then filled again: the Baby Bottle and the Baby Bowl. The damage value
 * counts what has been taken ({@link #MAX_SIPS} = empty, it never breaks), the filling is the string NBT {@code fill}.
 * With AppleCore the hunger bar previews a sip like regular food (soft dependency via {@code @Optional.Interface}).
 */
@Optional.Interface(iface = "squeek.applecore.api.food.IEdible", modid = AppleCoreIntegration.MODID)
public abstract class RefillableMeal extends BabyMeal implements IEdible {

    /** Sips of a full bottle, spoons of a full bowl. */
    public static final int MAX_SIPS = 8;

    private static final String NBT_KEY = "fill";

    RefillableMeal() {
        setMaxStackSize(1);
        setMaxDamage(MAX_SIPS);
        setNoRepair();
        setCreativeTab(ItemDiaper.TAB);
    }

    public static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getItemDamage() >= MAX_SIPS;
    }

    public static int sipsLeft(ItemStack stack) {
        return stack == null ? 0 : Math.max(0, MAX_SIPS - stack.getItemDamage());
    }

    /** The drink or sort of food in it (an enum constant), or null if it is empty. */
    public abstract Object contentOf(ItemStack stack);

    /** Lang key of the filling, or null if it is empty. */
    abstract String contentName(ItemStack stack);

    /** Lang key of the message for somebody who wants to use an empty container. */
    abstract String emptyMessage();

    /** Server side: sound, message and achievements of a sip that has just been taken. */
    abstract void onServed(ItemStack stack, EntityPlayer player, EntityPlayer feeder);

    // ---- filling -----------------------------------------------------------------------------------------------

    static String fillKey(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound()
            .getString(NBT_KEY) : "";
    }

    static ItemStack createFull(Item item, String key) {
        ItemStack stack = new ItemStack(item, 1, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(NBT_KEY, key);
        stack.setTagCompound(tag);
        return stack;
    }

    /** Removes the filling from a container that has just been emptied, so all empty ones are identical. */
    private static void clear(ItemStack stack) {
        if (!stack.hasTagCompound()) return;
        stack.getTagCompound()
            .removeTag(NBT_KEY);
        if (stack.getTagCompound()
            .hasNoTags()) stack.setTagCompound(null);
    }

    // ---- item --------------------------------------------------------------------------------------------------

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String base = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        String content = contentName(stack);
        return content == null ? base : base + " (" + StatCollector.translateToLocal(content) + ")";
    }

    /** AppleCore: values for the hunger preview and the tooltip icons; empty ones are no food. */
    @Override
    @Optional.Method(modid = AppleCoreIntegration.MODID)
    public FoodValues getFoodValues(ItemStack stack) {
        BottleFill fill = effectOf(stack);
        return fill == null || fill.hunger <= 0 ? null : new FoodValues(fill.hunger, fill.saturationModifier());
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (isEmpty(stack)) {
            if (!world.isRemote) Chat.warn(player, emptyMessage());
            return stack;
        }
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        return world.isRemote ? stack : serve(stack, player, null);
    }

    /** The container stays, with one sip less. */
    @Override
    public ItemStack serve(ItemStack stack, EntityPlayer player, EntityPlayer feeder) {
        if (isEmpty(stack)) return stack;
        nourish(stack, player, feeder);
        onServed(stack, player, feeder);
        if (!(feeder != null ? feeder : player).capabilities.isCreativeMode) {
            stack.setItemDamage(Math.min(MAX_SIPS, stack.getItemDamage() + 1));
            if (isEmpty(stack)) clear(stack);
        }
        return stack;
    }
}
