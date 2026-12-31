package com.littlehorizons.mod.integration;

import java.util.Collection;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.items.ItemSizePotion;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.items.SizePotionBrewing;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shows how to brew the size potions on NEI's Brewing page. */
@SideOnly(Side.CLIENT)
public final class NEIBrewing {

    private static final String HANDLER = "codechicken.nei.recipe.BrewingRecipeHandler";
    private static final String RECIPE = HANDLER + "$BrewingRecipe";

    private static Object shrinking;
    private static Object growth;

    private NEIBrewing() {}

    /** With these NEI finds the recipes by their ingredients and in the full list. */
    @SuppressWarnings("unchecked")
    public static void register() {
        if (!LHConfig.sizePotions || !Loader.isModLoaded("NotEnoughItems")) return;
        try {
            shrinking = recipe(SizePotionBrewing.REGENERATION_II, LHItems.POTION_SHRINKING);
            growth = recipe(SizePotionBrewing.STRENGTH_II, LHItems.POTION_GROWTH);
            Collection<Object> all = (Collection<Object>) Class.forName(HANDLER)
                .getField("apotions")
                .get(null);
            all.add(shrinking);
            all.add(growth);
        } catch (Exception | LinkageError e) {
            FMLLog.warning("[LittleHorizons] NEI does not show how to brew the size potions: %s", e);
        }
    }

    private static Object recipe(int brewed, Item result) throws Exception {
        return Class.forName(RECIPE)
            .getConstructor(ItemStack.class, ItemStack.class, ItemStack.class)
            .newInstance(new ItemStack(Items.sugar), new ItemStack(Items.potionitem, 1, brewed), new ItemStack(result));
    }

    /** Called by the mixin when NEI looks for ways to make {@code result}. */
    @SuppressWarnings("unchecked")
    public static void addRecipes(Object handler, ItemStack result) {
        if (result == null || !(result.getItem() instanceof ItemSizePotion)) return;
        Object recipe = result.getItem() == LHItems.POTION_SHRINKING ? shrinking : growth;
        if (recipe == null) return;
        try {
            Class<?> type = Class.forName(HANDLER);
            Object page = Class.forName(HANDLER + "$CachedBrewingRecipe")
                .getConstructor(type, Class.forName(RECIPE))
                .newInstance(handler, recipe);
            ((List<Object>) ReflectionHelper
                .findField(Class.forName("codechicken.nei.recipe.TemplateRecipeHandler"), "arecipes")
                .get(handler)).add(page);
        } catch (Exception | LinkageError e) {
            FMLLog.warning("[LittleHorizons] NEI does not show how to brew a size potion: %s", e);
        }
    }
}
