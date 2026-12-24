package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.integration.AppleCoreIntegration;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.table.HighChair;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * What Baby Bottle, Baby Bowl and the old Baby Food have in common: a sip, a spoon and a serving do the same, also in
 * the
 * High Chair.
 */
public abstract class BabyMeal extends net.minecraft.item.Item {

    /** Ticks for a sip, a spoon or a serving. */
    static final int USE_TICKS = 28;

    /** The drink whose effect the item has, or null if it is empty. */
    public abstract BottleFill effectOf(ItemStack stack);

    /**
     * Server side: one sip or serving for {@code player}, fed by {@code feeder} or taken alone (null).
     *
     * @return what is left of the stack, like {@link net.minecraft.item.Item#onEaten}
     */
    public abstract ItemStack serve(ItemStack stack, EntityPlayer player, EntityPlayer feeder);

    /**
     * Hunger, effect and metabolism. In a High Chair the effect lasts longer, and a feeder gets it as well. Hunger and
     * the metabolism only concern the player who drinks or eats.
     */
    final void nourish(ItemStack stack, EntityPlayer player, EntityPlayer feeder) {
        BottleFill fill = effectOf(stack);
        if (fill == null) return;
        int factor = !HighChair.isSeated(player) ? 1 : feeder != null ? HighChair.FED_FACTOR : HighChair.SEATED_FACTOR;
        if (AppleCoreIntegration.isLoaded()) {
            AppleCoreIntegration.addFoodStats(stack, player);
        } else if (fill.hunger > 0) {
            player.getFoodStats()
                .addStats(fill.hunger, fill.saturationModifier());
        }
        applyEffect(fill, player, factor);
        if (feeder != null) applyEffect(fill, feeder, factor);
        Metabolism.onConsumed(player, true, 4);
    }

    private static void applyEffect(BottleFill fill, EntityPlayer player, int factor) {
        if (fill.effect != null) {
            player.addPotionEffect(new PotionEffect(fill.effect.id, fill.effectSeconds * factor * 20, 0));
        } else {
            player.removePotionEffect(Potion.poison.id);
            player.removePotionEffect(Potion.hunger.id);
        }
    }

    /** Tooltip lines about hunger and effect; {@code per} is the lang key of "Per sip" and the like. */
    @SideOnly(Side.CLIENT)
    final void addEffectInformation(BottleFill fill, List<String> tooltip, String per) {
        String unit = StatCollector.translateToLocal(per);
        // AppleCore draws hunger and saturation icons itself.
        if (fill.hunger > 0 && !AppleCoreIntegration.isLoaded()) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.bottle.food",
                    unit,
                    fill.hunger,
                    String.format("%.1f", fill.saturation)));
        }
        if (fill.effect != null) {
            PotionEffect effect = new PotionEffect(fill.effect.id, fill.effectSeconds * 20, 0);
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.bottle.effect",
                    unit,
                    StatCollector.translateToLocal(effect.getEffectName()),
                    Potion.getDurationString(effect)));
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.bottle.high_chair"));
        } else {
            tooltip.add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons.bottle.cures", unit));
        }
    }
}
