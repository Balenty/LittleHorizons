package com.littlehorizons.mod.factory;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.littlehorizons.mod.ItemLookup;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.integration.GregTechIntegration;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.MotiveColors;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;

import cpw.mods.fml.common.FMLLog;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.objects.SubstituteFluidStack;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeBuilder;

/**
 * Registers the Diaper Factory and its recipes.
 * <p>
 * This package is the only one that is compiled against GregTech, because a multiblock has to extend GregTech's
 * classes. Nothing outside of it may use its classes, except for the two calls in {@link GregTechIntegration}, which
 * only happen if GregTech is installed and catch everything: without this machine the rest of the mod still works.
 */
public final class DiaperFactory {

    /** The types the factory makes; the mode of the machine decides between single and double. */
    private static final DiaperType[] TYPES = { DiaperType.PLASTIC, DiaperType.SAP, DiaperType.NIGHT, DiaperType.NANO };

    /** Circuit of the plain white diaper. The designs have the same circuit as in the Printer. */
    private static final int PLAIN_CIRCUIT = 24;

    static final RecipeMap<RecipeMapBackend> SINGLE_RECIPES = recipeMap("littlehorizons.recipe.diaper_factory_single");
    static final RecipeMap<RecipeMapBackend> DOUBLE_RECIPES = recipeMap("littlehorizons.recipe.diaper_factory_double");

    /** Null if the machine could not be registered. */
    private static ItemStack controller;

    private DiaperFactory() {}

    private static RecipeMap<RecipeMapBackend> recipeMap(String name) {
        return RecipeMapBuilder.of(name)
            .maxIO(4, 1, 2, 0)
            .minInputs(3, 1)
            .progressBar(GTUITextures.PROGRESSBAR_ASSEMBLE)
            .progressBarMUI2(GTGuiTextures.PROGRESSBAR_ASSEMBLE)
            .build();
    }

    /** In init: GregTech only accepts new machines between the start of its preInit and its postInit. */
    public static void registerMachine() {
        int id = LHConfig.diaperFactoryId;
        if (id <= 0) {
            FMLLog.info("[LittleHorizons] The Diaper Factory is switched off in the config.");
            return;
        }
        if (id >= GregTechAPI.METATILEENTITIES.length || GregTechAPI.METATILEENTITIES[id] != null) {
            FMLLog.severe(
                "[LittleHorizons] No Diaper Factory: the machine ID %d is already in use or too high. "
                    + "Set diaperFactoryId in the config to a free one.",
                id);
            return;
        }
        controller = new MTEDiaperFactory(id, "multimachine.littlehorizons.diaper_factory", "Diaper Factory")
            .getStackForm(1);
        FMLLog.info("[LittleHorizons] Registered the Diaper Factory with the machine ID %d.", id);
    }

    /** In loadComplete, like all other GregTech recipes of this mod. */
    public static void registerRecipes() {
        if (controller == null) return;
        ItemStack pulp = ItemLookup.cellulose(1);
        ItemStack sheet = GregTechIntegration.sheet(1);
        SubstituteFluidStack glue = glue(LHConfig.diaperFactoryGlueLiters);
        if (pulp == null || sheet == null || glue.fluidStacks.isEmpty()) {
            FMLLog.warning(
                "[LittleHorizons] No Diaper Factory recipes: cellulose=%s, sheet=%s, glue=%s",
                pulp != null,
                sheet != null,
                !glue.fluidStacks.isEmpty());
            return;
        }
        registerController();
        int count = 0;
        for (DiaperType type : TYPES) {
            for (DiaperDesign design : DiaperDesign.all()) {
                if (addRecipe(type, design, 1, pulp, sheet)) count++;
                if (addRecipe(type.doubleVariant(), design, 2, pulp, sheet)) count++;
            }
        }
        FMLLog.info("[LittleHorizons] Registered %d Diaper Factory recipes.", count);
    }

