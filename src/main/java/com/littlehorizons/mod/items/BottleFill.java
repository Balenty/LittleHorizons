package com.littlehorizons.mod.items;

import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;

/**
 * Drinks for the Baby Bottle, stored as string NBT {@code fill}. A bottle that is not empty and has no tag holds
 * {@link #COCOA_MILK}: bottles from before the other drinks existed.
 */
public enum BottleFill {

    MILK("milk", 0xFFFFFF, 1, 0.6F, null, 0),
    SWEET_MILK("sweet_milk", 0xFFF6DC, 1, 0.6F, Potion.regeneration, 5),
    COCOA_MILK("cocoa_milk", 0xA9744F, 2, 0.9F, Potion.moveSpeed, 20),
    BANANA_MILK("banana_milk", 0xFFE873, 2, 0.9F, Potion.digSpeed, 30),
    STRAWBERRY_MILK("strawberry_milk", 0xFF9DB5, 2, 0.9F, Potion.jump, 30),
    HONEY_MILK("honey_milk", 0xF5B83D, 1, 0.6F, Potion.field_76444_x, 30),
    APPLE_JUICE("apple_juice", 0xD9C24A, 1, 0.3F, Potion.moveSpeed, 30),
    ORANGE_JUICE("orange_juice", 0xFF9A1F, 1, 0.3F, Potion.fireResistance, 30),
    GRAPE_JUICE("grape_juice", 0x7B3FA0, 1, 0.3F, Potion.damageBoost, 20),
    CARROT_JUICE("carrot_juice", 0xF0641E, 1, 0.3F, Potion.nightVision, 90),
    TEA("tea", 0xB5651D, 1, 0.3F, Potion.regeneration, 15),
    VEGETABLE_SOUP("vegetable_soup", 0x8FA83A, 2, 0.9F, Potion.resistance, 20),
    COCONUT_MILK("coconut_milk", 0xDDF3EA, 1, 0.6F, Potion.waterBreathing, 60);

    public final String key;
    public final int color;
    /** Hunger points per sip (2 = one icon). */
    public final int hunger;
    /** Saturation points per sip. */
    public final float saturation;
    /** Effect (level I) of each sip, or null for {@link #MILK}, which cures Poison and Hunger instead. */
    public final Potion effect;
    public final int effectSeconds;

    /**
     * Set in LHRecipes.register() when a recipe exists; only then the filling is listed in NEI and the creative tab.
     */
    public boolean craftable;

    BottleFill(String key, int color, int hunger, float saturation, Potion effect, int effectSeconds) {
        this.key = key;
        this.color = color;
        this.hunger = hunger;
        this.saturation = saturation;
        this.effect = effect;
        this.effectSeconds = effectSeconds;
    }

    /** Modifier as Minecraft and AppleCore expect it: saturation = hunger * modifier * 2. */
    public float saturationModifier() {
        return hunger > 0 ? saturation / (hunger * 2F) : 0F;
    }

    /** The drink in the bottle, or null if it is empty. */
    public static BottleFill of(ItemStack stack) {
        if (ItemBabyBottle.isEmpty(stack)) return null;
        String name = RefillableMeal.fillKey(stack);
        for (BottleFill fill : values()) {
            if (fill.key.equals(name)) return fill;
        }
        return COCOA_MILK;
    }

    /** A full bottle of this drink. */
    public ItemStack createFull() {
        return RefillableMeal.createFull(LHItems.BABY_BOTTLE, key);
    }
}
