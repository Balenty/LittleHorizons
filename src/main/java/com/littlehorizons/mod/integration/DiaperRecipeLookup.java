package com.littlehorizons.mod.integration;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.blocks.BlockPotty;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityPotty;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.ItemMotive;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;

/**
 * GregTech recipes for diapers, built on the fly. Type, motive, booster and fill level are in the NBT, which GregTech
 * compares exactly, so static recipes would need one entry per combination (tens of thousands per machine).
 * {@code MixinRecipeMapBackend} asks this class when the normal lookup of a recipe map found nothing.
 * {@link GregTechIntegration} only registers the recipes shown in NEI; they also make the machines accept the items,
 * because GregTech's input filter looks at item and damage (= diaper type) only.
 * <p>
 * The Void Diaper has unlimited fill levels: the Centrifuge takes a batch out and returns the diaper with the rest, so
 * a machine simply runs again until it is empty.
 * <p>
 * The Unpackager opens Diaper Packs, where the design and the number of diapers left are in the NBT.
 * <p>
 * Used Potties work the same way in the Extractor and the Fluid Extractor.
 * <p>
 * GregTech is only touched through reflection.
 */
public final class DiaperRecipeLookup {

    private enum Machine {

        CENTRIFUGE("centrifugeRecipes"),
        INDUSTRIAL_CENTRIFUGE("centrifugeNonCellRecipes"),
        EXTRACTOR("extractorRecipes"),
        FLUID_EXTRACTOR("fluidExtractionRecipes"),
        ORE_WASHER("oreWasherRecipes"),
        SIMPLE_WASHER("simpleWasherRecipes"),
        ASSEMBLER("assemblerRecipes"),
        PRINTER("printerRecipes"),
        CHEMICAL_BATH("chemicalBathRecipes"),
        UNPACKAGER("unpackagerRecipes");

        final String field;

        Machine(String field) {
            this.field = field;
        }
    }

    /** A single-block Centrifuge has 6 output slots and silently drops what does not fit: 1 diaper + 5 stacks. */
    private static final int MAX_FECES = 5 * 64;
    /** Tank of a single-block LV / MV Centrifuge; a bigger batch could never be output there. */
    private static final int LV_TANK = 16000;
    private static final int MV_TANK = 32000;

    private static Access access;
    private static boolean warned;
    /** Set while this class searches the Assembler map itself, so that the search does not end up here again. */
    private static final ThreadLocal<Boolean> SEARCHING = new ThreadLocal<Boolean>();

    private DiaperRecipeLookup() {}

