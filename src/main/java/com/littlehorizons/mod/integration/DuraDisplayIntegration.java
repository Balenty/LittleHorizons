package com.littlehorizons.mod.integration;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Registers {@link ItemDiaper} directly with GTNH's DuraDisplay mod (soft dependency via reflection), so diapers show
 * the exact same percentage overlay, font, outline, color gradient, and user configuration as all other tools.
 */
@SideOnly(Side.CLIENT)
public final class DuraDisplayIntegration {

    private DuraDisplayIntegration() {}

    public static void register() {
        if (!Loader.isModLoaded("duradisplay")) return;
        try {
            Class<?> rendererClass = Class.forName("com.caedis.duradisplay.render.DurabilityRenderer");
            Field handlersField = rendererClass.getDeclaredField("handlers");
            handlersField.setAccessible(true);
            Object[] handlers = (Object[]) handlersField.get(null);
            if (handlers == null) return;

            Class<?> overlayDuraClass = Class.forName("com.caedis.duradisplay.overlay.OverlayDurability");
            Object overlayDurability = null;
            for (Object h : handlers) {
                if (overlayDuraClass.isInstance(h)) {
                    overlayDurability = h;
                    break;
                }
            }
            if (overlayDurability == null) {
                FMLLog.warning("[LittleHorizons] DuraDisplay OverlayDurability handler not found.");
                return;
            }

            Class<?> infoClass = Class.forName("com.caedis.duradisplay.utils.DurabilityLikeInfo");
            final Object emptyInfo = infoClass.getField("empty")
                .get(null);
            final Method infoOf = infoClass.getMethod("of", double.class, double.class);

            Function<ItemStack, Object> diaperHandler = new Function<ItemStack, Object>() {

                @Override
                public Object apply(ItemStack stack) {
                    Undergarment u = Undergarment.of(stack);
                    if (u == null || u.isUnlimited()) return emptyInfo;
                    int liquids = u.getLiquids();
                    int solids = u.getSolids();
                    if (liquids <= 0 && solids <= 0) return emptyInfo;
                    int maxL = Math.max(1, u.getMaxLiquids());
                    int maxS = Math.max(1, u.getMaxSolids());
                    try {
                        if (liquids >= maxL || solids >= maxS) {
                            return infoOf.invoke(null, 0.0D, 100.0D);
                        }
                        double remL = 1.0D - (double) liquids / maxL;
                        double remS = 1.0D - (double) solids / maxS;
                        double remaining = Math.max(0.0D, Math.min(remL, remS));
                        return infoOf.invoke(null, remaining * 100.0D, 100.0D);
                    } catch (Throwable t) {
                        return emptyInfo;
                    }
                }
            };

            Class<?> overlayLikeClass = Class.forName("com.caedis.duradisplay.overlay.OverlayDurabilityLike");
            Field handlersListField = overlayLikeClass.getDeclaredField("handlers");
            handlersListField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.List<Object> handlersList = (java.util.List<Object>) handlersListField.get(overlayDurability);
            // Insert at index 0 so ItemDiaper is matched BEFORE DuraDisplay's generic net.minecraft.item.Item handler.
            Object pair = org.apache.commons.lang3.tuple.Pair.of(ItemDiaper.class, diaperHandler);
            handlersList.add(0, pair);

            Field cacheField = overlayLikeClass.getDeclaredField("handlerCache");
            cacheField.setAccessible(true);
            Object cache = cacheField.get(overlayDurability);
            if (cache instanceof Map) {
                ((Map<?, ?>) cache).clear();
            }

            FMLLog.info("[LittleHorizons] Registered diaper durability handler at index 0 with DuraDisplay.");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not integrate with DuraDisplay: %s", t);
        }
    }
}
