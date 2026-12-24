package com.littlehorizons.mod.integration;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.items.LHItems;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import squeek.applecore.api.food.FoodValues;

/**
 * Soft AppleCore support for the Baby Bottle and Baby Bowl. AppleCore draws the hunger/saturation preview for every
 * item that
 * implements its {@code IEdible}; the item asks this class for the values a player really gets, so preview and effect
 * always match. Only call {@link #addFoodStats} when {@link #isLoaded()} is true.
 */
public final class AppleCoreIntegration {

    public static final String MODID = "AppleCore";

    private AppleCoreIntegration() {}

    public static boolean isLoaded() {
        return Loader.isModLoaded(MODID);
    }

    /**
     * Hunger Overhaul halves the hunger of every food it does not know. Baby Bottle and Baby Bowl keep their own
     * values, so they are put on Hunger Overhaul's blacklist.
     */
    public static void register() {
        if (!isLoaded() || !Loader.isModLoaded("HungerOverhaul")) return;
        try {
            Object blacklist = Class.forName("iguanaman.hungeroverhaul.food.FoodModifier")
                .getField("blacklist")
                .get(null);
            for (Item item : new Item[] { LHItems.BABY_BOTTLE, LHItems.BABY_BOWL, LHItems.BABY_FOOD }) {
                blacklist.getClass()
                    .getMethod("add", Item.class)
                    .invoke(blacklist, item);
            }
            FMLLog.info("[LittleHorizons] Baby Bottle and Baby Bowl keep their food values with Hunger Overhaul.");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not exclude Baby Bottle and Baby Bowl from Hunger Overhaul: %s", t);
        }
    }

    /**
     * Feeds the player the previewed values. No FoodEaten event is sent on purpose: Spice of Life counts every damage
     * value as a new food, so each fill level of a bottle or bowl would count towards its extra hearts.
     */
    public static void addFoodStats(ItemStack stack, EntityPlayer player) {
        FoodValues values = FoodValues.get(stack, player);
        if (values != null) {
            player.getFoodStats()
                .addStats(values.hunger, values.saturationModifier);
        }
    }
}
