package com.littlehorizons.mod.integration;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;

import net.minecraft.client.gui.inventory.GuiContainer;

import com.littlehorizons.mod.client.SizeBuff;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Keeps NEI's bookmarks away from {@link SizeBuff}, as NEI itself does for the potion effects of the game. */
@SideOnly(Side.CLIENT)
public final class NEISizeBuff implements InvocationHandler {

    private final Method ignoreOverlap;

    private NEISizeBuff(Method ignoreOverlap) {
        this.ignoreOverlap = ignoreOverlap;
    }

    public static void register() {
        if (!Loader.isModLoaded("NotEnoughItems")) return;
        try {
            Class<?> type = Class.forName("codechicken.nei.api.INEIGuiHandler");
            Method ignore = Class.forName("codechicken.nei.NEIClientConfig")
                .getMethod("ignorePotionOverlap");
            Object handler = Proxy
                .newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, new NEISizeBuff(ignore));
            Class.forName("codechicken.nei.api.API")
                .getMethod("registerNEIGuiHandler", type)
                .invoke(null, handler);
        } catch (Exception | LinkageError e) {
            FMLLog.warning("[LittleHorizons] NEI may draw over the size effect in the inventory: %s", e);
        }
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if ("hideItemPanelSlot".equals(name)) {
            return SizeBuff.covers(
                (GuiContainer) args[0],
                (Integer) args[1],
                (Integer) args[2],
                (Integer) args[3],
                (Integer) args[4]) && !Boolean.TRUE.equals(ignoreOverlap.invoke(null));
        }
        if ("modifyVisiblity".equals(name)) return args[1];
        if ("equals".equals(name)) return proxy == args[0];
        if ("hashCode".equals(name)) return System.identityHashCode(proxy);
        if ("toString".equals(name)) return "LittleHorizons size effect";
        if (method.getReturnType() == boolean.class) return false;
        return Iterable.class.isAssignableFrom(method.getReturnType()) ? Collections.emptyList() : null;
    }
}
