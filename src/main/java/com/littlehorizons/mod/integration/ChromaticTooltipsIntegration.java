package com.littlehorizons.mod.integration;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import com.littlehorizons.mod.items.ItemDiaper;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.IEventListener;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Soft-dependency integration with GTNH's ChromaticTooltips: updates the built-in {@code [armor shield] X} stat in
 * item tooltips via {@code AttributeEnricherEvent} so the unified {@link ItemDiaper} displays its exact NBT-based
 * armor value (see {@code DiaperType.armorPoints()}, e.g. {@code 1} for Pull-Up, {@code 3} for Cloth, {@code 5} for
 * Plastic) instead of the static {@code ItemArmor.damageReduceAmount} field.
 */
@SideOnly(Side.CLIENT)
public final class ChromaticTooltipsIntegration {

    private ChromaticTooltipsIntegration() {}

    public static void register() {
        if (!Loader.isModLoaded("chromatictooltips")) return;
        try {
            Class<?> eventClass = Class.forName("com.slprime.chromatictooltips.event.AttributeEnricherEvent");
            Class<?> targetClass = Class.forName("com.slprime.chromatictooltips.api.TooltipTarget");
            final Class<?> armorStatsClass = Class.forName("com.slprime.chromatictooltips.api.ItemStats$ArmorStats");

            final Field targetField = eventClass.getSuperclass()
                .getDeclaredField("target");
            targetField.setAccessible(true);
            final Field statsField = eventClass.getDeclaredField("stats");
            statsField.setAccessible(true);
            final Method getItem = targetClass.getMethod("getItem");
            final Constructor<?> armorStatsCtor = armorStatsClass.getConstructor(int.class);

            Object emptyTarget = targetClass.getField("EMPTY")
                .get(null);
            Event dummy = (Event) eventClass.getConstructor(targetClass, List.class)
                .newInstance(emptyTarget, new ArrayList<Object>());

            Field busIdField = EventBus.class.getDeclaredField("busID");
            busIdField.setAccessible(true);
            int busId = busIdField.getInt(MinecraftForge.EVENT_BUS);

            IEventListener listener = new IEventListener() {

                @Override
                @SuppressWarnings({ "unchecked", "rawtypes" })
                public void invoke(Event event) {
                    try {
                        Object target = targetField.get(event);
                        if (target == null) return;
                        ItemStack stack = (ItemStack) getItem.invoke(target);
                        if (stack == null || !(stack.getItem() instanceof ItemDiaper)) return;
                        int pts = ItemDiaper.getType(stack)
                            .armorPoints();
                        List stats = (List) statsField.get(event);
                        if (stats == null) return;
                        Object replacement = armorStatsCtor.newInstance(pts);
                        for (int i = 0; i < stats.size(); i++) {
                            if (armorStatsClass.isInstance(stats.get(i))) {
                                stats.set(i, replacement);
                                return;
                            }
                        }
                        stats.add(0, replacement);
                    } catch (Throwable ignored) {}
                }
            };

            dummy.getListenerList()
                .register(busId, EventPriority.NORMAL, listener);
            FMLLog.info("[LittleHorizons] Registered dynamic NBT armor stat enricher with ChromaticTooltips.");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not integrate with ChromaticTooltips: %s", t);
        }
    }
}
