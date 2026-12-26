package com.littlehorizons.mod.integration;

import java.lang.reflect.Method;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * One ore dictionary name per kind of machine that washes or dries diapers, so that a quest task accepts every tier
 * with a single entry. No recipe uses these names. Only machines whose recipe map has our diaper recipes are listed.
 * The Diaper Factory quests get the same for its hatches and buses of every tier.
 * <p>
 * Runs on both sides: Better Questing's client shows and compares the items by the same names.
 */
public final class QuestMachines {

    private static final String GREGTECH = "gregtech.api.enums.ItemList";
    private static final String GTPP = "gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList";

    private QuestMachines() {}

    /** In loadComplete, when GregTech has registered all machines. */
    public static void register() {
        OreDictionary.registerOre("lhFurnace", new ItemStack(Blocks.furnace));
        if (!Loader.isModLoaded("gregtech")) return;

        // washing
        add(
            "lhSimpleWasher",
            GTPP,
            "SimpleDustWasher_LV",
            "SimpleDustWasher_MV",
            "SimpleDustWasher_HV",
            "SimpleDustWasher_EV",
            "SimpleDustWasher_IV",
            "SimpleDustWasher_LuV",
            "SimpleDustWasher_ZPM",
            "SimpleDustWasher_UV");
        add(
            "lhOreWasher",
            GREGTECH,
            "Machine_LV_OreWasher",
            "Machine_MV_OreWasher",
            "Machine_HV_OreWasher",
            "Machine_EV_OreWasher",
            "Machine_IV_OreWasher",
            "OreWashingPlantLuV",
            "OreWashingPlantZPM",
            "OreWashingPlantUV",
            "OreWashingPlantUHV",
            "OreWashingPlantUEV",
            "OreWashingPlantUIV",
            "OreWashingPlantUMV",
            "OreWashingPlant");
        add("lhOreWasher", GTPP, "Industrial_WashPlant", "Controller_SteamWasherMulti");

        // drying
        add(
            "lhFurnace",
            GREGTECH,
            "Machine_Bronze_Furnace",
            "Machine_HP_Furnace",
            "Machine_LV_E_Furnace",
            "Machine_MV_E_Furnace",
            "Machine_HV_E_Furnace",
            "Machine_EV_E_Furnace",
            "Machine_IV_E_Furnace",
            "ElectricFurnaceLuV",
            "ElectricFurnaceZPM",
            "ElectricFurnaceUV",
            "ElectricFurnaceUHV",
            "ElectricFurnaceUEV",
            "ElectricFurnaceUIV",
            "ElectricFurnaceUMV",
            "Machine_Multi_Furnace");
        add("lhFurnace", GTPP, "Controller_SteamFurnaceMulti");
        add(
            "lhCentrifuge",
            GREGTECH,
            "Machine_LV_Centrifuge",
            "Machine_MV_Centrifuge",
            "Machine_HV_Centrifuge",
            "Machine_EV_Centrifuge",
            "Machine_IV_Centrifuge",
            "CentrifugeLuV",
            "CentrifugeZPM",
            "CentrifugeUV",
            "CentrifugeUHV",
            "CentrifugeUEV",
            "CentrifugeUIV",
            "CentrifugeUMV",
            "IndustrialCentrifuge");
        add("lhCentrifuge", GTPP, "Industrial_Centrifuge", "Controller_SteamCentrifugeMulti");
        add("lhSpinmatron", GREGTECH, "Machine_Multi_Spinmatron");
        add(
            "lhDehydrator",
            GTPP,
            "GT_Dehydrator_MV",
            "GT_Dehydrator_HV",
            "GT_Dehydrator_EV",
            "GT_Dehydrator_IV",
            "GT_Dehydrator_LuV",
            "GT_Dehydrator_ZPM");
        add("lhUtupuTanuri", GTPP, "Controller_Vacuum_Furnace");

        // hatches and buses of the Diaper Factory
        add(
            "lhEnergyHatch",
            GREGTECH,
            "Hatch_Energy_LV",
            "Hatch_Energy_MV",
            "Hatch_Energy_HV",
            "Hatch_Energy_EV",
            "Hatch_Energy_IV",
            "Hatch_Energy_LuV",
            "Hatch_Energy_ZPM",
            "Hatch_Energy_UV",
            "Hatch_Energy_UHV",
            "Hatch_Energy_UEV",
            "Hatch_Energy_UIV",
            "Hatch_Energy_UMV",
            "Hatch_Energy_UXV");
        add(
            "lhInputBus",
            GREGTECH,
            "Hatch_Input_Bus_ULV",
            "Hatch_Input_Bus_LV",
            "Hatch_Input_Bus_MV",
            "Hatch_Input_Bus_HV",
            "Hatch_Input_Bus_EV",
            "Hatch_Input_Bus_IV",
            "Hatch_Input_Bus_LuV",
            "Hatch_Input_Bus_ZPM",
            "Hatch_Input_Bus_UV",
            "Hatch_Input_Bus_MAX",
            "Hatch_Input_Bus_ME");
        add(
            "lhInputHatch",
            GREGTECH,
            "Hatch_Input_ULV",
            "Hatch_Input_LV",
            "Hatch_Input_MV",
            "Hatch_Input_HV",
            "Hatch_Input_EV",
            "Hatch_Input_IV",
            "Hatch_Input_LuV",
            "Hatch_Input_ZPM",
            "Hatch_Input_UV",
            "Hatch_Input_UHV",
            "Hatch_Input_UEV",
            "Hatch_Input_UIV",
            "Hatch_Input_UMV",
            "Hatch_Input_UXV",
            "Hatch_Input_MAX",
            "Hatch_Input_ME");
        add(
            "lhOutputBus",
            GREGTECH,
            "Hatch_Output_Bus_ULV",
            "Hatch_Output_Bus_LV",
            "Hatch_Output_Bus_MV",
            "Hatch_Output_Bus_HV",
            "Hatch_Output_Bus_EV",
            "Hatch_Output_Bus_IV",
            "Hatch_Output_Bus_LuV",
            "Hatch_Output_Bus_ZPM",
            "Hatch_Output_Bus_UV",
            "Hatch_Output_Bus_MAX",
            "Hatch_Output_Bus_ME");
        add("lhMaintenanceHatch", GREGTECH, "Hatch_Maintenance", "Hatch_AutoMaintenance");
    }

    private static void add(String ore, String listClass, String... names) {
        int count = 0;
        StringBuilder missing = new StringBuilder();
        for (String name : names) {
            ItemStack stack = machine(listClass, name);
            if (stack != null) {
                OreDictionary.registerOre(ore, stack);
                count++;
            } else {
                missing.append(' ')
                    .append(name);
            }
        }
        FMLLog.info(
            "[LittleHorizons] Quest machines %s: %d added%s.",
            ore,
            count,
            missing.length() > 0 ? ", missing:" + missing : "");
    }

    private static ItemStack machine(String listClass, String name) {
        try {
            Class<?> list = Class.forName(listClass);
            Object entry = list.getField(name)
                .get(null);
            if (!(Boolean) list.getMethod("hasBeenSet")
                .invoke(entry)) return null;
            Method get = list.getMethod("get", long.class, Object[].class);
            ItemStack stack = (ItemStack) get.invoke(entry, 1L, new Object[0]);
            return stack != null && stack.getItem() != null ? stack : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
