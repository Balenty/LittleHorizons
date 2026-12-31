package com.littlehorizons.mod.integration;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.littlehorizons.mod.ItemLookup;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHRecipes;
import com.littlehorizons.mod.blocks.BlockUnderpad;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityPotty;
import com.littlehorizons.mod.factory.DiaperFactory;
import com.littlehorizons.mod.items.BabyFoodSort;
import com.littlehorizons.mod.items.ClothesDesign;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemCleaningTool;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.ItemMotive;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.items.MotiveColors;
import com.littlehorizons.mod.items.OnesieDesign;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * GregTech recipes for Cloth and Plastic Diapers and for Feces. The recycling machines DESTROY the diaper
 * (washing keeps the diaper and its design: Cauldron, Ore Washer, or Simple Washer). Everything with messiness
 * gives Feces, not fertilizer:
 * <ul>
 * <li>Fluid Extractor (MV): ammonia per unit of wetness from a diaper; methane from feces.
 * <li>Extractor (MV): feces per unit of messiness.
 * <li>Centrifuge (LV) and Industrial Centrifuge: ammonia per wetness, feces per messiness and recycled materials
 * (cellulose for both types,
 * plus Polyethylene Sheets from the plastic one). The same recipe family for wet and messy diapers.
 * <li>Chemical Reactor (LV): 1 feces + 3 ash + 200 L water = 1 fertilizer (config reactorWaterLiters).
 * </ul>
 * The diaper results depend on type, motive, booster and fill level, which are in the NBT. Only the examples shown in
 * NEI are registered here, one per machine and type; {@link DiaperRecipeLookup} builds the others when a machine asks
 * for them, also for the Void Diaper with its unlimited fill levels. Dry diapers match no recycling recipe.
 * <p>
 * GregTech is accessed through reflection, so there is no compile-time dependency and the mod also works without
 * GregTech. Everything is wrapped so that a changed GregTech API only logs a warning.
 */
public final class GregTechIntegration {

    /** Large Chemical Reactor circuit of Acrylic Acid, not used by any GregTech recipe with Propene. */
    private static final int ACRYLIC_ACID_CIRCUIT = 12;

    private GregTechIntegration() {}

    /**
     * Registers the Acrylic Acid Cell as fluid container (Empty Cell + 1000 L), like GregTech's own cells. GregTech
     * then
     * makes both Canning Machine recipes in its postInit, Forestry's Bottler and all tanks use the same registry.
     */
    public static void registerCell() {
        if (!Loader.isModLoaded("gregtech") || LHItems.ACRYLIC_ACID == null) return;
        try {
            Class<?> itemList = Class.forName("gregtech.api.enums.ItemList");
            ItemStack empty = (ItemStack) itemList.getMethod("get", long.class, Object[].class)
                .invoke(
                    itemList.getField("Cell_Empty")
                        .get(null),
                    1L,
                    new Object[0]);
            boolean added = empty != null && FluidContainerRegistry.registerFluidContainer(
                new FluidStack(LHItems.ACRYLIC_ACID, 1000),
                new ItemStack(LHItems.ACRYLIC_ACID_CELL, 1),
                empty);
            if (added) FMLLog.info("[LittleHorizons] Registered the Acrylic Acid Cell as fluid container.");
            else FMLLog.warning("[LittleHorizons] Acrylic Acid Cell is no fluid container, empty cell: %s", empty);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register the Acrylic Acid Cell as fluid container: %s", t);
            t.printStackTrace();
        }
    }

    /**
     * Registers the Diaper Factory. Its package is compiled against GregTech, so its classes must only be loaded when
     * GregTech is installed. If GregTech has changed too much, only the machine is missing.
     */
    public static void registerFactory() {
        if (!Loader.isModLoaded("gregtech")) return;
        try {
            DiaperFactory.registerMachine();
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register the Diaper Factory: %s", t);
            t.printStackTrace();
        }
    }

    /** GT++ Dehydrator (MV and up), 16 EU/t and 5 s like spin-drying in the Centrifuge: SAP Gel and soaked diapers. */
    public static void registerDehydrator() {
        if (!Loader.isModLoaded("gregtech")) return;
        try {
            Api api = new Api();
            if (LHConfig.sapChainRecipe) {
                // GT++ copies this one to the Industrial Dehydrator.
                api.addPlain(
                    api.recipeMap("chemicalDehydratorRecipes"),
                    new ItemStack[] { new ItemStack(LHItems.SAP_GEL, 1) },
                    null,
                    new ItemStack[] { new ItemStack(LHItems.DRY_SAP_GEL, 1) },
                    null,
                    new FluidStack(FluidRegistry.WATER, 250),
                    16,
                    100);
                FMLLog.info("[LittleHorizons] Registered the Dehydrator recipe for Dry SAP Gel.");
            }
            // The copy drops recipes that differ only in NBT, so it would keep one motive per type. The diaper recipes
            // opt out of it and are added to the map of the Industrial Dehydrator directly.
            int count = 0;
            for (String field : new String[] { "chemicalDehydratorRecipes", "chemicalDehydratorNonCellRecipes" }) {
                Object map = api.recipeMap(field);
                for (DiaperType type : DiaperType.values()) {
                    if (type.plastic) continue;
                    for (DiaperDesign design : DiaperDesign.all()) {
                        api.addUncopied(
                            map,
                            Undergarment.createSoaked(type, design),
                            Undergarment.createClean(type, design),
                            16,
                            100,
                            design.id.equals(DiaperDesign.PLAIN_ID)
                                ? new String[] { "Dries soaked diaper.", "Keeps type & motive." }
                                : null);
                        count++;
                    }
                }
            }
            FMLLog.info("[LittleHorizons] Registered %d Dehydrator recipes for soaked diapers.", count);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Dehydrator recipes: %s", t);
            t.printStackTrace();
        }
    }

