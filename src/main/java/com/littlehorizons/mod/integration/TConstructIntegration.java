package com.littlehorizons.mod.integration;

import java.lang.reflect.Method;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.blocks.BlockUnderpad;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * Soft dependency on Tinkers' Construct:
 * <ul>
 * <li>Drying Rack: lets stained {@link BlockUnderpad}s dry back to clean ({@code stain * underpadDryingSeconds}).
 * <li>Casting Table: 576 L of Tinkers' molten steel on a Casting Form (Pacifier Mold) makes a Mold (Pacifier).
 * <li>Smeltery: the Casting Form melts back to brass, the Mold (Pacifier) to steel.
 * </ul>
 */
public final class TConstructIntegration {

    /** GTNH casts its steel molds from 576 L and melts them to the same amount (4 ingots). */
    private static final int MOLD_STEEL_LITERS = 576;

    /** GTNH's casting forms return half of their Blank Cast (144 L). */
    private static final int FORM_BRASS_LITERS = 72;

    private TConstructIntegration() {}

    public static void register() {
        if (!Loader.isModLoaded("TConstruct")) return;
        registerDryingRack();
        registerCastingTable();
        registerSmeltery();
    }

    private static void registerDryingRack() {
        try {
            Class<?> cls = Class.forName("tconstruct.library.crafting.DryingRackRecipes");
            Method add = cls.getMethod("addDryingRecipe", Object.class, int.class, Object.class);
            if (LHConfig.underpadDryingSeconds > 0) {
                ItemStack clean = new ItemStack(LHBlocks.UNDERPAD, 1, 0);
                for (int stain = 1; stain <= BlockUnderpad.MAX_STAIN; stain++) {
                    int ticks = stain * LHConfig.underpadDryingSeconds * 20;
                    add.invoke(null, new ItemStack(LHBlocks.UNDERPAD, 1, stain), ticks, clean.copy());
                }
                FMLLog
                    .info("[LittleHorizons] Registered %d Drying Rack recipes for Underpads.", BlockUnderpad.MAX_STAIN);
            }
            int diaperCount = 0;
            for (DiaperType type : DiaperType.values()) {
                if (type.plastic) continue;
                int ticks = type.isPullUp() ? 30 * 20 : (type.doubled ? 60 * 20 : 45 * 20);
                for (DiaperDesign design : DiaperDesign.all()) {
                    add.invoke(
                        null,
                        Undergarment.createSoaked(type, design),
                        Integer.valueOf(ticks),
                        Undergarment.createClean(type, design));
                    diaperCount++;
                }
            }
            FMLLog.info("[LittleHorizons] Registered %d Drying Rack recipes for soaked cloth diapers.", diaperCount);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register Tinkers' Construct Drying Rack recipes: %s", t);
        }
    }

    private static void registerCastingTable() {
        try {
            Class<?> reg = Class.forName("tconstruct.library.TConstructRegistry");
            Object tableCasting = reg.getMethod("getTableCasting")
                .invoke(null);
            if (tableCasting == null) return;
            Method add = tableCasting.getClass()
                .getMethod(
                    "addCastingRecipe",
                    ItemStack.class,
                    FluidStack.class,
                    ItemStack.class,
                    boolean.class,
                    int.class);
            // Only Tinkers' own molten steel, not GregTech's "molten.steel".
            Fluid steel = FluidRegistry.getFluid("steel.molten");
            if (steel == null) {
                FMLLog.warning("[LittleHorizons] Fluid 'steel.molten' not found: no recipe for the Mold (Pacifier).");
                return;
            }
            add.invoke(
                tableCasting,
                new ItemStack(LHItems.PACIFIER_CAST),
                new FluidStack(steel, MOLD_STEEL_LITERS),
                new ItemStack(LHItems.PACIFIER_FORM),
                Boolean.TRUE,
                Integer.valueOf(100));
            FMLLog.info("[LittleHorizons] Registered the Tinkers' Casting Table recipe for the Mold (Pacifier).");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register Tinkers' Construct Casting Table recipe: %s", t);
        }
    }

    private static void registerSmeltery() {
        try {
            Class<?> smeltery = Class.forName("tconstruct.library.crafting.Smeltery");
            Class<?> fluidType = Class.forName("tconstruct.library.crafting.FluidType");
            Method getType = fluidType.getMethod("getFluidType", String.class);
            Method addMelting = smeltery.getMethod("addMelting", fluidType, ItemStack.class, int.class, int.class);
            // Casting Form: like GTNH's other casting forms (GTNH registers the "Brass" type).
            Object brass = getType.invoke(null, "Brass");
            if (brass == null) {
                FMLLog.warning(
                    "[LittleHorizons] Tinkers' fluid type 'Brass' not found: the Casting Form cannot be melted.");
            } else {
                addMelting.invoke(null, brass, new ItemStack(LHItems.PACIFIER_FORM), 150, FORM_BRASS_LITERS);
                FMLLog.info(
                    "[LittleHorizons] Registered Smeltery recipe: Casting Form (Pacifier Mold) -> %d L brass.",
                    FORM_BRASS_LITERS);
            }
            // Mold (Pacifier): like GTNH's other steel molds.
            addMelting.invoke(
                null,
                getType.invoke(null, "Steel"),
                new ItemStack(LHItems.PACIFIER_CAST),
                100,
                MOLD_STEEL_LITERS);
            FMLLog
                .info("[LittleHorizons] Registered Smeltery recipe: Mold (Pacifier) -> %d L steel.", MOLD_STEEL_LITERS);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register Tinkers' Construct Smeltery recipes: %s", t);
        }
    }
}