    /**
     * {@code factor}: 1 for single, 2 for double diapers, which take twice the materials except the dye: the Printer
     * also uses the same amount for both. Double takes 50 % longer.
     */
    private static boolean addRecipe(DiaperType type, DiaperDesign design, int factor, ItemStack pulp,
        ItemStack sheet) {
        MotiveColors.Entry colors = MotiveColors.of(design);
        FluidStack dye = null;
        if (colors != null) {
            String name = "dye.chemical." + MotiveColors.dye(colors.printerDye).fluidSuffix;
            dye = FluidRegistry.getFluidStack(name, LHConfig.diaperFactoryDyeLitersPerPack);
            if (dye == null) {
                FMLLog.warning("[LittleHorizons] Dye fluid '%s' not found, no Diaper Factory recipe.", name);
                return false;
            }
        }
        ItemStack pulps = amount(pulp, LHConfig.diaperFactoryPulp(type) * factor);
        ItemStack sheets = amount(sheet, LHConfig.diaperFactorySheetsPerPack * factor);
        SubstituteFluidStack glue = glue(LHConfig.diaperFactoryGlueLiters * factor);
        GTRecipeBuilder builder = GTValues.RA.stdBuilder();
        // "Unsafe" only means that more than one stack of an item is allowed.
        if (type.polymer() == null) {
            builder.itemInputsUnsafe(pulps, sheets);
        } else {
            builder.itemInputsUnsafe(
                pulps,
                new ItemStack(type.polymer(), LHConfig.diaperFactoryPolymer(type) * factor),
                sheets);
        }
        if (dye == null) {
            builder.circuit(PLAIN_CIRCUIT)
                .fluidInputs(new Object[] { glue });
        } else {
            builder.circuit(design.index())
                .fluidInputs(new Object[] { glue, dye });
        }
        // Plastic needs a part of what the others need. That is no mistake, see MTEDiaperFactory.
        builder.itemOutputs(ItemDiaperPack.create(type, design))
            .duration(LHConfig.diaperFactoryTicks * (factor + 1) / 2)
            .eut(type.assemblerEUt())
            .ignoreCollision()
            .addTo(type.doubled ? DOUBLE_RECIPES : SINGLE_RECIPES);
        return true;
    }

    /**
     * Type and design of a pack in the 7 bits that GregTech sends to the clients: 4 bits design, 2 bits type, 1 bit
     * double.
     */
    static byte encodePack(ItemStack pack) {
        DiaperType type = ItemDiaperPack.getType(pack);
        int value = ItemDiaperPack.getDesign(pack)
            .index() & 15;
        for (int i = 0; i < TYPES.length; i++) {
            if (type == TYPES[i] || type == TYPES[i].doubleVariant()) value |= i << 4;
        }
        return (byte) (type.doubled ? value | 64 : value);
    }

    static ItemStack decodePack(byte value) {
        DiaperType type = TYPES[value >> 4 & 3];
        return ItemDiaperPack.create((value & 64) != 0 ? type.doubleVariant() : type, DiaperDesign.byIndex(value & 15));
    }

    /** For the quest chapter; null if the machine could not be registered. */
    public static ItemStack controller() {
        return controller == null ? null : controller.copy();
    }

    private static void registerController() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                new Object[] { ItemList.Hull_HV.get(1), ItemList.Conveyor_Module_HV.get(4),
                    ItemList.Robot_Arm_HV.get(2), new Object[] { OrePrefixes.circuit.get(Materials.HV), 4 },
                    GregTechIntegration.sheet(32) })
            .fluidInputs(new Object[] { glue(1152) })
            .itemOutputs(controller.copy())
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(480)
            .addTo(RecipeMaps.assemblerRecipes);
        FMLLog.info("[LittleHorizons] Registered the Assembler recipe for the Diaper Factory.");
    }

    private static ItemStack amount(ItemStack stack, int amount) {
        ItemStack copy = stack.copy();
        copy.stackSize = amount;
        return copy;
    }

    /**
     * Glue (Tinkers' Construct) or Refined Glue, whichever the machine holds. Fluids that do not exist are left out.
     */
    private static SubstituteFluidStack glue(int liters) {
        return new SubstituteFluidStack(
            FluidRegistry.getFluidStack("glue", liters),
            FluidRegistry.getFluidStack("refinedglue", liters));
    }
}