    public static void register() {
        if (!Loader.isModLoaded("gregtech")) return;
        Api api;
        try {
            api = new Api();
        } catch (Throwable t) {
            FMLLog
                .warning("[LittleHorizons] GregTech API not found, no GregTech recipes (GregTech API changed?): %s", t);
            t.printStackTrace();
            return;
        }
        if (LHConfig.fluidExtractorAmmoniaPerWetness > 0 || LHConfig.fluidExtractorPuddleAmmonia > 0) {
            try {
                registerFluidExtractor(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the fluid extractor recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.extractorFecesPerMessiness > 0) {
            try {
                registerExtractor(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the extractor recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.centrifugeRecipe) {
            try {
                registerCentrifuge(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the centrifuge recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.washerRecipe) {
            try {
                registerWasher(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the ore washer recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.simpleWasherRecipe) {
            try {
                registerSimpleWasher(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the simple washer recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.assemblerRecipe) {
            try {
                registerAssembler(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the assembler recipes: %s", t);
                t.printStackTrace();
            }
        }
        if (LHConfig.motiveRecipes) {
            try {
                registerDiaperPrinting(api);
                registerOldMotives(api);
                registerDiaperBleaching(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the diaper design recipes: %s", t);
                t.printStackTrace();
            }
        }
        try {
            registerOnesies(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Onesie recipes: %s", t);
            t.printStackTrace();
        }
        try {
            registerBabyClothes(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the recipes for the baby clothes: %s", t);
            t.printStackTrace();
        }
        try {
            registerDiaperPacks(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Diaper Pack recipes: %s", t);
            t.printStackTrace();
        }
        try {
            DiaperFactory.registerRecipes();
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Diaper Factory recipes: %s", t);
            t.printStackTrace();
        }
        try {
            registerFeces(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the feces recipes: %s", t);
            t.printStackTrace();
        }
        try {
            registerCareRecipes(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the care item recipes: %s", t);
            t.printStackTrace();
        }
        if (LHConfig.sapChainRecipe) {
            try {
                registerSapChain(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the SAP chemical chain recipes: %s", t);
                t.printStackTrace();
            }
        }
        try {
            registerHighTierSap(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the high-tier SAP recipes: %s", t);
            t.printStackTrace();
        }
        if (LHConfig.assemblerRecipe) {
            try {
                registerNightAndNano(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not add the Night and Nano Diaper recipes: %s", t);
                t.printStackTrace();
            }
        }
        try {
            registerVoidDiaper(api);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Void Diaper recipes: %s", t);
            t.printStackTrace();
        }
        DiaperRecipeLookup.selfTest();
        if (cpw.mods.fml.common.FMLCommonHandler.instance()
            .getSide()
            .isClient()) {
            try {
                checkFirstRecipes(api);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not check the Assembler recipes in NEI: %s", t);
                t.printStackTrace();
            }
        }
    }

    // ---- NEI order of the Assembler recipes ----------------------------------------------------------------------

    /**
     * Logs which Assembler recipe NEI lists first for every diaper type: the first visible one in the order of the
     * active
     * comparator must be the main recipe, not a motive recipe.
     */
    @SuppressWarnings("unchecked")
    private static void checkFirstRecipes(Api api) throws Exception {
        Object map = api.recipeMap("assemblerRecipes");
        Object frontend = map.getClass()
            .getMethod("getFrontend")
            .invoke(map);
        Object properties = frontend.getClass()
            .getMethod("getNEIProperties")
            .invoke(frontend);
        Field comparatorField = Class.forName("gregtech.api.recipe.NEIRecipeProperties")
            .getDeclaredField("comparator");
        comparatorField.setAccessible(true);
        Comparator<Object> order = (Comparator<Object>) comparatorField.get(properties);
        Class<?> recipeClass = Class.forName("gregtech.api.util.GTRecipe");
        Field inputs = recipeClass.getField("mInputs");
        Field outputs = recipeClass.getField("mOutputs");
        Field hidden = recipeClass.getField("mHidden");
        Field power = recipeClass.getField("mEUt");
        Object[] first = new Object[DiaperType.values().length];
        java.util.Collection<?> recipes = (java.util.Collection<?>) map.getClass()
            .getMethod("getAllRecipes")
            .invoke(map);
        for (Object recipe : recipes) {
            if (hidden.getBoolean(recipe)) continue;
            ItemStack[] out = (ItemStack[]) outputs.get(recipe);
            if (out == null || out.length == 0 || out[0] == null || out[0].getItem() != LHItems.DIAPER) continue;
            int i = Undergarment.typeOf(out[0])
                .ordinal();
            if (first[i] == null || order.compare(recipe, first[i]) < 0) first[i] = recipe;
        }
        for (DiaperType type : DiaperType.values()) {
            Object recipe = first[type.ordinal()];
            if (recipe == null || usesMotive(inputs, recipe)) {
                FMLLog.warning(
                    "[LittleHorizons] NEI Assembler view of %s does not start with its main recipe (%s).",
                    type.key,
                    recipe == null ? "no recipe" : "motive recipe");
            } else {
                FMLLog.info(
                    "[LittleHorizons] NEI Assembler view of %s starts with its main recipe (%d EU/t).",
                    type.key,
                    power.getInt(recipe));
            }
        }
    }

    private static boolean usesMotive(Field inputs, Object recipe) {
        try {
            ItemStack[] stacks = (ItemStack[]) inputs.get(recipe);
            if (stacks == null) return false;
            for (ItemStack stack : stacks) {
                if (stack != null && stack.getItem() instanceof ItemMotive) return true;
            }
            return false;
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    // ---- Void Diaper: LuV Assembler recipe and Centrifuge emptying -------------------------------------------------

    private static void registerVoidDiaper(Api api) throws Exception {
        if (LHConfig.assemblerRecipe) {
            ItemStack fieldGenerator = api.itemList("Field_Generator_LuV");
            ItemStack quantumStar = api.itemList("QuantumStar");
            ItemStack spatialCell = spatialCell2();
            ItemStack silicone = siliconePulp(4);
            Object glue = api.glueInput(288);
            if (fieldGenerator == null || quantumStar == null || silicone == null || glue == null) {
                FMLLog.warning(
                    "[LittleHorizons] No Void Diaper recipe: Field Generator (LuV)=%s, Quantum Star=%s, Polydimethylsiloxane Pulp=%s, glue=%s",
                    fieldGenerator != null,
                    quantumStar != null,
                    silicone != null,
                    glue != null);
            } else {
                boolean haveCell = spatialCell != null;
                if (!haveCell) {
                    FMLLog.warning(
                        "[LittleHorizons] AE2 Spatial Storage Cell not found, the Void Diaper needs a second Quantum Star.");
                    quantumStar.stackSize = 2;
                }
                Object map = api.recipeMap("assemblerRecipes");
                // Plain and without booster; DiaperRecipeLookup handles the others (motive kept, booster lost).
                DiaperDesign plain = DiaperDesign.byIndex(0);
                ItemStack nano = Undergarment.createClean(DiaperType.NANO_DOUBLE, plain);
                ItemStack[] inputs = haveCell
                    ? new ItemStack[] { nano, fieldGenerator, spatialCell, quantumStar, silicone }
                    : new ItemStack[] { nano, fieldGenerator, quantumStar, silicone };
                api.addFull(
                    map,
                    inputs,
                    0,
                    new Object[] { glue },
                    new ItemStack[] { Undergarment.createClean(DiaperType.VOID, plain) },
                    LHConfig.voidAssemblerEUt,
                    LHConfig.voidAssemblerTicks,
                    new String[0]);
                FMLLog.info(
                    "[LittleHorizons] Registered the assembler recipe for the Void Diaper (spatial cell: %s).",
                    haveCell);
            }
        }

        if (LHConfig.centrifugeRecipe) {
            // NEI example only. It also makes the machine's input slot accept Void Diapers (item + damage is known).
            int wet = 8;
            int messy = 4;
            DiaperDesign plain = DiaperDesign.byIndex(0);
            List<ItemStack> outputs = new ArrayList<ItemStack>();
            outputs.add(Undergarment.createClean(DiaperType.VOID, plain));
            if (LHConfig.centrifugeFecesPerMessiness > 0) {
                outputs.add(new ItemStack(LHItems.FECES, Math.min(64, messy * LHConfig.centrifugeFecesPerMessiness)));
            }
            api.addFake(
                api.centrifugeMaps(),
                new ItemStack[] { Undergarment.create(DiaperType.VOID, plain, wet, messy, Undergarment.BOOSTER_NONE) },
                null,
                outputs.toArray(new ItemStack[0]),
                LHConfig.centrifugeAmmoniaPerWetness > 0
                    ? api.ammonia((long) wet * LHConfig.centrifugeAmmoniaPerWetness)
                    : null,
                LHConfig.voidCentrifugeEUt,
                LHConfig.voidCentrifugeTicks,
                new String[] { "Empties stored Wet/Messy", "into Ammonia & Feces.", "Keeps the Void Diaper." });
            if (LHConfig.waterPerWetness > 0) {
                ItemStack soaked = Undergarment.createClean(DiaperType.VOID, plain);
                Undergarment.of(soaked)
                    .addWater(wet);
                api.addFake(
                    api.centrifugeMaps(),
                    new ItemStack[] { soaked },
                    null,
                    new ItemStack[] { Undergarment.createClean(DiaperType.VOID, plain) },
                    new FluidStack(FluidRegistry.WATER, wet * LHConfig.waterPerWetness),
                    LHConfig.voidCentrifugeEUt,
                    LHConfig.voidCentrifugeTicks,
                    new String[] { "Swallowed water comes out", "after all Ammonia.", "Keeps the Void Diaper." });
            }
        }
    }

    /** AE2's 2x2x2 Spatial Storage Cell (soft dependency), or null. */
    private static ItemStack spatialCell2() {
        if (!Loader.isModLoaded("appliedenergistics2")) return null;
        try {
            Object api = Class.forName("appeng.api.AEApi")
                .getMethod("instance")
                .invoke(null);
            Object definitions = Class.forName("appeng.api.IAppEngApi")
                .getMethod("definitions")
                .invoke(api);
            Object items = Class.forName("appeng.api.definitions.IDefinitions")
                .getMethod("items")
                .invoke(definitions);
            Object cell = Class.forName("appeng.api.definitions.IItems")
                .getMethod("spatialCell2")
                .invoke(items);
            Object optional = Class.forName("appeng.api.definitions.IItemDefinition")
                .getMethod("maybeStack", int.class)
                .invoke(cell, 1);
            return (ItemStack) ((com.google.common.base.Optional<?>) optional).orNull();
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not look up the AE2 Spatial Storage Cell: %s", t);
            return ItemLookup.find("appliedenergistics2:item.ItemSpatialStorageCell.2Cubed", 1);
        }
    }

    // ---- Fluid Extractor: ammonia per wetness --------------------------------------------------------------------

    private static void registerFluidExtractor(Api api) throws Exception {
        Object map = api.recipeMap("fluidExtractionRecipes");
        int count = 0;
        if (LHConfig.fluidExtractorAmmoniaPerWetness > 0) {
            for (DiaperType type : DiaperType.values()) {
                if (type.isVoid()) continue; // unlimited fill levels, never recycled
                api.add(
                    map,
                    Undergarment.create(type, DiaperDesign.byIndex(0), 1, 0, Undergarment.BOOSTER_NONE),
                    null,
                    api.ammonia(LHConfig.fluidExtractorAmmoniaPerWetness),
                    LHConfig.extractorEUt,
                    LHConfig.extractorTicks,
                    new String[] { "Any wet diaper works.",
                        "Ammonia: " + LHConfig.fluidExtractorAmmoniaPerWetness + " L per wetness.",
                        "Destroys the diaper." });
                count++;
            }
            FMLLog.info("[LittleHorizons] Registered %d fluid extractor recipes for diapers.", count);
            for (int color = 0; color < ItemPacifier.COLOR_KEYS.length; color++) {
                api.add(
                    map,
                    usedPotty(color),
                    null,
                    api.ammonia(LHConfig.fluidExtractorAmmoniaPerWetness),
                    LHConfig.extractorEUt,
                    LHConfig.extractorTicks,
                    new String[] { "Any used Potty works.",
                        "Ammonia: " + LHConfig.fluidExtractorAmmoniaPerWetness + " L per Wet use.",
                        "Destroys the Potty." });
            }
        }
        if (LHConfig.fluidExtractorPuddleAmmonia > 0) {
            int toolCount = 0;
            for (ItemCleaningTool tool : new ItemCleaningTool[] { LHItems.RAG, LHItems.MOP }) {
                int max = tool.getMaxDamage();
                for (int d = 1; d <= max; d++) {
                    api.addTool(
                        map,
                        new ItemStack(tool, 1, d),
                        null,
                        null,
                        api.ammonia((long) d * LHConfig.fluidExtractorPuddleAmmonia),
                        LHConfig.extractorEUt,
                        LHConfig.extractorTicks,
                        d == 1
                            ? new String[] { "Any soaked tool works.",
                                "Ammonia: " + LHConfig.fluidExtractorPuddleAmmonia + " L per puddle.",
                                "Destroys the tool." }
                            : null);
                    toolCount++;
                }
            }
            FMLLog.info("[LittleHorizons] Registered %d fluid extractor recipes for cleaning tools.", toolCount);
        }
    }

    /** For NEI: used once, both Wet and Messy. {@link DiaperRecipeLookup} handles all other contents. */
    private static ItemStack usedPotty(int color) {
        ItemStack potty = new ItemStack(LHBlocks.POTTY, 1, color);
        TileEntityPotty.setContents(potty, 1, 1, 1);
        return potty;
    }

    // ---- Extractor: feces per messiness ----------------------------------------------------------------------------

    private static void registerExtractor(Api api) throws Exception {
        Object map = api.recipeMap("extractorRecipes");
        int count = 0;
        for (DiaperType type : DiaperType.values()) {
            // Void: unlimited fill levels, never recycled
            if (type.isVoid() || type.maxSolids() < 1) continue;
            api.add(
                map,
                Undergarment.create(type, DiaperDesign.byIndex(0), 0, 1, Undergarment.BOOSTER_NONE),
                new ItemStack[] { new ItemStack(LHItems.FECES, Math.min(64, LHConfig.extractorFecesPerMessiness)) },
                null,
                LHConfig.extractorEUt,
                LHConfig.extractorTicks,
                new String[] { "Any messy diaper works.",
                    "Feces: " + LHConfig.extractorFecesPerMessiness + " per messiness", "Destroys the diaper." });
            count++;
        }
        FMLLog.info("[LittleHorizons] Registered %d extractor recipes for diapers.", count);
        if (LHConfig.extractorFecesPerMessiness <= 0) return;
        for (int color = 0; color < ItemPacifier.COLOR_KEYS.length; color++) {
            api.add(
                map,
                usedPotty(color),
                new ItemStack[] { new ItemStack(LHItems.FECES, Math.min(64, LHConfig.extractorFecesPerMessiness)) },
                null,
                LHConfig.extractorEUt,
                LHConfig.extractorTicks,
                new String[] { "Any used Potty works.",
                    "Feces: " + LHConfig.extractorFecesPerMessiness + " per Messy use.", "Destroys the Potty." });
        }
    }

    // ---- Centrifuge: ammonia, fertilizer and recycled materials ----------------------------------------------------

    private static void registerCentrifuge(Api api) throws Exception {
        Object maps = api.centrifugeMaps();
        int singleBefore = api.recipeCount("centrifugeRecipes");
        int multiBefore = api.recipeCount("centrifugeNonCellRecipes");
        boolean haveCellulose = ItemLookup.cellulose(1) != null;
        boolean haveSheet = sheet(1) != null;
        if (!haveCellulose) {
            FMLLog.warning(
                "[LittleHorizons] Cellulose item '%s' not found (config celluloseItem), the centrifuge gives no cellulose.",
                LHConfig.celluloseItem);
        }
        if (!haveSheet) FMLLog.warning("[LittleHorizons] Polyethylene Sheet not found, the plastic diaper gives none.");

        int count = 0;
        for (DiaperType type : DiaperType.values()) {
            if (type.isVoid()) continue; // has its own NEI example
            int solids = Math.min(1, type.maxSolids());
            List<ItemStack> outputs = centrifugeOutputs(type, solids);
            FluidStack ammonia = LHConfig.centrifugeAmmoniaPerWetness > 0
                ? api.ammonia(LHConfig.centrifugeAmmoniaPerWetness)
                : null;
            if (outputs.isEmpty() && ammonia == null) continue;
            api.add(
                maps,
                Undergarment.create(type, DiaperDesign.byIndex(0), 1, solids, Undergarment.BOOSTER_NONE),
                outputs.toArray(new ItemStack[0]),
                ammonia,
                LHConfig.centrifugeEUt,
                LHConfig.centrifugeTicks,
                new String[] { "Any filled diaper works.", "Output scales with fill.", "Destroys the diaper." });
            count++;
        }
        FMLLog.info("[LittleHorizons] Registered %d centrifuge recipes for filled diapers.", count);

        if (LHConfig.puddleAmmonia > 0) {
            int toolCount = 0;
            for (ItemCleaningTool tool : new ItemCleaningTool[] { LHItems.RAG, LHItems.MOP }) {
                int max = tool.getMaxDamage();
                for (int d = 1; d <= max; d++) {
                    api.addTool(
                        maps,
                        new ItemStack(tool, 1, d),
                        null,
                        new ItemStack(tool, 1, 0),
                        api.ammonia((long) d * LHConfig.puddleAmmonia),
                        LHConfig.centrifugeEUt,
                        LHConfig.centrifugeTicks,
                        d == 1
                            ? new String[] { "Cleans any soaked tool.",
                                "Ammonia: " + LHConfig.puddleAmmonia + " L per puddle.", "Keeps the tool." }
                            : null);
                    toolCount++;
                }
            }
            FMLLog.info("[LittleHorizons] Registered %d centrifuge recipes for cleaning tools.", toolCount);

            net.minecraft.item.Item padItem = net.minecraft.item.Item.getItemFromBlock(LHBlocks.UNDERPAD);
            if (padItem != null) {
                for (int d = 1; d <= BlockUnderpad.MAX_STAIN; d++) {
                    api.addTool(
                        maps,
                        new ItemStack(padItem, 1, d),
                        null,
                        new ItemStack(padItem, 1, 0),
                        api.ammonia((long) d * LHConfig.puddleAmmonia),
                        LHConfig.centrifugeEUt,
                        LHConfig.centrifugeTicks,
                        d == 1
                            ? new String[] { "Cleans a stained Underpad.",
                                "Ammonia: " + LHConfig.puddleAmmonia + " L per stain level.", "Keeps the Underpad." }
                            : null);
                }
                FMLLog
                    .info("[LittleHorizons] Registered %d centrifuge recipes for Underpads.", BlockUnderpad.MAX_STAIN);
            }
        }

        // Spin-dry soaked cloth diapers & Pull-Ups (removes the soaked NBT tag without destroying the diaper).
        int dryCount = 0;
        for (DiaperType type : DiaperType.values()) {
            if (type.plastic) continue;
            for (DiaperDesign design : DiaperDesign.all()) {
                boolean showNei = design.id.equals(DiaperDesign.PLAIN_ID);
                // NBT-sensitive: all motives share one meta value, so a damage match would always give plain.
                api.addFull(
                    maps,
                    new ItemStack[] { Undergarment.createSoaked(type, design) },
                    0,
                    null,
                    new ItemStack[] { Undergarment.createClean(type, design) },
                    16,
                    100,
                    showNei ? new String[] { "Spin-dries soaked diaper.", "Keeps type & motive." } : null);
                dryCount++;
            }
        }
        FMLLog.info("[LittleHorizons] Registered %d centrifuge spin-dry recipes for soaked diapers.", dryCount);
        FMLLog.info(
            "[LittleHorizons] Recipes added to the Centrifuge: %d, to the Industrial Centrifuge: %d.",
            api.recipeCount("centrifugeRecipes") - singleBefore,
            api.recipeCount("centrifugeNonCellRecipes") - multiBefore);
    }

    /** Items from one diaper of that type with that much messiness: feces and recycled materials. */
    static List<ItemStack> centrifugeOutputs(DiaperType type, int solids) {
        List<ItemStack> outputs = new ArrayList<ItemStack>();
        int factor = type.materialFactor();
        if (solids > 0 && LHConfig.centrifugeFecesPerMessiness > 0) {
            outputs.add(new ItemStack(LHItems.FECES, Math.min(64, solids * LHConfig.centrifugeFecesPerMessiness)));
        }
        if (type.plastic) {
            if (type.centrifugeCellulose() > 0) addIfPresent(outputs, ItemLookup.cellulose(type.centrifugeCellulose()));
            if (type.centrifugeSheets() > 0) addIfPresent(outputs, sheet(type.centrifugeSheets()));
            addIfPresent(outputs, centrifugeAbsorber(type));
            return outputs;
        }
        ItemStack woven = LHRecipes.wovenCotton();
        if (woven != null) {
            woven = woven.copy();
            woven.stackSize = factor;
            outputs.add(woven);
        }
        if (!type.isPullUp()) outputs.add(new ItemStack(net.minecraft.init.Blocks.wool, factor, 0));
        return outputs;
    }

    private static void addIfPresent(List<ItemStack> list, ItemStack stack) {
        if (stack != null) list.add(stack);
    }

    /** What is left of the absorber: sodium (SAP) or the polymer one tier below (Night, Nano). Null = nothing. */
    private static ItemStack centrifugeAbsorber(DiaperType type) {
        int factor = type.materialFactor();
        if (type.isSap() && LHConfig.centrifugeSapSodium > 0) {
            return firstOre("dustSodium", factor * LHConfig.centrifugeSapSodium);
        }
        if (type.isNight() && LHConfig.centrifugeNightPolymer > 0) {
            return new ItemStack(LHItems.SAP_POWDER, factor * LHConfig.centrifugeNightPolymer);
        }
        if (type.isNano() && LHConfig.centrifugeNanoPolymer > 0) {
            return new ItemStack(LHItems.SURFACE_CROSSLINKED_SAP, factor * LHConfig.centrifugeNanoPolymer);
        }
        return null;
    }

    // ---- Ore Washer: wash a used diaper like in a cauldron ---------------------------------------------------

    /**
     * Used diaper + water gives the clean diaper (same type and design, washed state) and, like the cauldron, feces
     * per messiness. Registered is one NEI example per type, the machines get theirs from {@link DiaperRecipeLookup}.
     */
    private static void registerWasher(Api api) throws Exception {
        Object map = api.recipeMap("oreWasherRecipes");
        DiaperDesign plain = DiaperDesign.byIndex(0);
        int count = 0;
        for (DiaperType type : DiaperType.values()) {
            if (type.plastic) continue; // Plastic diapers are disposable and cannot be washed.
            // One generic recipe for NEI only (fake: no machine uses it): any used cloth diaper -> soaked + feces.
            api.addFake(
                map,
                new ItemStack[] { Undergarment.create(type, plain, 1, 1, false) },
                new Object[] { new FluidStack(FluidRegistry.WATER, LHConfig.washerWaterLiters) },
                new ItemStack[] { Undergarment.createSoaked(type, plain), new ItemStack(LHItems.FECES, 1) },
                LHConfig.washerEUt,
                LHConfig.washerTicks,
                new String[] { "Any used cloth diaper.", "Result: soaked (dry it).", "Feces: 1 per messiness." });
            count++;
        }
        FMLLog.info("[LittleHorizons] Registered %d ore washer recipes for diapers.", count);
        registerToolWasher(
            api,
            map,
            LHConfig.washerWaterLiters,
            LHConfig.washerEUt,
            LHConfig.washerTicks,
            "ore washer");
    }

    // ---- Simple Washer (and the Simple Wash mode of the Steam Washer): fast, no feces -----------------------------

    private static void registerSimpleWasher(Api api) throws Exception {
        if (!LHConfig.simpleWasherRecipe) return;
        Object map = api.recipeMap("simpleWasherRecipes");
        DiaperDesign plain = DiaperDesign.byIndex(0);
        int count = 0;
        for (DiaperType type : DiaperType.values()) {
            if (type.plastic) continue; // Plastic diapers are disposable and cannot be washed.
            api.addFake(
                map,
                new ItemStack[] { Undergarment.create(type, plain, 1, 1, false) },
                new Object[] { new FluidStack(FluidRegistry.WATER, LHConfig.simpleWasherWaterLiters) },
                new ItemStack[] { Undergarment.createSoaked(type, plain) },
                LHConfig.simpleWasherEUt,
                LHConfig.simpleWasherTicks,
                new String[] { "Any used cloth diaper.", "Result: soaked (dry it).", "Quick, but no feces." });
            count++;
        }
        FMLLog.info("[LittleHorizons] Registered %d simple washer recipes for diapers.", count);
        registerToolWasher(
            api,
            map,
            LHConfig.simpleWasherWaterLiters,
            LHConfig.simpleWasherEUt,
            LHConfig.simpleWasherTicks,
            "simple washer");
    }

    /** Washes soaked Rag and Mop items back to 100% clean (damage 0) in Ore Washer or Simple Washer. */
    private static void registerToolWasher(Api api, Object map, int waterLiters, int eut, int ticks, String label)
        throws Exception {
        int count = 0;
        FluidStack water = new FluidStack(FluidRegistry.WATER, waterLiters);
        for (ItemCleaningTool tool : new ItemCleaningTool[] { LHItems.RAG, LHItems.MOP }) {
            api.addFake(
                map,
                new ItemStack[] { new ItemStack(tool, 1, OreDictionary.WILDCARD_VALUE) },
                new Object[] { water },
                new ItemStack[] { new ItemStack(tool, 1, 0) },
                eut,
                ticks,
                new String[] { "Any soaked tool.", "Result: clean (100%)." });
            int max = tool.getMaxDamage();
            for (int d = 1; d <= max; d++) {
                api.addTool(
                    map,
                    new ItemStack(tool, 1, d),
                    new Object[] { water },
                    new ItemStack(tool, 1, 0),
                    null,
                    eut,
                    ticks,
                    null);
                count++;
            }
        }
        FMLLog.info("[LittleHorizons] Registered %d %s recipes for cleaning tools.", count, label);

        net.minecraft.item.Item padItem = net.minecraft.item.Item.getItemFromBlock(LHBlocks.UNDERPAD);
        if (padItem != null) {
            api.addFake(
                map,
                new ItemStack[] { new ItemStack(padItem, 1, OreDictionary.WILDCARD_VALUE) },
                new Object[] { water },
                new ItemStack[] { new ItemStack(padItem, 1, 0) },
                eut,
                ticks,
                new String[] { "Any stained Underpad.", "Result: clean Underpad." });
            for (int d = 1; d <= BlockUnderpad.MAX_STAIN; d++) {
                api.addTool(
                    map,
                    new ItemStack(padItem, 1, d),
                    new Object[] { water },
                    new ItemStack(padItem, 1, 0),
                    null,
                    eut,
                    ticks,
                    null);
            }
            FMLLog.info("[LittleHorizons] Registered %d %s recipes for Underpads.", BlockUnderpad.MAX_STAIN, label);
        }
    }

    // ---- Assembler: two clean diapers -> double diaper -----------------------------------------------------------

    private static void registerAssembler(Api api) throws Exception {
        Object map = api.recipeMap("assemblerRecipes");
        int count = 0;
        List<DiaperDesign> allDesigns = DiaperDesign.all();
        DiaperDesign plain = DiaperDesign.byIndex(0);
        for (DiaperType type : DiaperType.values()) {
            DiaperType doubleType = type.doubleVariant();
            if (doubleType == null) continue;
            // Every clean diaper (freshly crafted or washed) shares the exact same canonical NBT; two diapers with the
            // same motive keep that motive, two different motives produce a plain double diaper.
            int designs = allDesigns.size();
            for (int a = 0; a < designs; a++) {
                for (int b = a; b < designs; b++) {
                    ItemStack inA = Undergarment.createClean(type, allDesigns.get(a));
                    ItemStack inB = Undergarment.createClean(type, allDesigns.get(b));
                    ItemStack out = Undergarment.createClean(doubleType, a == b ? allDesigns.get(a) : plain);
                    String[] desc = null;
                    if (a == 0 && b == 0) {
                        desc = type.plastic
                            ? new String[] { "Two clean diapers + Glue.", "Same motive: kept.", "Different: plain." }
                            : new String[] { "Two clean diapers + String.", "Same motive: kept.", "Different: plain." };
                    }
                    if (type.plastic) {
                        Object glue = LHConfig.doublePlasticGlueLiters > 0
                            ? api.glueInput(LHConfig.doublePlasticGlueLiters)
                            : null;
                        api.addFull(
                            map,
                            new ItemStack[] { inA, inB },
                            0,
                            glue != null ? new Object[] { glue } : null,
                            new ItemStack[] { out },
                            type.assemblerEUt(),
                            type.assemblerTicks(),
                            desc);
                    } else {
                        ItemStack[] ins = LHConfig.doubleClothString > 0
                            ? new ItemStack[] { inA, inB,
                                new ItemStack(net.minecraft.init.Items.string, LHConfig.doubleClothString) }
                            : new ItemStack[] { inA, inB };
                        api.add(
                            map,
                            ins,
                            new ItemStack[] { out },
                            null,
                            LHConfig.assemblerEUt,
                            LHConfig.assemblerTicks,
                            desc);
                    }
                    count++;
                }
            }
        }
        FMLLog.info("[LittleHorizons] Registered %d assembler recipes for double diapers.", count);

        // Pull-Up: saves 1 Woven Cotton over Crafting Table (16 EU/t, 3 s).
        if (LHRecipes.pullUpInputs != null) {
            api.addPlain(
                map,
                LHRecipes.pullUpInputs,
                null,
                new ItemStack[] { Undergarment.createClean(DiaperType.PULL_UP, plain) },
                null,
                null,
                16,
                60);
            FMLLog.info("[LittleHorizons] Registered the pull-up assembler recipe.");
        }

        // Cloth Diaper: cheaper than the crafting recipe (1 woven cotton instead of 3).
        if (LHRecipes.clothDiaperInputs != null) {
            api.addPlain(
                map,
                LHRecipes.clothDiaperInputs,
                null,
                new ItemStack[] { Undergarment.createClean(DiaperType.CLOTH, plain) },
                null,
                null,
                LHConfig.assemblerEUt,
                LHConfig.assemblerTicks);
            FMLLog.info("[LittleHorizons] Registered the cloth diaper assembler recipe.");
        }

        // Plastic Diaper: no crafting recipe, the Assembler makes it.
        if (LHRecipes.plasticDiaperInputs != null) {
            Object glue = LHConfig.plasticDiaperGlueLiters > 0 ? api.glueInput(LHConfig.plasticDiaperGlueLiters) : null;
            if (LHConfig.plasticDiaperGlueLiters > 0 && glue == null) {
                FMLLog.warning("[LittleHorizons] No glue fluid found: no plastic diaper assembler recipe.");
                return;
            }
            api.addPlain(
                map,
                LHRecipes.plasticDiaperInputs,
                glue != null ? new Object[] { glue } : null,
                new ItemStack[] { Undergarment.createClean(DiaperType.PLASTIC, plain) },
                null,
                null,
                LHConfig.assemblerEUt,
                LHConfig.assemblerTicks);
            FMLLog.info("[LittleHorizons] Registered the plastic diaper assembler recipe.");
        }
    }

    // ---- Designs: Printer (diaper + dye + circuit) --------------------------------------------------------------

    /**
     * Printer: clean plain diaper + dye + circuit (= position of the design in NEI, the same for all types).
     * Registered for diapers without booster; {@link DiaperRecipeLookup} derives the boosted ones from these.
     */
    private static void registerDiaperPrinting(Api api) throws Exception {
        Object printer = api.recipeMap("printerRecipes");
        int count = 0;
        for (DiaperType type : DiaperType.values()) {
            for (DiaperDesign design : DiaperDesign.all()) {
                MotiveColors.Entry entry = MotiveColors.of(design);
                if (entry == null) continue; // the plain diaper
                String fluidName = (type.plastic ? "dye.chemical." : "dye.watermixed.")
                    + MotiveColors.dye(entry.printerDye).fluidSuffix;
                FluidStack dye = fluid(fluidName, LHConfig.printerDyeLiters);
                if (dye == null) {
                    FMLLog.warning("[LittleHorizons] Dye fluid '%s' not found, no printer recipe.", fluidName);
                    continue;
                }
                api.addPrinter(
                    printer,
                    Undergarment.createClean(type, DiaperDesign.byIndex(0)),
                    design.index(),
                    dye,
                    Undergarment.createClean(type, design),
                    LHConfig.printerEUt,
                    LHConfig.printerTicks,
                    PRINTER_HINT);
                count++;
            }
        }
        FMLLog.info("[LittleHorizons] Registered %d printer recipes for diapers.", count);
    }

    /** GregTech bleaches wool with 50 L Chlorine at the same power and time. */
    static final int BLEACH_CHLORINE_LITERS = 100;
    static final int BLEACH_EUT = 2;
    static final int BLEACH_TICKS = 400;

    /**
     * Chemical Bath: printed diaper + Chlorine = plain diaper. One NEI page per type that cycles through the designs.
     * It also makes the machines accept the diapers, the recipes themselves come from {@link DiaperRecipeLookup}.
     */
    private static void registerDiaperBleaching(Api api) throws Exception {
        Object bath = api.recipeMap("chemicalBathRecipes");
        for (DiaperType type : DiaperType.values()) {
            ItemStack[] printed = new ItemStack[DiaperDesign.all()
                .size() - 1];
            for (int i = 0; i < printed.length; i++) {
                printed[i] = Undergarment.createClean(type, DiaperDesign.byIndex(i + 1));
            }
            api.addBleachingPage(bath, printed, Undergarment.createClean(type, DiaperDesign.byIndex(0)));
        }
        FMLLog.info("[LittleHorizons] Registered the Chemical Bath recipes for printed diapers.");
    }

    /** Chemical Bath: every design of a piece of clothing + Chlorine = the plain white one, on one NEI page. */
    private static void registerClothesBleaching(Api api, net.minecraft.item.Item item, int designs) throws Exception {
        Object bath = api.recipeMap("chemicalBathRecipes");
        ItemStack[] printed = new ItemStack[designs - 1];
        for (int i = 0; i < printed.length; i++) {
            printed[i] = new ItemStack(item, 1, i + 1);
            api.addFull(
                bath,
                new ItemStack[] { printed[i] },
                0,
                new Object[] { api.chlorine(BLEACH_CHLORINE_LITERS) },
                new ItemStack[] { new ItemStack(item, 1, 0) },
                BLEACH_EUT,
                BLEACH_TICKS,
                null);
        }
        api.addBleachingPage(bath, printed, new ItemStack(item, 1, 0));
    }

    /**
     * Assembler: plain diaper + motive + (String for cloth, Glue for plastic) + circuit. Motives can no longer be made,
     * these
     * hidden recipes only use up what players still have.
     */
    private static void registerOldMotives(Api api) throws Exception {
        Object assembler = api.recipeMap("assemblerRecipes");
        Object glue = api.glueInput(LHConfig.motiveGlueLiters);
        for (DiaperType type : DiaperType.values()) {
            if (type.plastic && glue == null) continue;
            for (DiaperDesign design : DiaperDesign.all()) {
                MotiveColors.Entry entry = MotiveColors.of(design);
                if (entry == null) continue;
                ItemStack motive = new ItemStack(
                    type.plastic ? LHItems.MOTIVE_PLASTIC : LHItems.MOTIVE_CLOTH,
                    1,
                    entry.dye);
                ItemStack in = Undergarment.createClean(type, DiaperDesign.byIndex(0));
                ItemStack string = new ItemStack(net.minecraft.init.Items.string, type.isPullUp() ? 2 : 4);
                api.addFull(
                    assembler,
                    type.plastic ? new ItemStack[] { motive, in } : new ItemStack[] { motive, in, string },
                    entry.circuit,
                    type.plastic ? new Object[] { glue } : null,
                    new ItemStack[] { Undergarment.createClean(type, design) },
                    LHConfig.assemblerEUt,
                    LHConfig.assemblerTicks + 20,
                    null);
            }
        }
    }

    /** Plain White Onesie from cloth in the Assembler, and the designs in the Printer. */
    private static void registerOnesies(Api api) throws Exception {
        ItemStack cloth = LHRecipes.wovenCotton();
        if (cloth != null) {
            cloth.stackSize = 5;
            api.addFull(
                api.recipeMap("assemblerRecipes"),
                new ItemStack[] { cloth, new ItemStack(net.minecraft.init.Items.string, 1) },
                1,
                null,
                new ItemStack[] { new ItemStack(LHItems.ONESIE, 1, 0) },
                LHConfig.assemblerEUt,
                LHConfig.assemblerTicks,
                new String[0]);
            FMLLog.info("[LittleHorizons] Registered the assembler recipe for the Plain White Onesie.");
        }
        registerClothesPrinting(api, LHItems.ONESIE, OnesieDesign.count());
        registerClothesBleaching(api, LHItems.ONESIE, OnesieDesign.count());
    }

    /** Mittens, Booties, Grippy Socks and Bonnet: made and printed like the onesie, one Woven Cotton less each. */
    private static void registerBabyClothes(Api api) throws Exception {
        ItemStack string = new ItemStack(net.minecraft.init.Items.string, 1);
        ItemStack wool = new ItemStack(net.minecraft.init.Blocks.wool, 1, 0);
        ItemStack wool2 = new ItemStack(net.minecraft.init.Blocks.wool, 2, 0);
        addClothesAssembler(api, LHItems.MITTENS, 1, 2, wool, string);
        addClothesAssembler(api, LHItems.BOOTIES, 1, 3, wool2, string);
        addClothesAssembler(api, LHItems.GRIPPY_SOCKS, 1, 4, firstOre("plateRubber", 1), string);
        addClothesAssembler(api, LHItems.BONNET, 2, 5, new ItemStack(net.minecraft.init.Items.string, 2));
        net.minecraft.item.Item[] clothes = { LHItems.MITTENS, LHItems.BOOTIES, LHItems.GRIPPY_SOCKS, LHItems.BONNET };
        for (net.minecraft.item.Item item : clothes) {
            registerClothesPrinting(api, item, ClothesDesign.COUNT);
            registerClothesBleaching(api, item, ClothesDesign.COUNT);
        }
        FMLLog.info("[LittleHorizons] Registered the recipes for Mittens, Booties, Grippy Socks and Bonnets.");
    }

    /** Unpackager: the plain packs for NEI; designs and opened packs come from {@link DiaperRecipeLookup}. */
    private static void registerDiaperPacks(Api api) throws Exception {
        DiaperDesign plain = DiaperDesign.byIndex(0);
        for (DiaperType type : DiaperType.values()) {
            ItemStack pack = ItemDiaperPack.create(type, plain);
            api.addFull(
                api.recipeMap("unpackagerRecipes"),
                new ItemStack[] { pack },
                0,
                null,
                new ItemStack[] { ItemDiaperPack.diapers(pack, ItemDiaperPack.SIZE) },
                LHConfig.unpackagerEUt,
                LHConfig.unpackagerTicks,
                new String[0]);
        }
        FMLLog.info("[LittleHorizons] Registered the Unpackager recipes for Diaper Packs.");
    }

    private static void addClothesAssembler(Api api, net.minecraft.item.Item item, int cotton, int circuit,
        ItemStack... others) throws Exception {
        ItemStack cloth = LHRecipes.wovenCotton();
        if (cloth == null) return;
        cloth = cloth.copy();
        cloth.stackSize = cotton;
        ItemStack[] inputs = new ItemStack[others.length + 1];
        inputs[0] = cloth;
        for (int i = 0; i < others.length; i++) {
            if (others[i] == null) return;
            inputs[i + 1] = others[i];
        }
        api.addFull(
            api.recipeMap("assemblerRecipes"),
            inputs,
            circuit,
            null,
            new ItemStack[] { new ItemStack(item, 1, 0) },
            LHConfig.assemblerEUt,
            LHConfig.assemblerTicks,
            new String[0]);
    }

    /**
     * Printer: plain white clothing + dye + circuit (number of the design). The machine adds the circuit of its circuit
     * slot to
     * the item inputs, so the circuit is a normal second input although the Printer has one input slot. NEI's Printer
     * page has no place for a second input and would draw it on top of the first one. So the real recipe is hidden, and
     * NEI shows a copy that no machine uses, with the circuit only in the data slot (the special item).
     */
    private static void registerClothesPrinting(Api api, net.minecraft.item.Item item, int designs) throws Exception {
        Object printer = api.recipeMap("printerRecipes");
        int count = 0;
        for (int design = 1; design < designs; design++) {
            Object dye = api.eitherFluid(
                fluid("dye.watermixed." + OnesieDesign.dye(design), ONESIE_DYE_LITERS),
                fluid("dye.chemical." + OnesieDesign.dye(design), ONESIE_DYE_LITERS));
            if (dye == null) {
                FMLLog.warning("[LittleHorizons] No dye for the clothes design '%s'.", OnesieDesign.key(design));
                continue;
            }
            api.addPrinter(
                printer,
                new ItemStack(item, 1, 0),
                design,
                dye,
                new ItemStack(item, 1, design),
                ONESIE_PRINT_EUT,
                ONESIE_PRINT_TICKS,
                PRINTER_HINT);
            count++;
        }
        FMLLog.info("[LittleHorizons] Registered %d printer recipes for %s.", count, item.getUnlocalizedName());
    }

    private static final String[] PRINTER_HINT = { "Set the circuit in the", "machine's circuit slot." };

    /** What GregTech's Printer takes to dye one item. */
    private static final int ONESIE_DYE_LITERS = 144;
    private static final int ONESIE_PRINT_EUT = 16;
    private static final int ONESIE_PRINT_TICKS = 200;

    private static FluidStack fluid(String name, int amount) {
        net.minecraftforge.fluids.Fluid fluid = FluidRegistry.getFluid(name);
        return fluid == null ? null : new FluidStack(fluid, amount);
    }

    // ---- Feces: methane (Fluid Extractor) and fertilizer (Chemical Reactor) -------------------------------------

    private static void registerFeces(Api api) throws Exception {
        ItemStack feces = new ItemStack(LHItems.FECES, 1);

        if (LHConfig.fecesMethane > 0) {
            api.addPlain(
                api.recipeMap("fluidExtractionRecipes"),
                new ItemStack[] { feces.copy() },
                null,
                null,
                null,
                api.methane(LHConfig.fecesMethane),
                LHConfig.extractorEUt,
                LHConfig.extractorTicks);
            FMLLog.info("[LittleHorizons] Registered the feces -> methane fluid extractor recipe.");
        }

        if (LHConfig.reactorRecipe) {
            ItemStack ash = ItemLookup.find("gregtech:gt.metaitem.01:2815", 3); // Ashes, as in the wish list
            if (ash == null) {
                List<ItemStack> ores = OreDictionary.getOres("dustAsh");
                if (!ores.isEmpty()) {
                    ash = ores.get(0)
                        .copy();
                    ash.stackSize = 3;
                }
            }
            ItemStack fertilizer = ItemLookup.fertilizer(1);
            if (ash == null || fertilizer == null) {
                FMLLog.warning(
                    "[LittleHorizons] No chemical reactor recipe for feces: ash=%s, fertilizer=%s",
                    ash != null,
                    fertilizer != null);
            } else {
                api.addPlain(
                    api.reactorMaps(),
                    new ItemStack[] { feces.copy(), ash },
                    new FluidStack[] { new FluidStack(FluidRegistry.WATER, LHConfig.reactorWaterLiters) },
                    new ItemStack[] { fertilizer },
                    null,
                    null,
                    LHConfig.reactorEUt,
                    LHConfig.reactorTicks);
                FMLLog.info(
                    "[LittleHorizons] Registered the feces + ash + water -> fertilizer recipe (Chemical Reactor, Large Chemical Reactor).");
            }
        }
    }

    // ---- Care items: Baby Powder (Macerator), Rash Cream (MV Mixer),
    // Wet Wipes (Assembler), Baby Bottle refill (Assembler), Mold (Pacifier) & Pacifiers ----------------------

    /**
     * Cellulose Pulp. Paper and Plant Balls themselves must not be Macerator inputs: GregTech already macerates Paper
     * (its plate of the material Paper) to Chad, and GTNH macerates 2 Plant Balls to Macerated Plantmass. Those recipes
     * are registered earlier and win.
     */
    private static void registerCellulosePulp(Api api) throws Exception {
        if (ItemLookup.cellulose(1) == null) return;
        // Macerator: 1 Chad (GregTech's dust of Paper) -> 1 Cellulose Pulp (2 EU/t, 5 s).
        ItemStack chad = firstOre(LHRecipes.CHAD_ORE, 1);
        if (chad != null) {
            api.addPlain(
                api.recipeMap("maceratorRecipes"),
                new ItemStack[] { chad },
                null,
                new ItemStack[] { ItemLookup.cellulose(1) },
                null,
                null,
                2,
                100);
        }
        // Chemical Bath: 1 Plant Ball + 100 L Water -> 12 Cellulose Pulp (2 EU/t, 5 s). The Mortar only gives 8.
        ItemStack plantBall = ItemLookup.find("gregtech:gt.metaitem.02:32020", 1);
        if (plantBall != null) {
            api.addPlain(
                api.recipeMap("chemicalBathRecipes"),
                new ItemStack[] { plantBall },
                new FluidStack[] { new FluidStack(FluidRegistry.WATER, 100) },
                new ItemStack[] { ItemLookup.cellulose(12) },
                null,
                null,
                2,
                100);
        }
        // HV Chemical Reactor and Large Chemical Reactor: 8 Wood Pulp + 3 Sodium Hydroxide Dust -> 32 Cellulose Pulp
        // (480 EU/t, 10 s). No other reactor recipe of GregTech or the pack uses these two dusts together.
        boolean woodPulp = firstOre("dustWood", 1) != null && firstOre("dustSodiumHydroxide", 1) != null;
        if (woodPulp) {
            api.addOre(
                api.reactorMaps(),
                new Object[] { new Object[] { "dustWood", 8 }, new Object[] { "dustSodiumHydroxide", 3 } },
                null,
                new ItemStack[] { ItemLookup.cellulose(32) },
                480,
                200);
        }
        FMLLog.info(
            "[LittleHorizons] Cellulose Pulp recipes: Chad in the Macerator=%s, Plant Ball in the Chemical Bath=%s, Wood Pulp in the Chemical Reactor=%s.",
            chad != null,
            plantBall != null,
            woodPulp);
    }

    /**
     * Filling a Baby Bowl in the LV Mixer with the ingredients of the Crafting Table recipe. Carrot is part of
     * Vegetables and Porridge part of Sweet Porridge, so the circuit says how many different ingredients there are.
     */
    private static void registerBabyFood(Api api) throws Exception {
        int recipes = 0;
        for (BabyFoodSort sort : BabyFoodSort.values()) {
            if (!sort.isCraftable()) continue;
            Map<Object, Integer> amounts = new LinkedHashMap<Object, Integer>();
            for (Object ingredient : sort.ingredients) {
                Integer before = amounts.get(ingredient);
                amounts.put(ingredient, before == null ? 1 : before + 1);
            }
            List<Object> inputs = new ArrayList<Object>();
            for (Map.Entry<Object, Integer> entry : amounts.entrySet()) {
                // An ItemStack has no equals(), so only ore names are ever counted together.
                inputs.add(
                    entry.getKey() instanceof ItemStack ? ((ItemStack) entry.getKey()).copy()
                        : new Object[] { entry.getKey(), entry.getValue() });
            }
            inputs.add(new ItemStack(LHItems.BABY_BOWL, 1, ItemBabyBowl.MAX_SIPS));
            api.addOre(
                api.mixerMaps(),
                inputs.toArray(),
                amounts.size(),
                null,
                new ItemStack[] { sort.createFull() },
                16,
                100);
            recipes++;
        }
        FMLLog.info("[LittleHorizons] Registered %d LV Mixer and Industrial Mixer recipes for the Baby Bowl.", recipes);
    }

    private static void registerCareRecipes(Api api) throws Exception {
        // 1) Baby Powder in Macerator: 1 Talc or 1 Flour -> 2 Baby Powder (2 EU/t, 5 s).
        Object macerator = api.recipeMap("maceratorRecipes");
        int powderCount = 0;
        for (String ore : new String[] { "dustTalc", "dustWheat" }) {
            ItemStack in = firstOre(ore, 1);
            if (in == null) continue;
            api.addPlain(
                macerator,
                new ItemStack[] { in },
                null,
                new ItemStack[] { new ItemStack(LHItems.BABY_POWDER, 2) },
                null,
                null,
                2,
                100);
            powderCount++;
        }
        FMLLog.info("[LittleHorizons] Registered %d macerator recipe(s) for Baby Powder.", powderCount);

        registerCellulosePulp(api);

        // 1b) Fill Baby Powder Tin in LV Canning Machine: 1 empty Baby Powder Tin + 32 Baby Powder -> full (32/32).
        Object canner = api.recipeMap("cannerRecipes");
        if (canner != null) {
            api.addPlain(
                canner,
                new ItemStack[] {
                    new ItemStack(LHItems.BABY_POWDER_TIN, 1, com.littlehorizons.mod.items.ItemBabyPowderTin.MAX_USES),
                    new ItemStack(LHItems.BABY_POWDER, com.littlehorizons.mod.items.ItemBabyPowderTin.MAX_USES) },
                null,
                new ItemStack[] { new ItemStack(LHItems.BABY_POWDER_TIN, 1, 0) },
                null,
                null,
                4,
                60);
            FMLLog.info("[LittleHorizons] Registered LV Canning Machine recipe for Baby Powder Tin (32x Baby Powder).");
        }

        // 2) Diaper Rash Cream in MV Mixer: 8 Zincite Dust (GregTech) + 4 Canola Flower + 1000 L Lubricant -> 1 Diaper
        // Rash Cream.
        ItemStack zincite = firstOre("dustZincite", 8);
        ItemStack canola = findCanolaFlower();
        FluidStack lubricant = fluid("lubricant", 1000);
        if (zincite != null && canola != null && lubricant != null) {
            canola = canola.copy();
            canola.stackSize = 4;
            api.addPlain(
                api.mixerMaps(),
                new ItemStack[] { zincite, canola },
                new FluidStack[] { lubricant },
                new ItemStack[] { new ItemStack(LHItems.RASH_CREAM, 1) },
                null,
                null,
                120,
                200);
            FMLLog.info("[LittleHorizons] Registered MV Mixer and Industrial Mixer recipe for Diaper Rash Cream.");
        } else {
            FMLLog.warning(
                "[LittleHorizons] No Diaper Rash Cream recipe: dustZincite=%s, lubricant=%s",
                zincite != null,
                lubricant != null);
        }

        registerBabyFood(api);

        Object assembler = api.recipeMap("assemblerRecipes");

        // 4) Wet Wipes in LV Assembler: Woven Cotton + 100 L Water -> 6 Wet Wipes; 2 Paper + 100 L Water -> 3 Wet
        // Wipes.
        FluidStack water100 = new FluidStack(FluidRegistry.WATER, 100);
        ItemStack woven = LHRecipes.wovenCotton();
        if (woven != null) {
            api.addPlain(
                assembler,
                new ItemStack[] { woven },
                new FluidStack[] { water100 },
                new ItemStack[] { new ItemStack(LHItems.WET_WIPES, 6) },
                null,
                null,
                16,
                80);
        }
        api.addPlain(
            assembler,
            new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 2) },
            new FluidStack[] { water100 },
            new ItemStack[] { new ItemStack(LHItems.WET_WIPES, 3) },
            null,
            null,
            16,
            80);
        FMLLog.info("[LittleHorizons] Registered LV Assembler recipes for Wet Wipes.");

        // 4b) Diaper Cellulose Booster in LV Assembler: 2 Paper + 4 Cellulose Pulp -> 3 Boosters.
        ItemStack cotton = LHRecipes.naturaCotton();
        ItemStack cell4 = ItemLookup.cellulose(4);
        if (cell4 != null) {
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 2), cell4 },
                null,
                new ItemStack[] { new ItemStack(LHItems.DIAPER_BOOSTER, 3) },
                null,
                null,
                16,
                80);
            FMLLog.info("[LittleHorizons] Registered LV Assembler recipe for Diaper Cellulose Booster (3x).");
        } else if (woven != null && cotton != null) {
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 1), woven.copy(), cotton },
                null,
                new ItemStack[] { new ItemStack(LHItems.DIAPER_BOOSTER, 3) },
                null,
                null,
                16,
                80);
        }

        // 4c) Diaper Bag in LV Assembler: 1 Leather + 4 Woven Cotton -> 1 Diaper Bag (saves String, 1 Leather, 2
        // Woven Cotton).
        if (woven != null) {
            ItemStack fourWoven = woven.copy();
            fourWoven.stackSize = 4;
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.leather, 1), fourWoven },
                null,
                new ItemStack[] { new ItemStack(LHItems.DIAPER_BAG, 1) },
                null,
                null,
                16,
                100);
            FMLLog.info("[LittleHorizons] Registered LV Assembler recipe for Diaper Bag.");
        }

        // 4d) Underpad in LV Assembler: 3 Paper + 3 Natura Cotton + 3 Thin Polyethylene Sheet -> 5 Underpads.
        ItemStack pe3 = sheet(3);
        if (cotton != null && pe3 != null) {
            ItemStack cotton3 = cotton.copy();
            cotton3.stackSize = 3;
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 3), cotton3, pe3 },
                null,
                new ItemStack[] { new ItemStack(LHBlocks.UNDERPAD, 5) },
                null,
                null,
                16,
                100);
            FMLLog.info("[LittleHorizons] Registered LV Assembler recipe for Underpad (5x).");
        }

        // 6) Mold (Pacifier): copied in the Forming Press and recycled like GTNH's other steel molds.
        registerPacifierMold(api);

        // 7) Pacifier (Black) in the Fluid Solidifier: Mold (Pacifier) (not consumed) + 144 L Molten Rubber, 8 EU/t,
        // 50 ticks (2.5 s). Other colors: Chemical Reactor recoloring below.
        FluidStack moltenRubber = fluid("molten.rubber", 144);
        if (moltenRubber != null) {
            api.addPlain(
                api.recipeMap("fluidSolidifierRecipes"),
                new ItemStack[] { new ItemStack(LHItems.PACIFIER_CAST, 0) },
                new Object[] { moltenRubber },
                new ItemStack[] { new ItemStack(LHItems.PACIFIER, 1, 15) },
                null,
                null,
                8,
                50);
            FMLLog.info(
                "[LittleHorizons] Registered Fluid Solidifier recipe: Mold (Pacifier) + 144 L rubber -> Pacifier (Black).");
        }

        // 7a) The same from silicone in the Forming Press: Mold (Pacifier) (not consumed) + 1 Polydimethylsiloxane
        // Pulp,
        // 15 EU/t, 100 ticks (5 s), like GregTech's own Brick Dust + Ingot Mold recipe. 1 pulp is worth 144 L (9 pulp =
        // 1296 L).
        ItemStack pulp = siliconePulp(1);
        if (pulp != null) {
            api.addPlain(
                api.recipeMap("formingPressRecipes"),
                new ItemStack[] { pulp, new ItemStack(LHItems.PACIFIER_CAST, 0) },
                null,
                new ItemStack[] { new ItemStack(LHItems.PACIFIER, 1, 15) },
                null,
                null,
                15,
                100);
            FMLLog.info(
                "[LittleHorizons] Registered Forming Press recipe: Mold (Pacifier) + 1 Polydimethylsiloxane Pulp -> Pacifier (Black).");
        } else {
            FMLLog.warning("[LittleHorizons] No silicone Pacifier recipe: Polydimethylsiloxane Pulp not found.");
        }

        // 7b) Pacifier recoloring in the LV and the Large Chemical Reactor: Pacifier (color A) + 1 dye (OreDict, color
        // B != A)
        // -> Pacifier (color B), 30 EU/t, 100 ticks (5 s). No same-color recipes.
        Object reactorMaps = api.reactorMaps();
        int dyeRecipes = 0;
        for (int from = 0; from < ItemPacifier.DYE_ORES.length; from++) {
            for (int to = 0; to < ItemPacifier.DYE_ORES.length; to++) {
                if (from == to) continue;
                api.addOre(
                    reactorMaps,
                    new Object[] { new ItemStack(LHItems.PACIFIER, 1, from),
                        new Object[] { ItemPacifier.DYE_ORES[to], 1 } },
                    null,
                    new ItemStack[] { new ItemStack(LHItems.PACIFIER, 1, to) },
                    30,
                    100);
                dyeRecipes++;
            }
        }
        FMLLog.info(
            "[LittleHorizons] Registered %d Pacifier recoloring recipes (Chemical Reactor, Large Chemical Reactor).",
            dyeRecipes);

        // 8) Plastic Pants in LV Assembler: 7 Rubber Sheet + 144 L Glue -> 1 Plastic Pants (30 EU/t, 5 s).
        ItemStack rubber7 = firstOre("plateRubber", 7);
        Object glue144 = api.glueInput(144);
        if (rubber7 != null && glue144 != null) {
            api.addPlain(
                assembler,
                new ItemStack[] { rubber7 },
                new Object[] { glue144 },
                new ItemStack[] { new ItemStack(LHItems.PLASTIC_PANTS, 1) },
                null,
                null,
                30,
                100);
            FMLLog.info("[LittleHorizons] Registered LV Assembler recipe for Plastic Pants.");
        }

        // 9) Lockable Plastic Pants in LV Assembler: 1 Plastic Pants + 32 Chain (Et Futurum Requiem) + 144 L Glue
        // -> 1 Lockable Plastic Pants (30 EU/t, 10 s). Without Et Futurum: 4 Steel Ring + 2 Steel Screw as the chain.
        ItemStack pants = new ItemStack(LHItems.PLASTIC_PANTS, 1);
        Item chainItem = GameRegistry.findItem("etfuturum", "chain");
        ItemStack[] lockInputs = null;
        if (chainItem != null) {
            lockInputs = new ItemStack[] { pants, new ItemStack(chainItem, 32) };
        } else {
            ItemStack ring = oreOrItem(4, 28305, "ringSteel");
            ItemStack screw = oreOrItem(2, 27305, "screwSteel");
            if (ring != null && screw != null) lockInputs = new ItemStack[] { pants, ring, screw };
        }
        if (lockInputs != null && glue144 != null) {
            api.addPlain(
                assembler,
                lockInputs,
                new Object[] { glue144 },
                new ItemStack[] { new ItemStack(LHItems.LOCKABLE_PANTS, 1) },
                null,
                null,
                30,
                200);
            FMLLog.info(
                "[LittleHorizons] Registered LV Assembler recipe for Lockable Plastic Pants (%s).",
                Arrays.toString(lockInputs));
        } else {
            FMLLog.warning("[LittleHorizons] No Lockable Plastic Pants recipe: chain or glue not found.");
        }

        registerRideOnCar(api, assembler);
    }

    /**
     * LV Assembler, one recipe per color: 12 Polyethylene Sheet + 1 Rubber Sheet + 4 Rubber Ring + 2 Steel Rod
     * + 1 dye (OreDict) -> Ride-On Car of that color, 30 EU/t, 10 s.
     */
    private static void registerRideOnCar(Api api, Object assembler) throws Exception {
        ItemStack plastic = oreOrItem(12, 17874, "platePolyethylene", "platePlastic");
        ItemStack rubber = oreOrItem(1, 17880, "plateRubber");
        ItemStack rings = oreOrItem(4, 28880, "ringRubber");
        ItemStack rods = oreOrItem(2, 23305, "stickSteel");
        if (plastic == null || rubber == null || rings == null || rods == null) {
            FMLLog.warning(
                "[LittleHorizons] No Ride-On Car recipes: sheet=%s, rubber=%s, ring=%s, rod=%s",
                plastic,
                rubber,
                rings,
                rods);
            return;
        }
        for (int c = 0; c < ItemPacifier.DYE_ORES.length; c++) {
            api.addOre(
                assembler,
                new Object[] { plastic, rubber, rings, rods, new Object[] { ItemPacifier.DYE_ORES[c], 1 } },
                null,
                new ItemStack[] { new ItemStack(LHItems.RIDE_ON_CAR, 1, c) },
                30,
                200);
        }
        FMLLog.info(
            "[LittleHorizons] Registered %d LV Assembler recipes for Ride-On Car (%s, %s, %s, %s).",
            ItemPacifier.DYE_ORES.length,
            plastic,
            rubber,
            rings,
            rods);
    }

    /** GregTech metaitem with that damage value (what GregTech unifies to), else the first OreDict item. */
    private static ItemStack oreOrItem(int count, int gtMeta, String... ores) {
        ItemStack stack = ItemLookup.find("gregtech:gt.metaitem.01:" + gtMeta, count);
        for (int i = 0; stack == null && i < ores.length; i++) stack = firstOre(ores[i], count);
        return stack;
    }

    // ---- MV SAP Chemical Chain, SAP Diaper & SAP Diaper Booster ------------------------------------------------

    private static void registerSapChain(Api api) throws Exception {
        Object chemReactor = api.recipeMap("chemicalReactorRecipes");
        Object macerator = api.recipeMap("maceratorRecipes");
        Object assembler = api.recipeMap("assemblerRecipes");

        Object largeReactor = api.recipeMap("multiblockChemicalReactorRecipes");
        FluidStack propene = fluid("propene", 1000);
        FluidStack oxygen = fluid("oxygen", 3000);
        FluidStack acrylic = LHItems.ACRYLIC_ACID != null ? new FluidStack(LHItems.ACRYLIC_ACID, 1000) : null;
        FluidStack water = new FluidStack(FluidRegistry.WATER, 1000);
        ItemStack propeneCell = api.cell("Propene");
        ItemStack emptyCell = api.itemList("Cell_Empty");
        ItemStack acrylicCell = new ItemStack(LHItems.ACRYLIC_ACID_CELL, 1);

        // The single-block Chemical Reactor has one fluid input and one fluid output, so the second fluid is a cell.
        // The
        // Large Chemical Reactor has its own recipe map and gets the same recipes with fluids only.

        // 1) Acrylic Acid (120 EU/t, 10 s): 1 Propene Cell + 3000 L Oxygen -> 1 Acrylic Acid Cell + 1000 L Water.
        if (propeneCell != null && oxygen != null) {
            api.addPlain(
                chemReactor,
                new ItemStack[] { propeneCell },
                new Object[] { oxygen },
                new ItemStack[] { acrylicCell.copy() },
                null,
                water,
                LHConfig.sapChemEUt,
                LHConfig.sapChemTicks);
            FMLLog.info(
                "[LittleHorizons] Registered MV Chemical Reactor recipe for the Acrylic Acid Cell (%s).",
                propeneCell);
        } else {
            FMLLog.warning(
                "[LittleHorizons] No Acrylic Acid Cell recipe: propeneCell=%s, oxygen=%s",
                propeneCell != null,
                oxygen != null);
        }
        if (propene != null && oxygen != null && acrylic != null) {
            // The circuit is needed: GregTech's Phenol recipe (circuit 24) also has Propene and Oxygen among its
            // inputs,
            // so without a circuit this recipe could run in a Phenol setup.
            api.addReactor(
                largeReactor,
                null,
                ACRYLIC_ACID_CIRCUIT,
                new FluidStack[] { propene, oxygen.copy() },
                null,
                new FluidStack[] { acrylic.copy(), water.copy() },
                LHConfig.sapChemEUt,
                LHConfig.sapChemTicks);
            FMLLog.info("[LittleHorizons] Registered Large Chemical Reactor recipe for Acrylic Acid.");
        }

        // 2) SAP Gel (120 EU/t, 10 s): 1 Acrylic Acid Cell + 3 Sodium Hydroxide Dust + 100 L Sodium Persulfate
        // -> 4 SAP Gel + 1 Empty Cell.
        ItemStack naoh = firstOre("dustSodiumHydroxide", 3);
        FluidStack persulfate = fluid("sodiumpersulfate", 100);
        if (persulfate == null) persulfate = fluid("sodium_persulfate", 100);
        if (acrylic != null && naoh != null && persulfate != null && emptyCell != null) {
            api.addPlain(
                chemReactor,
                new ItemStack[] { naoh, acrylicCell },
                new Object[] { persulfate },
                new ItemStack[] { new ItemStack(LHItems.SAP_GEL, 4), emptyCell },
                null,
                null,
                LHConfig.sapChemEUt,
                LHConfig.sapChemTicks);
            api.addReactor(
                largeReactor,
                new ItemStack[] { naoh.copy() },
                0,
                new FluidStack[] { acrylic.copy(), persulfate.copy() },
                new ItemStack[] { new ItemStack(LHItems.SAP_GEL, 4) },
                null,
                LHConfig.sapChemEUt,
                LHConfig.sapChemTicks);
            FMLLog.info("[LittleHorizons] Registered MV and Large Chemical Reactor recipes for SAP Gel.");
        } else {
            FMLLog.warning(
                "[LittleHorizons] Missing inputs for SAP Gel recipe: acrylic=%s, dustSodiumHydroxide=%s, sodiumpersulfate=%s, emptyCell=%s",
                acrylic != null,
                naoh != null,
                persulfate != null,
                emptyCell != null);
        }

        // 3) Superabsorbent Polymer (Macerator, 16 EU/t, 5 s): 1 Dry SAP Gel -> 2 Superabsorbent Polymer.
        api.addPlain(
            macerator,
            new ItemStack[] { new ItemStack(LHItems.DRY_SAP_GEL, 1) },
            null,
            new ItemStack[] { new ItemStack(LHItems.SAP_POWDER, 2) },
            null,
            null,
            LHConfig.sapMaceratorEUt,
            LHConfig.sapMaceratorTicks);
        FMLLog.info("[LittleHorizons] Registered Macerator recipe for Superabsorbent Polymer.");

        // 4) SAP Diaper (MV Assembler, 120 EU/t, 5 s): 4 Cellulose + 4 Superabsorbent Polymer + 2 Woven Cotton + 3 Thin
        // Polyethylene Sheet + 144 L Glue -> 1 SAP Diaper.
        ItemStack cell4 = ItemLookup.cellulose(4);
        ItemStack woven = LHRecipes.wovenCotton();
        ItemStack pe3 = sheet(3);
        Object glue144 = api.glueInput(LHConfig.plasticDiaperGlueLiters > 0 ? LHConfig.plasticDiaperGlueLiters : 144);
        if (cell4 != null && woven != null && pe3 != null && glue144 != null) {
            ItemStack woven2 = woven.copy();
            woven2.stackSize = 2;
            api.addPlain(
                assembler,
                new ItemStack[] { cell4, new ItemStack(LHItems.SAP_POWDER, 4), woven2, pe3 },
                new Object[] { glue144 },
                new ItemStack[] { Undergarment.createClean(DiaperType.SAP, DiaperDesign.byIndex(0)) },
                null,
                null,
                LHConfig.sapAssemblerEUt,
                LHConfig.sapAssemblerTicks);
            FMLLog.info("[LittleHorizons] Registered MV Assembler recipe for SAP Diaper.");
        }

        // 5) SAP Diaper Booster (MV Assembler, 120 EU/t, 5 s): 3 Paper + 3 Cellulose Pulp + 3 Superabsorbent Polymer +
        // 36 L Glue -> 3 SAP Diaper Boosters.
        ItemStack cell3 = ItemLookup.cellulose(3);
        Object glue36 = api.glueInput(36);
        if (cell3 != null && glue36 != null) {
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 3), cell3,
                    new ItemStack(LHItems.SAP_POWDER, 3) },
                new Object[] { glue36 },
                new ItemStack[] { new ItemStack(LHItems.SAP_BOOSTER, 3) },
                null,
                null,
                LHConfig.sapAssemblerEUt,
                LHConfig.sapAssemblerTicks);
            FMLLog.info("[LittleHorizons] Registered MV Assembler recipe for SAP Diaper Booster (3x).");
        }
    }

    // ---- High-tier superabsorbent polymers -------------------------------------------------------

    /**
     * Chemical Reactor and Large Chemical Reactor. HV: 4 Superabsorbent Polymer + Ethylene Glycol -> 4
     * Surface-Crosslinked SAP.
     * IV: 4 Surface-Crosslinked SAP + 1 Graphene Dust + Sulfuric Acid -> 4 Graphene-SAP + Water.
     */
    private static void registerHighTierSap(Api api) throws Exception {
        Object reactorMaps = api.reactorMaps();
        if (LHConfig.surfaceCrosslinkedSapRecipe && LHConfig.surfaceCrosslinkedSapGlycolLiters > 0) {
            FluidStack glycol = fluid("ethyleneglycol", LHConfig.surfaceCrosslinkedSapGlycolLiters);
            if (glycol != null) {
                api.addPlain(
                    reactorMaps,
                    new ItemStack[] { new ItemStack(LHItems.SAP_POWDER, 4) },
                    new Object[] { glycol },
                    new ItemStack[] { new ItemStack(LHItems.SURFACE_CROSSLINKED_SAP, 4) },
                    null,
                    null,
                    LHConfig.surfaceCrosslinkedSapEUt,
                    LHConfig.surfaceCrosslinkedSapTicks);
                FMLLog.info(
                    "[LittleHorizons] Registered Chemical Reactor and Large Chemical Reactor recipe for Surface-Crosslinked SAP.");
            } else {
                FMLLog.warning("[LittleHorizons] No Surface-Crosslinked SAP recipe: fluid 'ethyleneglycol' not found.");
            }
        }
        if (LHConfig.grapheneSapRecipe && LHConfig.grapheneSapAcidLiters > 0) {
            ItemStack graphene = firstOre("dustGraphene", 1);
            FluidStack acid = fluid("sulfuricacid", LHConfig.grapheneSapAcidLiters);
            FluidStack water = new FluidStack(FluidRegistry.WATER, LHConfig.grapheneSapAcidLiters);
            if (graphene != null && acid != null) {
                api.addPlain(
                    reactorMaps,
                    new ItemStack[] { new ItemStack(LHItems.SURFACE_CROSSLINKED_SAP, 4), graphene },
                    new Object[] { acid },
                    new ItemStack[] { new ItemStack(LHItems.GRAPHENE_SAP, 4) },
                    null,
                    water,
                    LHConfig.grapheneSapEUt,
                    LHConfig.grapheneSapTicks);
                FMLLog.info(
                    "[LittleHorizons] Registered Chemical Reactor and Large Chemical Reactor recipe for Graphene-SAP (%s).",
                    graphene);
            } else {
                FMLLog.warning(
                    "[LittleHorizons] No Graphene-SAP recipe: dustGraphene=%s, sulfuricacid=%s",
                    graphene != null,
                    acid != null);
            }
        }
    }

    /**
     * Assembler, one recipe each: 5 Cellulose Pulp + 6 polymer + 3 Thin Polyethylene Sheet + 144 L Glue. HV:
     * Surface-Crosslinked SAP -> Night Diaper. IV: Graphene-SAP -> Nano Diaper. Also the boosters of both tiers.
     */
    private static void registerNightAndNano(Api api) throws Exception {
        Object assembler = api.recipeMap("assemblerRecipes");
        ItemStack cellulose = ItemLookup.cellulose(5);
        ItemStack sheets = sheet(3);
        Object glue = api.glueInput(LHConfig.plasticDiaperGlueLiters > 0 ? LHConfig.plasticDiaperGlueLiters : 144);
        if (cellulose == null || sheets == null || glue == null) {
            FMLLog.warning(
                "[LittleHorizons] No Night and Nano Diaper recipes: cellulose=%s, sheet=%s, glue=%s",
                cellulose != null,
                sheets != null,
                glue != null);
            return;
        }
        for (DiaperType type : new DiaperType[] { DiaperType.NIGHT, DiaperType.NANO }) {
            Item polymer = type.isNano() ? LHItems.GRAPHENE_SAP : LHItems.SURFACE_CROSSLINKED_SAP;
            api.addPlain(
                assembler,
                new ItemStack[] { cellulose.copy(), new ItemStack(polymer, 6), sheets.copy() },
                new Object[] { glue },
                new ItemStack[] { Undergarment.createClean(type, DiaperDesign.byIndex(0)) },
                null,
                null,
                type.assemblerEUt(),
                type.assemblerTicks());
            FMLLog.info("[LittleHorizons] Registered Assembler recipe for diaper type %s.", type.key);
            // Booster of the same tier: 3 Paper + 3 Cellulose Pulp + 3 polymer + 36 L Glue -> 3, like the SAP Booster.
            ItemStack cellulose3 = cellulose.copy();
            cellulose3.stackSize = 3;
            api.addPlain(
                assembler,
                new ItemStack[] { new ItemStack(net.minecraft.init.Items.paper, 3), cellulose3,
                    new ItemStack(polymer, 3) },
                new Object[] { api.glueInput(36) },
                new ItemStack[] { new ItemStack(type.isNano() ? LHItems.NANO_BOOSTER : LHItems.NIGHT_BOOSTER, 3) },
                null,
                null,
                type.assemblerEUt(),
                type.assemblerTicks());
            FMLLog.info("[LittleHorizons] Registered Assembler recipe for the %s booster (3x).", type.key);
        }
    }

    /**
     * Forming Press: Empty Shape Plate + mold (kept) -> mold, HV / 2, 10 s, the same as GTNH's molds. Recycling: the
     * item data "4 steel" makes GregTech add its own Macerator, Fluid Extractor and Arc Furnace recipes.
     */
    private static void registerPacifierMold(Api api) {
        try {
            // Casting Form (consumed) + 576 L GregTech Molten Steel -> Mold, 120 EU/t, 20 ticks (like GTNH's forms).
            FluidStack gtSteel = fluid("molten.steel", 576);
            if (gtSteel != null) {
                api.addPlain(
                    api.recipeMap("fluidSolidifierRecipes"),
                    new ItemStack[] { new ItemStack(LHItems.PACIFIER_FORM, 1) },
                    new Object[] { gtSteel },
                    new ItemStack[] { new ItemStack(LHItems.PACIFIER_CAST, 1) },
                    null,
                    null,
                    120,
                    20);
                FMLLog.info(
                    "[LittleHorizons] Registered Fluid Solidifier recipe: Casting Form (Pacifier Mold) -> Mold (Pacifier).");
            }
            ItemStack emptyShape = api.itemList("Shape_Empty");
            if (emptyShape != null) {
                api.addPlain(
                    api.recipeMap("formingPressRecipes"),
                    new ItemStack[] { emptyShape, new ItemStack(LHItems.PACIFIER_CAST, 0) },
                    null,
                    new ItemStack[] { new ItemStack(LHItems.PACIFIER_CAST, 1) },
                    null,
                    null,
                    240,
                    200);
                FMLLog.info("[LittleHorizons] Registered Forming Press recipe to copy the Mold (Pacifier).");
            }
            Class<?> materials = Class.forName("gregtech.api.enums.Materials");
            Class<?> materialStacks = Class.forName("[Lgregtech.api.objects.MaterialStack;");
            Class<?> itemData = Class.forName("gregtech.api.objects.ItemData");
            long ingot = Class.forName("gregtech.api.enums.GTValues")
                .getField("M")
                .getLong(null);
            Object data = itemData.getConstructor(materials, long.class, materialStacks)
                .newInstance(
                    materials.getField("Steel")
                        .get(null),
                    4L * ingot,
                    java.lang.reflect.Array.newInstance(materialStacks.getComponentType(), 0));
            Class.forName("gregtech.api.util.GTOreDictUnificator")
                .getMethod("addItemData", ItemStack.class, itemData)
                .invoke(null, new ItemStack(LHItems.PACIFIER_CAST, 1), data);
            FMLLog.info("[LittleHorizons] Registered GregTech recycling of the Mold (Pacifier): 4 steel.");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not add the Mold (Pacifier) recipes: %s", t);
            t.printStackTrace();
        }
    }

    private static ItemStack firstOre(String ore, int count) {
        List<ItemStack> ores = OreDictionary.getOres(ore);
        if (ores.isEmpty()) return null;
        ItemStack s = ores.get(0)
            .copy();
        s.stackSize = count;
        return s;
    }

    /** Looks up CropsNH's Canola Flower via reflection (soft dependency), falling back to vanilla Dandelion. */
    private static ItemStack findCanolaFlower() {
        if (Loader.isModLoaded("cropsnh")) {
            try {
                Class<?> cls = Class.forName("com.gtnewhorizon.cropsnh.api.CropsNHItemList");
                Object entry = cls.getField("canolaFlower")
                    .get(null);
                ItemStack s = (ItemStack) entry.getClass()
                    .getMethod("get", long.class, Object[].class)
                    .invoke(entry, 1L, new Object[0]);
                if (s != null) return s;
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not look up CropsNH Canola Flower: %s", t);
            }
        }
        return new ItemStack(net.minecraft.init.Blocks.yellow_flower, 1);
    }

    // ---- helpers ---------------------------------------------------------------------------------------------

    /** Polyethylene Sheet = the foil of polyethylene (GregTech metaitem 29874), by ore dictionary or exact item. */
    public static ItemStack sheet(int count) {
        List<ItemStack> ores = OreDictionary.getOres("foilPolyethylene");
        if (!ores.isEmpty()) {
            ItemStack stack = ores.get(0)
                .copy();
            stack.stackSize = count;
            return stack;
        }
        return ItemLookup.find("gregtech:gt.metaitem.01:29874", count);
    }

    /** Polydimethylsiloxane Pulp = its dust (GregTech metaitem 2633), by ore dictionary or exact item. */
    private static ItemStack siliconePulp(int count) {
        ItemStack stack = firstOre("dustPolydimethylsiloxane", count);
        return stack != null ? stack : ItemLookup.find("gregtech:gt.metaitem.01:2633", count);
    }

    /** Items of other mods for the quest chapter, found the same way as for the recipes. Null if missing. */
    static ItemStack questItem(String key) {
        if (!Loader.isModLoaded("gregtech")) return null;
        try {
            if (key.equals("spatial_cell")) return spatialCell2();
            if (key.equals("silicone")) return siliconePulp(1);
            if (key.equals("sodium_hydroxide")) return firstOre("dustSodiumHydroxide", 1);
            if (key.equals("rubber_sheet")) return firstOre("plateRubber", 1);
            if (key.equals("fertilizer")) return ItemLookup.fertilizer(1);
            if (key.equals("field_generator_luv")) return new Api().itemList("Field_Generator_LuV");
            // Any item of GregTech's ItemList, e.g. "@list:Hull_HV" in the quest file.
            if (key.startsWith("list:")) return new Api().itemList(key.substring(5));
            if (key.equals("polyethylene_sheet")) return sheet(1);
            if (key.equals("diaper_factory")) return DiaperFactory.controller();
            if (key.equals("quantum_star")) return new Api().itemList("QuantumStar");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Quest item %s: %s", key, t);
        }
        return null;
    }

    /** All reflective access to GregTech in one place. */
    private static final class Api {

        private final Object recipeAdder;
        private final Class<?> recipeMapsClass;
        private final Object ammoniaMaterial;
        private final Object methaneMaterial;
        private final Method getGas;
        private final Method stdBuilder;
        private final Method itemInputs;
        private final Method itemInputsAny;
        private final Method itemOutputs;
        private final Method fluidOutputs;
        private final Method fluidInputs;
        private final Method fluidInputsAny;
        private final java.lang.reflect.Constructor<?> substituteFluid;
        private final Method duration;
        private final Method eut;
        private final Method circuit;
        private final Method special;
        private final Method integratedCircuit;
        private final Method nbtSensitive;
        private final Method hidden;
        private final Method fake;
        private final Method ignoreCollision;
        private final Method neiDesc;
        private final Method addTo;
        private final Class<?> itemListClass;
        private final Method itemListGet;
        private Method metadata;
        private Object skipCopyKey;

        Api() throws Exception {
            Class<?> adderClass = Class.forName("gregtech.api.interfaces.internal.IGTRecipeAdder");
            Class<?> builderClass = Class.forName("gregtech.api.util.GTRecipeBuilder");
            Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
            Class<?> materialsClass = Class.forName("gregtech.api.enums.Materials");

            recipeAdder = Class.forName("gregtech.api.enums.GTValues")
                .getField("RA")
                .get(null);
            recipeMapsClass = Class.forName("gregtech.api.recipe.RecipeMaps");
            ammoniaMaterial = materialsClass.getField("Ammonia")
                .get(null);
            methaneMaterial = materialsClass.getField("Methane")
                .get(null);
            getGas = materialsClass.getMethod("getGas", long.class);

            stdBuilder = adderClass.getMethod("stdBuilder");
            itemInputs = builderClass.getMethod("itemInputs", ItemStack[].class);
            itemInputsAny = builderClass.getMethod("itemInputs", Object[].class);
            itemOutputs = builderClass.getMethod("itemOutputs", ItemStack[].class);
            fluidOutputs = builderClass.getMethod("fluidOutputs", FluidStack[].class);
            fluidInputs = builderClass.getMethod("fluidInputs", FluidStack[].class);
            Method any = null;
            java.lang.reflect.Constructor<?> sub = null;
            try {
                any = builderClass.getMethod("fluidInputs", Object[].class);
                sub = Class.forName("gregtech.api.objects.SubstituteFluidStack")
                    .getConstructor(FluidStack[].class);
            } catch (Throwable t) {
                FMLLog
                    .warning("[LittleHorizons] No substitute fluid inputs in this GregTech, only 'glue' is accepted.");
                any = null;
                sub = null;
            }
            fluidInputsAny = any;
            substituteFluid = sub;
            duration = builderClass.getMethod("duration", int.class);
            eut = builderClass.getMethod("eut", int.class);
            circuit = builderClass.getMethod("circuit", int.class);
            special = builderClass.getMethod("special", Object.class);
            integratedCircuit = Class.forName("gregtech.api.util.GTUtility")
                .getMethod("getIntegratedCircuit", int.class);
            nbtSensitive = builderClass.getMethod("nbtSensitive");
            hidden = builderClass.getMethod("hidden");
            fake = builderClass.getMethod("fake");
            ignoreCollision = builderClass.getMethod("ignoreCollision");
            neiDesc = builderClass.getMethod("setNEIDesc", String[].class);
            addTo = builderClass.getMethod("addTo", mapInterface);
            itemListClass = Class.forName("gregtech.api.enums.ItemList");
            itemListGet = itemListClass.getMethod("get", long.class, Object[].class);
        }

        /** One item of GregTech's {@code ItemList}, or null if it does not exist. */
        ItemStack itemList(String name) {
            try {
                Object entry = itemListClass.getField(name)
                    .get(null);
                return (ItemStack) itemListGet.invoke(entry, 1L, new Object[0]);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] GregTech item '%s' not found: %s", name, t);
                return null;
            }
        }

        /** One filled cell of a GregTech material, or null if it does not exist. */
        ItemStack cell(String material) {
            try {
                Class<?> materials = Class.forName("gregtech.api.enums.Materials");
                return (ItemStack) materials.getMethod("getCells", int.class)
                    .invoke(
                        materials.getField(material)
                            .get(null),
                        1);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] GregTech cell '%s' not found: %s", material, t);
                return null;
            }
        }

        /**
         * Glue input: Glue (Tinkers' Construct) or Refined Glue, whichever the machine holds (GregTech's
         * SubstituteFluidStack). Falls back to the first one that exists. Null if there is neither.
         */
        Object glueInput(int liters) throws Exception {
            return eitherFluid(fluid("glue", liters), fluid("refinedglue", liters));
        }

        /** Fluid input that accepts either fluid, the one that exists, or null if there is neither. */
        Object eitherFluid(FluidStack first, FluidStack second) throws Exception {
            if (first == null) return second;
            if (second == null || substituteFluid == null) return first;
            return substituteFluid.newInstance((Object) new FluidStack[] { first, second });
        }

        private void setFluidInputs(Object builder, Object[] fluids) throws Exception {
            if (fluidInputsAny != null) {
                fluidInputsAny.invoke(builder, (Object) fluids);
                return;
            }
            FluidStack[] plain = new FluidStack[fluids.length];
            for (int i = 0; i < fluids.length; i++) plain[i] = (FluidStack) fluids[i];
            fluidInputs.invoke(builder, (Object) plain);
        }

        /** Standard recipe using Object[] item inputs (supports GregTech OreDict pairs like {"dyeBrown", 1}). */
        void addOre(Object map, Object[] inItems, FluidStack[] inFluids, ItemStack[] outItems, int eutVal, int ticksVal)
            throws Exception {
            addOre(map, inItems, 0, inFluids, outItems, eutVal, ticksVal);
        }

        /** The same with a Programmed Circuit, 0 = none. */
        void addOre(Object map, Object[] inItems, int circuitNumber, FluidStack[] inFluids, ItemStack[] outItems,
            int eutVal, int ticksVal) throws Exception {
            Object b = stdBuilder.invoke(recipeAdder);
            itemInputsAny.invoke(b, (Object) inItems);
            if (circuitNumber > 0) circuit.invoke(b, circuitNumber);
            if (inFluids != null && inFluids.length > 0) fluidInputs.invoke(b, (Object) inFluids);
            if (outItems != null && outItems.length > 0) itemOutputs.invoke(b, (Object) outItems);
            duration.invoke(b, ticksVal);
            eut.invoke(b, eutVal);
            addToMaps(b, map);
        }

        Object recipeMap(String field) throws Exception {
            return recipeMapsClass.getField(field)
                .get(null);
        }

        /**
         * The maps of the single-block Centrifuge and of the multiblocks (Industrial Centrifuge). GT++ fills the second
         * one from the first in its loadComplete, which runs before ours, and drops recipes that differ only in NBT.
         */
        Object[] centrifugeMaps() throws Exception {
            return new Object[] { recipeMap("centrifugeRecipes"), recipeMap("centrifugeNonCellRecipes") };
        }

        /** Mixer and Industrial Mixer, filled by GT++ like the Centrifuge maps. */
        Object[] mixerMaps() throws Exception {
            return new Object[] { recipeMap("mixerRecipes"), recipeMap("mixerNonCellRecipes") };
        }

        /** Chemical Reactor and Large Chemical Reactor. Nothing copies recipes between these two. */
        Object[] reactorMaps() throws Exception {
            return new Object[] { recipeMap("chemicalReactorRecipes"), recipeMap("multiblockChemicalReactorRecipes") };
        }

        int recipeCount(String field) throws Exception {
            Object map = recipeMap(field);
            return ((java.util.Collection<?>) map.getClass()
                .getMethod("getAllRecipes")
                .invoke(map)).size();
        }

        /** Adds the recipe to one map, or to each map of an array and then excludes it from the copy by GT++. */
        private void addToMaps(Object builder, Object map) throws Exception {
            if (!(map instanceof Object[])) {
                addTo.invoke(builder, map);
                return;
            }
            skipCopy(builder);
            for (Object each : (Object[]) map) addTo.invoke(builder, each);
        }

        private void skipCopy(Object builder) throws Exception {
            if (metadata == null) {
                skipCopyKey = Class.forName("gregtech.api.util.GTRecipeConstants")
                    .getField("SKIP_CELL_RECIPE_GENERATION")
                    .get(null);
                metadata = builder.getClass()
                    .getMethod("metadata", Class.forName("gregtech.api.recipe.RecipeMetadataKey"), Object.class);
            }
            metadata.invoke(builder, skipCopyKey, Boolean.TRUE);
        }

        FluidStack ammonia(long amount) throws Exception {
            FluidStack fluid = (FluidStack) getGas.invoke(ammoniaMaterial, amount);
            if (fluid == null) throw new IllegalStateException("Materials.Ammonia has no gas fluid");
            return fluid;
        }

        FluidStack chlorine(long amount) throws Exception {
            Object material = Class.forName("gregtech.api.enums.Materials")
                .getField("Chlorine")
                .get(null);
            FluidStack fluid = (FluidStack) getGas.invoke(material, amount);
            if (fluid == null) throw new IllegalStateException("Materials.Chlorine has no gas fluid");
            return fluid;
        }

        /** NEI-only page: any of the printed items + Chlorine = the plain one. */
        void addBleachingPage(Object map, ItemStack[] printed, ItemStack plain) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputsAny.invoke(builder, (Object) new Object[] { printed });
            fluidInputs.invoke(builder, (Object) new FluidStack[] { chlorine(BLEACH_CHLORINE_LITERS) });
            itemOutputs.invoke(builder, (Object) new ItemStack[] { plain });
            duration.invoke(builder, BLEACH_TICKS);
            eut.invoke(builder, BLEACH_EUT);
            nbtSensitive.invoke(builder);
            ignoreCollision.invoke(builder);
            fake.invoke(builder);
            addToMaps(builder, map);
        }

        FluidStack methane(long amount) throws Exception {
            FluidStack fluid = (FluidStack) getGas.invoke(methaneMaterial, amount);
            if (fluid == null) throw new IllegalStateException("Materials.Methane has no gas fluid");
            return fluid;
        }

        /**
         * Adds one NBT-sensitive recipe. {@code outputs} and {@code fluid} may be null/empty (but not both),
         * {@code neiDescription} null = hidden in NEI.
         */
        void add(Object map, ItemStack input, ItemStack[] outputs, FluidStack fluid, int euPerTick, int ticks,
            String[] neiDescription) throws Exception {
            add(map, new ItemStack[] { input }, outputs, fluid, euPerTick, ticks, neiDescription);
        }

        void add(Object map, ItemStack[] inputs, ItemStack[] outputs, FluidStack fluid, int euPerTick, int ticks,
            String[] neiDescription) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) inputs);
            if (outputs != null && outputs.length > 0) itemOutputs.invoke(builder, (Object) outputs);
            if (fluid != null) fluidOutputs.invoke(builder, (Object) new FluidStack[] { fluid });
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            nbtSensitive.invoke(builder);
            ignoreCollision.invoke(builder);
            if (neiDescription != null) {
                neiDesc.invoke(builder, (Object) neiDescription);
            } else {
                hidden.invoke(builder);
            }
            addToMaps(builder, map);
        }