    /**
     * The recipe ({@code gregtech.api.util.GTRecipe}) for the first diaper, Diaper Pack or used Potty among the
     * inputs that this machine can process, or null.
     */
    public static Object findRecipe(Object backend, ItemStack[] items, FluidStack[] fluids) {
        if (items == null || SEARCHING.get() != null) return null;
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) continue;
            boolean pack = items[i].getItem() instanceof ItemDiaperPack;
            boolean potty = BlockPotty.isFilled(items[i]);
            if (!pack && !potty && !(items[i].getItem() instanceof ItemDiaper)) continue;
            try {
                if (access == null) access = new Access();
                Machine machine = access.machines.get(backend);
                if (machine == null) return null;
                if (pack != (machine == Machine.UNPACKAGER)) continue;
                Object recipe = pack ? unpack(items[i])
                    : potty ? recyclePotty(machine, items[i]) : recipe(machine, items, i, fluids);
                if (recipe != null) return recipe;
            } catch (Throwable t) {
                if (!warned) {
                    warned = true;
                    FMLLog.warning("[LittleHorizons] Diaper recipe lookup failed: %s", t);
                    t.printStackTrace();
                }
                return null;
            }
        }
        return null;
    }

    /** All diapers of one pack as a single stack, because the Unpackager has only two output slots. */
    private static Object unpack(ItemStack pack) throws Exception {
        List<ItemStack> outputs = new ArrayList<ItemStack>();
        outputs.add(ItemDiaperPack.diapers(pack, ItemDiaperPack.getLeft(pack)));
        return access.create(pack, outputs, null, null, LHConfig.unpackagerTicks, LHConfig.unpackagerEUt);
    }

    /** Both machines destroy the Potty. An empty one, or one without the wanted contents, has no recipe. */
    private static Object recyclePotty(Machine machine, ItemStack potty) throws Exception {
        if (!TileEntityPotty.hasOnlyPottyData(potty)) return null;
        List<ItemStack> outputs = new ArrayList<ItemStack>();
        FluidStack fluid = null;
        if (machine == Machine.FLUID_EXTRACTOR) {
            fluid = access.ammonia((long) TileEntityPotty.wetOf(potty) * LHConfig.fluidExtractorAmmoniaPerWetness);
        } else if (machine == Machine.EXTRACTOR) {
            int feces = TileEntityPotty.messyOf(potty) * LHConfig.extractorFecesPerMessiness;
            if (feces > 0) outputs.add(new ItemStack(LHItems.FECES, Math.min(64, feces)));
        }
        return access.create(potty, outputs, null, fluid, LHConfig.extractorTicks, LHConfig.extractorEUt);
    }

    private static Object recipe(Machine machine, ItemStack[] items, int index, FluidStack[] fluids) throws Exception {
        ItemStack stack = items[index];
        Undergarment u = Undergarment.of(stack);
        DiaperType type = u.type();
        int wet = u.getLiquids();
        int urine = wet - u.getWater(); // water does not become Ammonia
        int messy = u.getSolids();
        boolean used = wet > 0 || messy > 0;
        boolean centrifuge = machine == Machine.CENTRIFUGE || machine == Machine.INDUSTRIAL_CENTRIFUGE;
        // These take clean diapers only.
        boolean clean = machine == Machine.ASSEMBLER || machine == Machine.PRINTER || machine == Machine.CHEMICAL_BATH;
        if (type.isVoid() && !clean) {
            return centrifuge && used && LHConfig.centrifugeRecipe ? emptyVoidDiaper(stack) : null;
        }
        // Renamed or enchanted diapers are never destroyed or stripped, soaked ones have their own recipes.
        if (u.isSoaked() || !u.hasOnlyDiaperData()) return null;
        if (clean) {
            if (used) return null;
            return machine == Machine.CHEMICAL_BATH ? bleach(stack, fluids) : fromPlain(machine, items, index, fluids);
        }
        if (!used) return null;

        List<ItemStack> outputs = new ArrayList<ItemStack>();
        switch (machine) {
            case CENTRIFUGE:
            case INDUSTRIAL_CENTRIFUGE:
                if (!LHConfig.centrifugeRecipe) return null;
                return access.create(
                    stack,
                    GregTechIntegration.centrifugeOutputs(type, messy),
                    null,
                    access.fluid(urine, LHConfig.centrifugeAmmoniaPerWetness, u.getWater()),
                    LHConfig.centrifugeTicks,
                    LHConfig.centrifugeEUt);
            case EXTRACTOR:
                if (messy <= 0 || LHConfig.extractorFecesPerMessiness <= 0) return null;
                outputs.add(new ItemStack(LHItems.FECES, Math.min(64, messy * LHConfig.extractorFecesPerMessiness)));
                return access.create(stack, outputs, null, null, LHConfig.extractorTicks, LHConfig.extractorEUt);
            case FLUID_EXTRACTOR:
                if (LHConfig.fluidExtractorAmmoniaPerWetness <= 0) return null;
                return access.create(
                    stack,
                    outputs,
                    null,
                    access.fluid(urine, LHConfig.fluidExtractorAmmoniaPerWetness, u.getWater()),
                    LHConfig.extractorTicks,
                    LHConfig.extractorEUt);
            case ORE_WASHER:
                if (type.plastic || !LHConfig.washerRecipe || !hasWater(fluids, LHConfig.washerWaterLiters))
                    return null;
                outputs.add(Undergarment.createSoaked(type, u.design()));
                if (messy > 0 && LHConfig.cauldronFeces) {
                    outputs.add(new ItemStack(LHItems.FECES, Math.min(64, messy)));
                }
                return access.create(
                    stack,
                    outputs,
                    new FluidStack(FluidRegistry.WATER, LHConfig.washerWaterLiters),
                    null,
                    LHConfig.washerTicks,
                    LHConfig.washerEUt);
            case SIMPLE_WASHER:
                if (type.plastic || !LHConfig.simpleWasherRecipe || !hasWater(fluids, LHConfig.simpleWasherWaterLiters))
                    return null;
                outputs.add(Undergarment.createSoaked(type, u.design()));
                return access.create(
                    stack,
                    outputs,
                    new FluidStack(FluidRegistry.WATER, LHConfig.simpleWasherWaterLiters),
                    null,
                    LHConfig.simpleWasherTicks,
                    LHConfig.simpleWasherEUt);
            default:
                return null;
        }
    }

    private static boolean hasWater(FluidStack[] fluids, int liters) {
        return hasFluid(fluids, new FluidStack(FluidRegistry.WATER, liters));
    }

    private static boolean hasFluid(FluidStack[] fluids, FluidStack wanted) {
        long amount = 0;
        if (fluids != null) {
            for (FluidStack fluid : fluids) {
                if (fluid != null && fluid.getFluid() == wanted.getFluid()) amount += fluid.amount;
            }
        }
        return amount >= wanted.amount;
    }

    // ---- Chemical Bath: Chlorine takes the design off --------------------------------------------------------

    /** Printed diaper + Chlorine = the same diaper without design, the booster stays. */
    private static Object bleach(ItemStack stack, FluidStack[] fluids) throws Exception {
        Undergarment u = Undergarment.of(stack);
        if (!LHConfig.motiveRecipes || u.design()
            .index() == 0) return null;
        FluidStack chlorine = access.chlorine(GregTechIntegration.BLEACH_CHLORINE_LITERS);
        if (!hasFluid(fluids, chlorine)) return null;
        List<ItemStack> outputs = new ArrayList<ItemStack>();
        outputs.add(Undergarment.create(u.type(), DiaperDesign.byIndex(0), 0, 0, u.getBoosterType()));
        return access
            .create(stack, outputs, chlorine, null, GregTechIntegration.BLEACH_TICKS, GregTechIntegration.BLEACH_EUT);
    }

    // ---- Printer and Assembler: designs and the Void Diaper upgrade -------------------------------------------

    /**
     * Registered are only the recipes with a plain diaper without booster. So this looks for the recipe of the plain
     * version of the diaper and carries design and booster over: a design keeps the booster, the upgrade to a Void
     * Diaper keeps the motive. A design only goes on a plain diaper, printed ones must be bleached first.
     */
    private static Object fromPlain(final Machine machine, ItemStack[] items, int index, FluidStack[] fluids)
        throws Exception {
        ItemStack stack = items[index];
        Undergarment u = Undergarment.of(stack);
        final DiaperType type = u.type();
        final DiaperDesign design = u.design();
        final boolean printed = design.index() > 0;
        if (!printed && !u.isBoosted()) return null; // already the plain version
        if (printed && machine == Machine.PRINTER) return null;
        ItemStack plain = Undergarment.createClean(type, DiaperDesign.byIndex(0));
        plain.stackSize = stack.stackSize;
        ItemStack[] plainItems = items.clone();
        plainItems[index] = plain;

        Object found;
        SEARCHING.set(Boolean.TRUE);
        try {
            found = access.find(machine, plainItems, fluids, new Predicate<Object>() {

                @Override
                public boolean test(Object recipe) {
                    ItemStack out = access.diaperOutput(recipe);
                    if (out == null) return false;
                    if (access.changesDesign(machine, recipe)) {
                        return !printed && Undergarment.typeOf(out) == type;
                    }
                    return Undergarment.typeOf(out)
                        .isVoid() && !type.isVoid();
                }
            });
        } finally {
            SEARCHING.remove();
        }
        if (found == null) return null;
        ItemStack result = access.changesDesign(machine, found)
            ? Undergarment.create(type, Undergarment.designOf(access.diaperOutput(found)), 0, 0, u.getBoosterType())
            : Undergarment.createClean(DiaperType.VOID, design);
        return access.withDiaper(found, stack, result);
    }

    // ---- Void Diaper in the Centrifuge -----------------------------------------------------------------------

    /**
     * How much of {@code stored} one run takes out: the configured batch (0 = all), limited to what a machine holds.
     */
    private static int batch(int stored, int configuredMax, int perUnit, int machineLimit) {
        int n = configuredMax > 0 ? Math.min(stored, configuredMax) : stored;
        if (perUnit > 0) n = Math.min(n, Math.max(1, machineLimit / perUnit));
        return n;
    }

    /** A Centrifuge gives only one fluid per run, so the Ammonia comes out first and the water in the runs after it. */
    private static Object emptyVoidDiaper(ItemStack used) throws Exception {
        ItemStack rest = used.copy();
        rest.stackSize = 1;
        Undergarment u = Undergarment.of(rest);
        int urine = u.getLiquids() - u.getWater();
        int wet = batch(
            urine > 0 ? urine : u.getWater(),
            LHConfig.voidCentrifugeMaxWetPerRun,
            urine > 0 ? LHConfig.centrifugeAmmoniaPerWetness : LHConfig.waterPerWetness,
            LHConfig.voidCentrifugeEUt <= 32 ? LV_TANK : MV_TANK);
        int messy = batch(
            u.getSolids(),
            LHConfig.voidCentrifugeMaxMessyPerRun,
            LHConfig.centrifugeFecesPerMessiness,
            MAX_FECES);
        u.setLiquids(u.getLiquids() - wet);
        u.setSolids(u.getSolids() - messy);

        List<ItemStack> outputs = new ArrayList<ItemStack>();
        outputs.add(rest);
        for (int left = messy * LHConfig.centrifugeFecesPerMessiness; left > 0; left -= 64) {
            outputs.add(new ItemStack(LHItems.FECES, Math.min(64, left)));
        }
        return access.create(
            used,
            outputs,
            null,
            urine > 0 ? access.ammonia((long) wet * LHConfig.centrifugeAmmoniaPerWetness) : access.water(wet),
            LHConfig.voidCentrifugeTicks,
            LHConfig.voidCentrifugeEUt);
    }

    // ---- startup check ---------------------------------------------------------------------------------------

    /**
     * Once at startup, after the recipes are registered: looks up diapers without a recipe of their own in every map
     * and checks that the input filter accepts every type. Logs the result, a warning means the mixin is missing.
     */
    static void selfTest() {
        try {
            if (access == null) access = new Access();
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Diaper recipe lookup is not available: %s", t);
            t.printStackTrace();
            return;
        }
        DiaperDesign design = DiaperDesign.byIndex(3);
        ItemStack plastic = Undergarment.create(DiaperType.NANO_DOUBLE, design, 5, 3, Undergarment.BOOSTER_NANO);
        ItemStack cloth = Undergarment.create(DiaperType.CLOTH_DOUBLE, design, 2, 1, Undergarment.BOOSTER_NIGHT);
        ItemStack voidDiaper = Undergarment
            .create(DiaperType.VOID, DiaperDesign.byIndex(0), 1000, 100, Undergarment.BOOSTER_NONE);
        ItemStack voidWater = Undergarment.createClean(DiaperType.VOID, DiaperDesign.byIndex(0));
        Undergarment.of(voidWater)
            .addWater(1000);
        FluidStack[] water = { new FluidStack(FluidRegistry.WATER, 16000) };
        if (LHConfig.centrifugeRecipe) {
            for (Machine m : new Machine[] { Machine.CENTRIFUGE, Machine.INDUSTRIAL_CENTRIFUGE }) {
                check(m, plastic, null, true);
                check(m, voidDiaper, null, true);
                check(m, voidWater, null, true);
            }
        }
        if (LHConfig.extractorFecesPerMessiness > 0) check(Machine.EXTRACTOR, plastic, null, true);
        if (LHConfig.fluidExtractorAmmoniaPerWetness > 0) check(Machine.FLUID_EXTRACTOR, plastic, null, true);
        if (LHConfig.washerRecipe) check(Machine.ORE_WASHER, cloth, water, false);
        if (LHConfig.simpleWasherRecipe) check(Machine.SIMPLE_WASHER, cloth, water, false);
        checkPacks();
        if (LHConfig.extractorFecesPerMessiness > 0) checkPotties(Machine.EXTRACTOR);
        if (LHConfig.fluidExtractorAmmoniaPerWetness > 0) checkPotties(Machine.FLUID_EXTRACTOR);
        if (LHConfig.motiveRecipes) {
            checkDesign(Machine.PRINTER);
            checkDesign(Machine.ASSEMBLER);
            try {
                check(
                    Machine.CHEMICAL_BATH,
                    Undergarment.create(DiaperType.NANO_DOUBLE, design, 0, 0, Undergarment.BOOSTER_NANO),
                    new FluidStack[] { access.chlorine(1000) },
                    true);
            } catch (Throwable t) {
                FMLLog.warning("[LittleHorizons] Could not test the bleaching recipes: %s", t);
            }
        }
    }

    private static void check(Machine machine, ItemStack diaper, FluidStack[] fluids, boolean plasticToo) {
        try {
            boolean found = access.find(machine, new ItemStack[] { diaper }, fluids, null) != null;
            String rejected = "";
            for (DiaperType type : DiaperType.values()) {
                if (type.isVoid() || type.plastic && !plasticToo) continue;
                if (!access.accepts(machine, Undergarment.createClean(type, DiaperDesign.byIndex(0)))) {
                    rejected += " " + type.key;
                }
            }
            log(machine, diaper.getDisplayName(), found, rejected);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not test the diaper recipes in %s: %s", machine.field, t);
        }
    }

    private static void checkPacks() {
        try {
            ItemStack pack = ItemDiaperPack.create(DiaperType.NANO_DOUBLE, DiaperDesign.byIndex(3));
            boolean found = access.find(Machine.UNPACKAGER, new ItemStack[] { pack }, null, null) != null;
            String rejected = "";
            for (DiaperType type : DiaperType.values()) {
                if (!access.accepts(Machine.UNPACKAGER, ItemDiaperPack.create(type, DiaperDesign.byIndex(0)))) {
                    rejected += " " + type.key;
                }
            }
            log(Machine.UNPACKAGER, pack.getDisplayName(), found, rejected);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not test the Diaper Pack recipes: %s", t);
        }
    }

    private static void checkPotties(Machine machine) {
        try {
            ItemStack potty = new ItemStack(LHBlocks.POTTY, 1, 3);
            TileEntityPotty.setContents(potty, 3, 2, 1);
            boolean found = access.find(machine, new ItemStack[] { potty }, null, null) != null;
            String rejected = "";
            for (int color = 0; color < ItemPacifier.COLOR_KEYS.length; color++) {
                ItemStack other = new ItemStack(LHBlocks.POTTY, 1, color);
                TileEntityPotty.setContents(other, 1, 1, 1);
                if (!access.accepts(machine, other)) rejected += " " + ItemPacifier.COLOR_KEYS[color];
            }
            log(machine, potty.getDisplayName(), found, rejected);
            if (access.find(machine, new ItemStack[] { new ItemStack(LHBlocks.POTTY, 1, 3) }, null, null) != null) {
                FMLLog.warning("[LittleHorizons] %s would destroy an empty Potty.", machine.field);
            }
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not test the Potty recipes: %s", t);
        }
    }

    /** Swaps the plain diaper of a registered design recipe for a boosted one, and for a printed one (no recipe). */
    private static void checkDesign(Machine machine) {
        try {
            for (Object recipe : access.allRecipes(machine)) {
                ItemStack out = access.diaperOutput(recipe);
                // The Printer map also has a copy without the circuit that is only for NEI.
                if (out == null || !access.changesDesign(machine, recipe) || access.inputs(recipe).length < 2) continue;
                DiaperType type = Undergarment.typeOf(out);
                if (type.isVoid()) continue;
                DiaperDesign other = DiaperDesign.byIndex(
                    Undergarment.designOf(out)
                        .index() == 1 ? 2 : 1);
                ItemStack boosted = Undergarment.create(type, DiaperDesign.byIndex(0), 0, 0, Undergarment.BOOSTER_NANO);
                ItemStack[] items = access.inputs(access.withDiaper(recipe, boosted, out));
                Object found = access.find(machine, items, access.fluidInputs(recipe), null);
                boolean ok = found != null && ItemStack.areItemStacksEqual(
                    access.diaperOutput(found),
                    Undergarment.create(type, Undergarment.designOf(out), 0, 0, Undergarment.BOOSTER_NANO));
                log(machine, "design on a boosted diaper", ok, "");
                items = access.inputs(access.withDiaper(recipe, Undergarment.createClean(type, other), out));
                if (access.find(machine, items, access.fluidInputs(recipe), null) != null) {
                    FMLLog.warning("[LittleHorizons] %s prints on a diaper that has a design.", machine.field);
                }
                return;
            }
            FMLLog.warning("[LittleHorizons] No design recipe found in %s.", machine.field);
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not test the design recipes: %s", t);
        }
    }

    private static void log(Machine machine, String what, boolean found, String rejected) {
        if (found && rejected.isEmpty()) {
            FMLLog.info("[LittleHorizons] Diaper recipe lookup is active in %s (%s).", machine.field, what);
        } else {
            FMLLog.warning(
                "[LittleHorizons] Diaper recipe lookup in %s (%s): recipe found=%s, types not accepted:%s",
                machine.field,
                what,
                found,
                rejected.isEmpty() ? " none" : rejected);
        }
    }

    // ---- reflection ------------------------------------------------------------------------------------------

    private static final class Access {

        final Map<Object, Machine> machines = new IdentityHashMap<Object, Machine>();
        private final Object[] maps = new Object[Machine.values().length];
        private final Constructor<?> newRecipe;
        private final Method copyRecipe;
        private final Field nbtSensitive;
        private final Field itemInputs;
        private final Field itemOutputs;
        private final Field fluidInputs;
        private final Object ammonia;
        private final Object chlorine;
        private final Method getGas;
        private final Method newQuery;
        private final Method queryItems;
        private final Method queryFluids;
        private final Method queryCaching;
        private final Method queryFilter;
        private final Method queryFind;
        private final Method containsInput;
        private final Method getAllRecipes;

        Access() throws Exception {
            Class<?> recipeMaps = Class.forName("gregtech.api.recipe.RecipeMaps");
            Class<?> mapClass = Class.forName("gregtech.api.recipe.RecipeMap");
            Method getBackend = mapClass.getMethod("getBackend");
            for (Machine machine : Machine.values()) {
                Object map = recipeMaps.getField(machine.field)
                    .get(null);
                maps[machine.ordinal()] = map;
                machines.put(getBackend.invoke(map), machine);
            }
            Class<?> recipeClass = Class.forName("gregtech.api.util.GTRecipe");
            // optimize, inputs, outputs, special item, chances (item in / out, fluid in / out), fluid inputs, fluid
            // outputs, duration, EU/t, special value
            newRecipe = recipeClass.getConstructor(
                boolean.class,
                ItemStack[].class,
                ItemStack[].class,
                Object.class,
                int[].class,
                int[].class,
                int[].class,
                int[].class,
                FluidStack[].class,
                FluidStack[].class,
                int.class,
                int.class,
                int.class);
            copyRecipe = recipeClass.getMethod("copy");
            nbtSensitive = recipeClass.getField("isNBTSensitive");
            itemInputs = recipeClass.getField("mInputs");
            itemOutputs = recipeClass.getField("mOutputs");
            fluidInputs = recipeClass.getField("mFluidInputs");
            Class<?> materials = Class.forName("gregtech.api.enums.Materials");
            ammonia = materials.getField("Ammonia")
                .get(null);
            chlorine = materials.getField("Chlorine")
                .get(null);
            getGas = materials.getMethod("getGas", long.class);
            newQuery = mapClass.getMethod("findRecipeQuery");
            Class<?> query = newQuery.getReturnType();
            queryItems = query.getMethod("items", ItemStack[].class);
            queryFluids = query.getMethod("fluids", FluidStack[].class);
            queryCaching = query.getMethod("caching", boolean.class);
            queryFilter = query.getMethod("filter", Predicate.class);
            queryFind = query.getMethod("find");
            containsInput = mapClass.getMethod("containsInput", ItemStack.class);
            getAllRecipes = mapClass.getMethod("getAllRecipes");
        }

        FluidStack ammonia(long liters) throws Exception {
            return liters > 0 ? (FluidStack) getGas.invoke(ammonia, liters) : null;
        }

        /** Null if nothing would come out. */
        FluidStack water(int units) {
            long liters = (long) units * LHConfig.waterPerWetness;
            return liters > 0 ? new FluidStack(FluidRegistry.WATER, (int) Math.min(Integer.MAX_VALUE, liters)) : null;
        }

        /** For a machine with one fluid output: Ammonia, or Water if there is no Ammonia inside. */
        FluidStack fluid(int urine, int ammoniaPerUnit, int water) throws Exception {
            FluidStack out = ammonia((long) urine * ammoniaPerUnit);
            return out != null ? out : water(water);
        }

        FluidStack chlorine(long liters) throws Exception {
            return (FluidStack) getGas.invoke(chlorine, liters);
        }

        /** One diaper, Diaper Pack or Potty in, matched with its exact NBT. Null if nothing would come out. */
        Object create(ItemStack diaper, List<ItemStack> outputs, FluidStack fluidIn, FluidStack fluidOut, int ticks,
            int euPerTick) throws Exception {
            if (outputs.isEmpty() && fluidOut == null) return null;
            ItemStack input = diaper.copy();
            input.stackSize = 1;
            Object recipe = newRecipe.newInstance(
                false,
                new ItemStack[] { input },
                outputs.toArray(new ItemStack[0]),
                null,
                null,
                null,
                null,
                null,
                fluidIn != null ? new FluidStack[] { fluidIn } : new FluidStack[0],
                fluidOut != null ? new FluidStack[] { fluidOut } : new FluidStack[0],
                ticks,
                euPerTick,
                0);
            // Exact NBT match: a cached recipe is never reused for a diaper with a different fill level.
            nbtSensitive.setBoolean(recipe, true);
            return recipe;
        }

        /** Copy of a registered recipe with another diaper as input and output, everything else unchanged. */
        Object withDiaper(Object recipe, ItemStack diaper, ItemStack result) throws Exception {
            Object copy = copyRecipe.invoke(recipe);
            ItemStack[] inputs = inputs(recipe).clone();
            for (int i = 0; i < inputs.length; i++) {
                if (inputs[i] == null || !(inputs[i].getItem() instanceof ItemDiaper)) continue;
                inputs[i] = diaper.copy();
                inputs[i].stackSize = 1;
                break;
            }
            itemInputs.set(copy, inputs);
            itemOutputs.set(copy, new ItemStack[] { result });
            return copy;
        }

        ItemStack[] inputs(Object recipe) throws IllegalAccessException {
            return (ItemStack[]) itemInputs.get(recipe);
        }

        FluidStack[] fluidInputs(Object recipe) throws IllegalAccessException {
            return (FluidStack[]) fluidInputs.get(recipe);
        }

        /** The first output if it is a diaper, else null. */
        ItemStack diaperOutput(Object recipe) {
            try {
                ItemStack[] out = (ItemStack[]) itemOutputs.get(recipe);
                return out != null && out.length > 0 && out[0] != null && out[0].getItem() instanceof ItemDiaper
                    ? out[0]
                    : null;
            } catch (IllegalAccessException e) {
                return null;
            }
        }

        /** Whether the recipe puts a design on a diaper: all of ours in the Printer, those with a motive otherwise. */
        boolean changesDesign(Machine machine, Object recipe) {
            if (machine == Machine.PRINTER) return diaperOutput(recipe) != null;
            try {
                for (ItemStack in : inputs(recipe)) {
                    if (in != null && in.getItem() instanceof ItemMotive) return true;
                }
                return false;
            } catch (IllegalAccessException e) {
                return false;
            }
        }

        Object find(Machine machine, ItemStack[] items, FluidStack[] fluids, Predicate<Object> filter)
            throws Exception {
            Object query = newQuery.invoke(maps[machine.ordinal()]);
            queryItems.invoke(query, (Object) items);
            queryFluids.invoke(query, (Object) (fluids != null ? fluids : new FluidStack[0]));
            queryCaching.invoke(query, false);
            if (filter != null) queryFilter.invoke(query, filter);
            return queryFind.invoke(query);
        }

        boolean accepts(Machine machine, ItemStack stack) throws Exception {
            return (Boolean) containsInput.invoke(maps[machine.ordinal()], stack);
        }

        Collection<?> allRecipes(Machine machine) throws Exception {
            return (Collection<?>) getAllRecipes.invoke(maps[machine.ordinal()]);
        }
    }
}