        /** NEI-only recipe (GregTech "fake" recipe): shown in NEI, never used by a machine. */
        void addFake(Object map, ItemStack[] inputs, Object[] fluidIn, ItemStack[] outputs, int euPerTick, int ticks,
            String[] neiDescription) throws Exception {
            addFake(map, inputs, fluidIn, outputs, null, euPerTick, ticks, neiDescription);
        }

        /** NEI-only recipe with an optional fluid input and fluid output. */
        void addFake(Object map, ItemStack[] inputs, Object[] fluidIn, ItemStack[] outputs, FluidStack fluidOut,
            int euPerTick, int ticks, String[] neiDescription) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) inputs);
            if (fluidIn != null && fluidIn.length > 0) setFluidInputs(builder, fluidIn);
            itemOutputs.invoke(builder, (Object) outputs);
            if (fluidOut != null) fluidOutputs.invoke(builder, (Object) new FluidStack[] { fluidOut });
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            ignoreCollision.invoke(builder);
            fake.invoke(builder);
            neiDesc.invoke(builder, (Object) neiDescription);
            addToMaps(builder, map);
        }

        /** NBT-sensitive item inputs plus fluid input; visible in NEI only when a description is given. */
        void addFull(Object map, ItemStack[] inputs, int circuitNumber, Object[] fluidIn, ItemStack[] outputs,
            int euPerTick, int ticks, String[] neiDescription) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) inputs);
            if (circuitNumber > 0) circuit.invoke(builder, circuitNumber);
            if (fluidIn != null && fluidIn.length > 0) setFluidInputs(builder, fluidIn);
            itemOutputs.invoke(builder, (Object) outputs);
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            nbtSensitive.invoke(builder);
            ignoreCollision.invoke(builder);
            // null hides the recipe in NEI, an empty array shows it without a description.
            if (neiDescription == null) {
                hidden.invoke(builder);
            } else if (neiDescription.length > 0) {
                neiDesc.invoke(builder, (Object) neiDescription);
            }
            addToMaps(builder, map);
        }

        /**
         * Printer recipe with a circuit: a hidden recipe with the circuit as second input for the machine, and a fake
         * one
         * for NEI with the circuit in the data slot.
         */
        void addPrinter(Object map, ItemStack input, int circuitNumber, Object fluidIn, ItemStack output, int euPerTick,
            int ticks, String[] neiDescription) throws Exception {
            for (int pass = 0; pass < 2; pass++) {
                boolean display = pass == 1;
                Object builder = stdBuilder.invoke(recipeAdder);
                itemInputs.invoke(builder, (Object) new ItemStack[] { input.copy() });
                setFluidInputs(builder, new Object[] { fluidIn });
                itemOutputs.invoke(builder, (Object) new ItemStack[] { output.copy() });
                duration.invoke(builder, ticks);
                eut.invoke(builder, euPerTick);
                nbtSensitive.invoke(builder);
                if (display) {
                    special.invoke(builder, integratedCircuit.invoke(null, circuitNumber));
                    ignoreCollision.invoke(builder);
                    fake.invoke(builder);
                    neiDesc.invoke(builder, (Object) neiDescription);
                } else {
                    circuit.invoke(builder, circuitNumber); // appended, the Printer looks at the first input
                    hidden.invoke(builder);
                }
                addToMaps(builder, map);
            }
        }

        /** NBT-sensitive 1:1 recipe that GT++ does not copy to the map of the matching multiblock. */
        void addUncopied(Object map, ItemStack input, ItemStack output, int euPerTick, int ticks,
            String[] neiDescription) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) new ItemStack[] { input });
            itemOutputs.invoke(builder, (Object) new ItemStack[] { output });
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            nbtSensitive.invoke(builder);
            ignoreCollision.invoke(builder);
            skipCopy(builder);
            if (neiDescription != null) {
                neiDesc.invoke(builder, (Object) neiDescription);
            } else {
                hidden.invoke(builder);
            }
            addTo.invoke(builder, map);
        }

        /** Reactor recipe for one map or an array of maps; items may be null, circuit 0 = none. */
        void addReactor(Object map, ItemStack[] inputs, int circuitNumber, FluidStack[] fluidsIn, ItemStack[] outputs,
            FluidStack[] fluidsOut, int euPerTick, int ticks) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            if (inputs != null) itemInputs.invoke(builder, (Object) inputs);
            if (circuitNumber > 0) circuit.invoke(builder, circuitNumber);
            fluidInputs.invoke(builder, (Object) fluidsIn);
            if (outputs != null) itemOutputs.invoke(builder, (Object) outputs);
            if (fluidsOut != null) fluidOutputs.invoke(builder, (Object) fluidsOut);
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            addToMaps(builder, map);
        }

        /** A recipe without NBT matching, visible in NEI (feces, ash, water: ordinary items). */
        void addPlain(Object map, ItemStack[] inputs, Object[] fluidIn, ItemStack[] outputs, Object unused,
            FluidStack fluidOut, int euPerTick, int ticks) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) inputs);
            if (fluidIn != null) setFluidInputs(builder, fluidIn);
            if (outputs != null && outputs.length > 0) itemOutputs.invoke(builder, (Object) outputs);
            if (fluidOut != null) fluidOutputs.invoke(builder, (Object) new FluidStack[] { fluidOut });
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            addToMaps(builder, map);
        }

        /** Damage-matched tool recipe (no NBT matching); visible in NEI only when a description is given. */
        void addTool(Object map, ItemStack input, Object[] fluidIn, ItemStack output, FluidStack fluidOut,
            int euPerTick, int ticks, String[] neiDescription) throws Exception {
            Object builder = stdBuilder.invoke(recipeAdder);
            itemInputs.invoke(builder, (Object) new ItemStack[] { input });
            if (fluidIn != null && fluidIn.length > 0) setFluidInputs(builder, fluidIn);
            if (output != null) itemOutputs.invoke(builder, (Object) new ItemStack[] { output });
            if (fluidOut != null) fluidOutputs.invoke(builder, (Object) new FluidStack[] { fluidOut });
            duration.invoke(builder, ticks);
            eut.invoke(builder, euPerTick);
            ignoreCollision.invoke(builder);
            if (neiDescription != null) {
                neiDesc.invoke(builder, (Object) neiDescription);
            } else {
                hidden.invoke(builder);
            }
            addToMaps(builder, map);
        }
    }
}
