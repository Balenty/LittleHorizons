package com.littlehorizons.mod;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import com.littlehorizons.mod.undergarment.DiaperType;

import cpw.mods.fml.common.FMLLog;

public final class LHConfig {

    // ---- diapers ---------------------------------------------------------------------------------------------
    public static int pullUpMaxLiquids = 2;
    public static int pullUpMaxSolids = 1;
    public static int clothMaxLiquids = 4;
    public static int clothMaxSolids = 2;
    public static int plasticMaxLiquids = 7;
    public static int plasticMaxSolids = 4;
    public static int sapMaxLiquids = 9;
    public static int sapMaxSolids = 5;
    public static int nightMaxLiquids = 11;
    public static int nightMaxSolids = 6;
    public static int nanoMaxLiquids = 13;
    public static int nanoMaxSolids = 7;
    /** Leggings armor points of the diapers (ISpecialArmor reads this dynamically per NBT type). */
    public static int pullUpArmorPoints = 1;
    public static int clothArmorPoints = 3;
    public static int plasticArmorPoints = 5;
    public static int sapArmorPoints = 6;
    public static int nightArmorPoints = 7;
    public static int nanoArmorPoints = 8;
    public static int voidArmorPoints = 9;
    public static int bootiesArmorPoints = 1;
    public static int grippySocksArmorPoints = 2;
    /** Double diapers: armor points on top of the single diaper of the same material. */
    public static int doubleClothArmorBonus = 1;
    public static int doublePlasticArmorBonus = 1;
    public static int doubleSapArmorBonus = 1;
    public static int doubleNightArmorBonus = 1;
    public static int doubleNanoArmorBonus = 1;
    /** Double diaper (two diapers crafted together): capacity = single capacity times this, rounded up. */
    public static float doubleCapacityFactor = 1.5F;
    /** Double diaper: extra percent of slowdown while it is full, on top of the normal full-diaper slowdown. */
    public static int doubleFullExtraSlowPercent = 15;

    // ---- messages and effects ----------------------------------------------------------------------------------
    public static boolean accidentMessages = true;
    /** How long (ticks) an accident roots the player. 20 ticks = 1 second. 0 = off. */
    public static int accidentRootTicks = 30;
    /** Slow-down level while the worn diaper is full (0 = 15% slower, 1 = 30%, ...). -1 = off. */
    public static int fullDiaperSlowness = 0;
    /** An accident in trousers without a diaper: slow-down level (0 = 15% slower, 1 = 30%, ...) and its duration. */
    public static int pantsSlowLevel = 1;
    public static int pantsSlowSeconds = 120;
    /** An accident with nothing worn on the legs: frozen with shame for this many seconds. */
    public static int nakedFreezeSeconds = 15;
    /** Washing a diaper in a cauldron gives 1 feces per messiness. */
    public static boolean cauldronFeces = true;
    /** When false, disables all accident leakage: no Urine Puddles and no Feces drops. */
    public static boolean enableLeakage = true;
    /** Bathing: a worn diaper soaks up water, one Wetness every so many seconds. */
    public static boolean bathSoaking = true;
    public static int bathSoakSeconds = 5;
    /** Void Diaper: swallows source blocks of water while its wearer is in the water. */
    public static boolean voidDiaperDrinksWater = true;
    public static int voidDiaperWetPerWaterBlock = 10;
    /** Potion of Shrinking and Potion of Growth, looks only. false = no recipes, and drinking does nothing. */
    public static boolean sizePotions = true;
    public static int sizePotionHours = 24;
    /** Average seconds until a Urine Puddle evaporates on its own (0 = never). */
    public static int puddleEvaporateSeconds = 600;
    /** How many Urine Puddles a Rag / Mop can wipe before reaching 0% (must be washed). */
    public static int ragCapacity = 3;
    public static int mopCapacity = 10;
    /** Tinkers' Construct Drying Rack: seconds per stain level to dry an Underpad clean (0 = off). */
    public static int underpadDryingSeconds = 30;
    /** Diaper Boosters: extra Wet / Messy capacity buffer while tucked into a worn diaper. */
    public static int boosterWet = 2;
    public static int boosterMess = 1;
    public static int sapBoosterWet = 4;
    public static int sapBoosterMess = 2;
    public static int nightBoosterWet = 6;
    public static int nightBoosterMess = 3;
    public static int nanoBoosterWet = 7;
    public static int nanoBoosterMess = 4;
    /**
     * Registry name of the fertilizer item (modid:name or modid:name:meta), made from feces in the chemical reactor.
     */
    public static String fertilizerItem = "cropsnh:fertilizer";

    // ---- server ------------------------------------------------------------------------------------------------
    /** Key of the metabolism preset forced on everyone, empty = none. A command in the world overrides it. */
    public static String forcedPreset = "";
    /** Tell operators and the log about changes that players make to their own metabolism settings. */
    public static boolean notifyAdminsOfPlayerChanges = true;
    /** Single player worlds opened to LAN skip the Minecraft account check, for testing with a second instance. */
    public static boolean allowOfflineLan = false;

    // ---- Ride-On Car --------------------------------------------------------------------------------------------
    /** Top speed in blocks per second (walking 4.3, sprinting 5.6, average horse about 9.7). */
    public static float rideOnCarSpeed = 7.0F;

    // ---- HUD (client) ------------------------------------------------------------------------------------------
    public static boolean hudEnabled = true;
    /** 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right. */
    public static int hudCorner = 0;
    public static int hudOffsetX = 4;
    public static int hudOffsetY = 4;
    /** Size of one sprite in GUI pixels (the sprites are 64x64). */
    public static int hudSize = 32;
    /** Character mascot theme folder under textures/gui/hud/characters/ (e.g. "white_wolf"). */
    public static String hudCharacter = "white_wolf";

    // ---- diaper rash and baby powder ---------------------------------------------------------------------------
    public static float rashDamage = 1.0F;
    public static int rashMinSeconds = 40;
    public static int rashMaxSeconds = 100;
    public static boolean rashCanKill = false;
    public static int powderMinutes = 5;
    public static int rashCreamMinutes = 20;

    // ---- changing table ----------------------------------------------------------------------------------------
    public static boolean changeRequiresFull = false;
    public static boolean changeNeedsFreshDiaper = true;
    public static int selfChangeSeconds = 30;
    public static int wipesSelfChangeSeconds = 20;
    public static int selfChangeBuffPercent = 25;
    public static int wipesBuffBonus = 50;
    public static int changeRegenMinutes = 30;
    public static int changeHasteMinutes = 15;

    // ---- sleep / bedwetting ------------------------------------------------------------------------------------
    public static boolean bedwettingEnabled = true;
    public static float bedwettingWetChance = 0.75F;
    public static float bedwettingMessChance = 0.40F;
    public static int bedwettingMaxUnits = 2;

    // ---- eating ------------------------------------------------------------------------------------------------
    public static boolean eatingEffects = true;
    public static float eatWetPressure = 0.05F;
    public static float eatMessPressure = 0.08F;
    public static float drinkWetPressure = 0.10F;
    public static float drinkMessPressure = 0.02F;
    public static int pressureFadeSeconds = 1200;
    public static int foodReferenceHunger = 4;
    public static float foodScaleMin = 0.1F;
    public static float foodScaleMax = 4.0F;
    public static int urgeDelayMinSeconds = 30;
    public static int urgeDelayMaxSeconds = 90;
    /** After the pause that follows relief, a light urge (Minor) starts (upstream 0.1.14). false = just reset. */
    public static boolean minorAfterDelay = true;

    // ---- GregTech: the diapers are destroyed by these machines -------------------------------------------------
    /** Fluid Extractor (MV): litres of ammonia per wetness. 0 = no recipe. */
    public static int fluidExtractorAmmoniaPerWetness = 200;
    /** Centrifuge and Fluid Extractor: litres of Water per Wet that is only water. */
    public static int waterPerWetness = 100;
    /** Extractor (MV): feces per messiness. 0 = no recipe. */
    public static int extractorFecesPerMessiness = 4;
    /** Fluid Extractor: litres of methane per feces. 0 = no recipe. */
    public static int fecesMethane = 100;
    /** Chemical Reactor: litres of water for 1 feces + 3 ash. */
    public static int reactorWaterLiters = 200;
    /** Assembler: two clean diapers give one double diaper. */
    public static boolean assemblerRecipe = true;
    /** Assembler: String for a Double Cloth Diaper, litres of Glue for a Double Plastic Diaper. */
    public static int doubleClothString = 4;
    public static int doublePlasticGlueLiters = 72;
    public static int assemblerEUt = 30;
    public static int assemblerTicks = 100;
    /** Unpackager: opens a Diaper Pack. */
    public static int unpackagerEUt = 16;
    public static int unpackagerTicks = 40;
    /**
     * Diaper Factory: machine ID, duration and materials for one pack of 16 single diapers. Every ingredient is about
     * 25 % below 16 diapers from the Assembler and Printer. The pulp, sheet and dye keys were renamed with new
     * defaults.
     */
    public static int diaperFactoryId = 26600;
    public static int diaperFactoryTicks = 800;
    public static int diaperFactoryGlueLiters = 1728;
    public static int diaperFactoryDyeLitersPerPack = 864;
    public static int diaperFactorySheetsPerPack = 36;
    public static int diaperFactoryPulpPlastic = 96;
    public static int diaperFactoryPulpSap = 48;
    public static int diaperFactoryPulpNight = 60;
    public static int diaperFactoryPulpNano = 60;
    public static int diaperFactorySapPolymer = 48;
    public static int diaperFactoryNightPolymer = 72;
    public static int diaperFactoryNanoPolymer = 72;
    /** Ore Washer: a used diaper is washed like in a cauldron (feces + clean diaper), using water and energy. */
    public static boolean washerRecipe = true;
    public static int washerWaterLiters = 200;
    public static int washerEUt = 16;
    public static int washerTicks = 100;
    /** Simple Wash mode (Steam Washer / Simple Washer): quick cleaning, no feces. */
    public static boolean simpleWasherRecipe = true;
    public static int simpleWasherWaterLiters = 100;
    public static int simpleWasherEUt = 16;
    public static int simpleWasherTicks = 20;
    /** Printer: clean plain diaper + dye + circuit = printed diaper. Chemical Bath: Chlorine makes it plain again. */
    public static boolean motiveRecipes = true;
    public static int printerDyeLiters = 72;
    public static int printerEUt = 16;
    public static int printerTicks = 200;
    /** Only for motives left over from before the designs were printed directly. */
    public static int motiveGlueLiters = 36;
    /** Assembler: litres of Glue for a Plastic Diaper. */
    public static int plasticDiaperGlueLiters = 144;
    /** Chemical Reactor: 1 feces + 3 ash + water give 1 fertilizer. */
    public static boolean reactorRecipe = true;
    public static int reactorEUt = 30;
    public static int reactorTicks = 200;
    public static int extractorEUt = 120;
    public static int extractorTicks = 100;
    /** Centrifuge (LV). */
    public static boolean centrifugeRecipe = true;
    public static int centrifugeAmmoniaPerWetness = 100;
    public static int centrifugeFecesPerMessiness = 2;
    public static int centrifugePlasticCellulose = 4;
    public static int centrifugePlasticSheets = 2;
    public static int centrifugeSapCellulose = 2;
    public static int centrifugeSapSheets = 2;
    public static int centrifugeSapSodium = 2;
    /** Polymer = Superabsorbent Polymer from a Night Diaper, Surface-Crosslinked SAP from a Nano Diaper. */
    public static int centrifugeNightCellulose = 2;
    public static int centrifugeNightSheets = 2;
    public static int centrifugeNightPolymer = 2;
    public static int centrifugeNanoCellulose = 2;
    public static int centrifugeNanoSheets = 2;
    public static int centrifugeNanoPolymer = 2;
    /** MV SAP chemical chain & MV Assembler settings. */
    public static boolean sapChainRecipe = true;
    public static int sapChemEUt = 120;
    public static int sapChemTicks = 200;
    public static int sapMaceratorEUt = 16;
    public static int sapMaceratorTicks = 100;
    public static int sapAssemblerEUt = 120;
    public static int sapAssemblerTicks = 100;
    /** Night Diaper (HV) and Nano Diaper (IV) Assembler recipes, also for their double variants. */
    public static int nightAssemblerEUt = 480;
    public static int nightAssemblerTicks = 100;
    public static int nanoAssemblerEUt = 7680;
    public static int nanoAssemblerTicks = 100;
    /** High-tier superabsorbent polymers (Chemical Reactor): HV and IV. 0 L or false = no recipe. */
    public static boolean surfaceCrosslinkedSapRecipe = true;
    public static int surfaceCrosslinkedSapEUt = 480;
    public static int surfaceCrosslinkedSapTicks = 200;
    public static int surfaceCrosslinkedSapGlycolLiters = 1000;
    public static boolean grapheneSapRecipe = true;
    public static int grapheneSapEUt = 7680;
    public static int grapheneSapTicks = 300;
    public static int grapheneSapAcidLiters = 1000;
    /** Void Diaper: LuV Assembler recipe and emptying in the Centrifuge (dynamic recipe, keeps the diaper). */
    public static int voidAssemblerEUt = 30720;
    public static int voidAssemblerTicks = 400;
    public static int voidCentrifugeEUt = 120;
    public static int voidCentrifugeTicks = 100;
    public static int voidCentrifugeMaxWetPerRun = 64;
    public static int voidCentrifugeMaxMessyPerRun = 32;
    /** Registry name of the cellulose item (GT++ Cellulose Pulp by default). */
    public static String celluloseItem = "miscutils:item.BasicAgrichemItem:11";
    public static int centrifugeEUt = 30;
    public static int centrifugeTicks = 200;
    /** Centrifuge (LV): litres of ammonia per wiped puddle from a soaked Rag or Mop. 0 = no recipe. */
    public static int puddleAmmonia = 100;
    /** Fluid Extractor (MV): litres of ammonia per wiped puddle from a Rag or Mop (destroys tool). 0 = no recipe. */
    public static int fluidExtractorPuddleAmmonia = 200;

    private LHConfig() {}

    private static File configFile;

    /** Writes the HUD values (set by the HUD buttons and the position screen) back to the config file. */
    public static void saveHud() {
        if (configFile == null) return;
        Configuration cfg = new Configuration(configFile);
        try {
            cfg.load();
            cfg.get("hud", "hudEnabled", true)
                .set(hudEnabled);
            cfg.get("hud", "hudCorner", 0)
                .set(hudCorner);
            cfg.get("hud", "hudOffsetX", 4)
                .set(hudOffsetX);
            cfg.get("hud", "hudOffsetY", 4)
                .set(hudOffsetY);
            cfg.get("hud", "hudSize", 32)
                .set(hudSize);
            cfg.get("hud", "hudCharacter", "white_wolf")
                .set(hudCharacter);
        } finally {
            cfg.save();
        }
    }

    /**
     * Int property whose default changed. The key was renamed, so the new default also applies to existing config
     * files. A value under the old key is carried over only if it had been changed by hand; the old key is removed.
     */
    private static int renamedInt(Configuration cfg, String category, String key, String oldKey, int oldDefault,
        int newDefault, int min, int max, String comment) {
        if (cfg.hasKey(category, oldKey)) {
            int old = cfg.get(category, oldKey, oldDefault)
                .getInt(oldDefault);
            boolean custom = old != oldDefault && !cfg.hasKey(category, key);
            if (custom) {
                cfg.get(category, key, newDefault)
                    .set(old);
            }
            cfg.getCategory(category)
                .remove(oldKey);
            FMLLog.info(
                "[LittleHorizons] Config: %s.%s (%d) replaced by %s (%s).",
                category,
                oldKey,
                old,
                key,
                custom ? "custom value kept" : "new default " + newDefault);
        }
        return cfg.getInt(key, category, newDefault, min, max, comment);
    }

    /** Like {@link #renamedInt} for a float property. */
    private static float renamedFloat(Configuration cfg, String category, String key, String oldKey, float oldDefault,
        float newDefault, float min, float max, String comment) {
        if (cfg.hasKey(category, oldKey)) {
            String text = cfg.get(category, oldKey, Float.toString(oldDefault))
                .getString();
            float old = oldDefault;
            try {
                old = Float.parseFloat(text);
            } catch (NumberFormatException ignored) {
                // unreadable: treat it like the old default
            }
            boolean custom = Math.abs(old - oldDefault) > 0.0001F && !cfg.hasKey(category, key);
            if (custom) {
                cfg.get(category, key, Float.toString(newDefault))
                    .set(Float.toString(old));
            }
            cfg.getCategory(category)
                .remove(oldKey);
            FMLLog.info(
                "[LittleHorizons] Config: %s.%s (%s) replaced by %s (%s).",
                category,
                oldKey,
                text,
                key,
                custom ? "custom value kept" : "new default " + newDefault);
        }
        return cfg.getFloat(key, category, newDefault, min, max, comment);
    }

    public static void load(File file) {
        configFile = file;
        Configuration cfg = new Configuration(file);
        try {
            cfg.load();

            String d = "diapers";
            pullUpMaxLiquids = cfg.getInt("pullUpMaxLiquids", d, 2, 1, 100, "Pull-Up: wetness capacity.");
            pullUpMaxSolids = cfg.getInt("pullUpMaxSolids", d, 1, 0, 100, "Pull-Up: messiness capacity.");
            clothMaxLiquids = renamedInt(
                cfg,
                d,
                "clothWetCapacity",
                "clothMaxLiquids",
                3,
                4,
                1,
                100,
                "Cloth Diaper: wetness capacity.");
            clothMaxSolids = cfg.getInt("clothMaxSolids", d, 2, 1, 100, "Cloth Diaper: messiness capacity.");
            plasticMaxLiquids = renamedInt(
                cfg,
                d,
                "plasticWetCapacity",
                "plasticMaxLiquids",
                6,
                7,
                1,
                100,
                "Plastic Diaper: wetness capacity.");
            plasticMaxSolids = cfg.getInt("plasticMaxSolids", d, 4, 1, 100, "Plastic Diaper: messiness capacity.");
            sapMaxLiquids = cfg.getInt("sapMaxLiquids", d, 9, 1, 100, "SAP Diaper: wetness capacity.");
            sapMaxSolids = cfg.getInt("sapMaxSolids", d, 5, 1, 100, "SAP Diaper: messiness capacity.");
            nightMaxLiquids = renamedInt(
                cfg,
                d,
                "nightWetCapacity",
                "nightMaxLiquids",
                9,
                11,
                1,
                100,
                "Night Diaper: wetness capacity.");
            nightMaxSolids = renamedInt(
                cfg,
                d,
                "nightMessyCapacity",
                "nightMaxSolids",
                5,
                6,
                1,
                100,
                "Night Diaper: messiness capacity.");
            nanoMaxLiquids = renamedInt(
                cfg,
                d,
                "nanoWetCapacity",
                "nanoMaxLiquids",
                9,
                13,
                1,
                100,
                "Nano Diaper: wetness capacity.");
            nanoMaxSolids = renamedInt(
                cfg,
                d,
                "nanoMessyCapacity",
                "nanoMaxSolids",
                5,
                7,
                1,
                100,
                "Nano Diaper: messiness capacity.");
            pullUpArmorPoints = renamedInt(
                cfg,
                "balance",
                "pullUpArmorPoints",
                "pullUpArmor",
                2,
                1,
                0,
                20,
                "Armor points of a Pull-Up (leggings).");
            clothArmorPoints = cfg.getInt(
                "clothArmor",
                "balance",
                3,
                0,
                20,
                "Armor points of the Cloth Diaper (leggings). Requires a restart.");
            plasticArmorPoints = renamedInt(
                cfg,
                "balance",
                "plasticDiaperArmorPoints",
                "plasticArmorPoints",
                6,
                5,
                0,
                20,
                "Armor points of the Plastic Diaper (leggings). Requires a restart.");
            sapArmorPoints = renamedInt(
                cfg,
                "balance",
                "sapDiaperArmorPoints",
                "sapArmorPoints",
                7,
                6,
                0,
                20,
                "Armor points of the SAP Diaper (leggings).");
            nightArmorPoints = cfg
                .getInt("nightArmorPoints", "balance", 7, 0, 20, "Armor points of the Night Diaper (leggings).");
            nanoArmorPoints = cfg
                .getInt("nanoArmorPoints", "balance", 8, 0, 20, "Armor points of the Nano Diaper (leggings).");
            voidArmorPoints = cfg
                .getInt("voidArmorPoints", "balance", 9, 0, 20, "Armor points of the Void Diaper (leggings).");
            bootiesArmorPoints = cfg.getInt(
                "bootiesArmorPoints",
                "balance",
                1,
                0,
                20,
                "Armor points of the Booties (boots). Requires a restart.");
            grippySocksArmorPoints = cfg.getInt(
                "grippySocksArmorPoints",
                "balance",
                2,
                0,
                20,
                "Armor points of the Grippy Socks (boots). Requires a restart.");
            doubleClothArmorBonus = cfg.getInt(
                "doubleClothArmorBonus",
                "balance",
                1,
                0,
                20,
                "Extra armor points of the Double Cloth Diaper on top of the Cloth Diaper (3 -> 4). Requires a restart.");
            doublePlasticArmorBonus = cfg.getInt(
                "doublePlasticArmorExtra",
                "balance",
                1,
                0,
                20,
                "Extra armor points of the Double Plastic Diaper on top of the Plastic Diaper (5 -> 6). "
                    + "Requires a restart.");
            doubleSapArmorBonus = cfg.getInt(
                "doubleSapArmorExtra",
                "balance",
                1,
                0,
                20,
                "Extra armor points of the Double SAP Diaper on top of the SAP Diaper (6 -> 7).");
            doubleNightArmorBonus = cfg.getInt(
                "doubleNightArmorExtra",
                "balance",
                1,
                0,
                20,
                "Extra armor points of the Double Night Diaper on top of the Night Diaper (7 -> 8).");
            doubleNanoArmorBonus = cfg.getInt(
                "doubleNanoArmorExtra",
                "balance",
                1,
                0,
                20,
                "Extra armor points of the Double Nano Diaper on top of the Nano Diaper (8 -> 9).");
            doubleCapacityFactor = renamedFloat(
                cfg,
                d,
                "doubleCapacityMultiplier",
                "doubleCapacityFactor",
                1.75F,
                1.5F,
                1.0F,
                4.0F,
                "Double diaper (two diapers crafted together): capacity is the single capacity times this, rounded up. "
                    + "Needs a restart.");
            doubleFullExtraSlowPercent = cfg.getInt(
                "doubleFullExtraSlowPercent",
                d,
                15,
                0,
                90,
                "Double diaper: extra percent of slowdown while it is full, on top of fullDiaperSlowness. 0 = off. "
                    + "A double diaper that is not full does not slow you down.");

            accidentMessages = cfg
                .getBoolean("accidentMessages", "messages", true, "Send chat messages for accidents, urges and so on.");
            accidentRootTicks = cfg.getInt(
                "accidentRootTicks",
                "effects",
                30,
                0,
                200,
                "How long an accident roots the player, in ticks (20 = 1 second). 0 disables it.");
            fullDiaperSlowness = cfg.getInt(
                "fullDiaperSlowness",
                "effects",
                0,
                -1,
                5,
                "Slow-down while the worn diaper is full, until it is changed: 0 = 15% slower, 1 = 30%, 2 = 45% ... "
                    + "-1 disables it. (Not a potion effect, so no icon or particles.)");
            pantsSlowLevel = cfg.getInt(
                "pantsSlowLevel",
                "effects",
                1,
                -1,
                5,
                "Accident in trousers but without a diaper: slow-down level (0 = 15% slower, 1 = 30%, ...). -1 = off.");
            pantsSlowSeconds = cfg.getInt(
                "pantsSlowSeconds",
                "effects",
                120,
                0,
                3600,
                "Accident in trousers but without a diaper: how long the slow-down lasts, in seconds.");
            nakedFreezeSeconds = cfg.getInt(
                "nakedFreezeSeconds",
                "effects",
                15,
                0,
                600,
                "Accident with nothing worn on the legs: how long you are frozen with shame, in seconds. 0 = off.");
            cauldronFeces = cfg.getBoolean(
                "cauldronFeces",
                "effects",
                true,
                "Washing a diaper in a cauldron gives 1 feces per messiness. false = the diaper is just cleaned.");
            enableLeakage = cfg.getBoolean(
                "enableLeakage",
                "effects",
                true,
                "When false, disables all accident leakage: no Urine Puddles and no Feces drops.");
            bathSoaking = cfg.getBoolean(
                "bathSoaking",
                "effects",
                true,
                "A worn diaper soaks up water while you stand in it up to the hip. This water never becomes Ammonia.");
            bathSoakSeconds = cfg
                .getInt("bathSoakSeconds", "effects", 5, 1, 600, "Seconds in the water per 1 Wetness of water.");
            voidDiaperDrinksWater = cfg.getBoolean(
                "voidDiaperDrinksWater",
                "effects",
                true,
                "A Void Diaper swallows one source block of water per second while its wearer is in the water up to the "
                    + "hip. The blocks are gone.");
            voidDiaperWetPerWaterBlock = cfg.getInt(
                "voidDiaperWetPerWaterBlock",
                "effects",
                10,
                1,
                1000,
                "Wetness a Void Diaper gets per swallowed block of water. With the default waterPerWetness of 100 L "
                    + "a value of 10 gives back exactly the 1000 L of the block.");
            sizePotions = cfg.getBoolean(
                "sizePotions",
                "effects",
                true,
                "Potion of Shrinking and Potion of Growth: a player looks smaller or bigger for a while. Looks only. "
                    + "false = no recipes, and drinking one does nothing.");
            // Replaces sizePotionMinutes (default 10); a new name, so that old config files get the new time.
            sizePotionHours = cfg.getInt(
                "sizePotionHours",
                "effects",
                24,
                1,
                1000,
                "Hours a Potion of Shrinking or Potion of Growth lasts. Only the time in the game counts.");
            puddleEvaporateSeconds = cfg.getInt(
                "puddleEvaporateSeconds",
                "effects",
                600,
                0,
                86400,
                "Average time in seconds until a Urine Puddle evaporates on its own (600 = 10 minutes). 0 = never.");
            ragCapacity = cfg.getInt(
                "ragCapacity",
                "effects",
                3,
                1,
                64,
                "How many Urine Puddles a Rag can wipe before it is completely soaked. Requires a restart.");
            mopCapacity = cfg.getInt(
                "mopCapacity",
                "effects",
                10,
                1,
                64,
                "How many Urine Puddles a Mop can wipe before it is completely soaked. Requires a restart.");
            underpadDryingSeconds = cfg.getInt(
                "underpadDryingSeconds",
                "effects",
                30,
                0,
                3600,
                "Tinkers' Construct Drying Rack: seconds per stain level to dry an Underpad back to clean. 0 = off.");
            rashCreamMinutes = cfg.getInt(
                "rashCreamMinutes",
                "effects",
                20,
                1,
                120,
                "How many minutes Diaper Rash Cream protects against diaper rash.");
            wipesBuffBonus = cfg.getInt(
                "wipesBuffBonus",
                "table",
                50,
                0,
                200,
                "Extra percent duration for Changing Table Regeneration/Haste buffs when Wet Wipes are available.");
            wipesSelfChangeSeconds = cfg.getInt(
                "wipesSelfChangeSeconds",
                "table",
                20,
                1,
                600,
                "Changing table: faster self-change time in seconds when Wet Wipes are available (default 20s instead of 30s).");
            boosterWet = cfg.getInt(
                "boosterWet",
                "diapers",
                2,
                0,
                20,
                "Diaper Cellulose Booster: extra wetness capacity added to a diaper.");
            boosterMess = cfg.getInt(
                "boosterMess",
                "diapers",
                1,
                0,
                20,
                "Diaper Cellulose Booster: extra messiness capacity added to a diaper.");
            sapBoosterWet = cfg.getInt(
                "sapBoosterWet",
                "diapers",
                4,
                0,
                20,
                "SAP Diaper Booster: extra wetness capacity added to a diaper.");
            sapBoosterMess = cfg.getInt(
                "sapBoosterMess",
                "diapers",
                2,
                0,
                20,
                "SAP Diaper Booster: extra messiness capacity added to a diaper.");
            nightBoosterWet = cfg.getInt(
                "nightBoosterWet",
                d,
                6,
                0,
                20,
                "Diaper Night Booster: extra wetness capacity added to a diaper.");
            nightBoosterMess = cfg.getInt(
                "nightBoosterMess",
                d,
                3,
                0,
                20,
                "Diaper Night Booster: extra messiness capacity added to a diaper.");
            nanoBoosterWet = cfg.getInt(
                "nanoBoosterWet",
                d,
                7,
                0,
                20,
                "Diaper Nano Booster: extra wetness capacity added to a diaper.");
            nanoBoosterMess = cfg.getInt(
                "nanoBoosterMess",
                d,
                4,
                0,
                20,
                "Diaper Nano Booster: extra messiness capacity added to a diaper.");
            fertilizerItem = cfg.getString(
                "fertilizerItem",
                "items",
                "cropsnh:fertilizer",
                "Registry name of the fertilizer item (modid:name or modid:name:meta) that the chemical reactor makes. If it is not found, "
                    + "IC2:itemFertilizer and then Forestry:fertilizerCompound are tried, then no fertilizer is given.");
            rashDamage = cfg.getFloat(
                "rashDamage",
                "rash",
                1.0F,
                0.0F,
                20.0F,
                "Diaper rash: damage per sting while the worn diaper is completely full (wetness AND messiness at the "
                    + "maximum). 1.0 = half a heart. 0 disables the rash.");
            rashMinSeconds = cfg
                .getInt("rashMinSeconds", "rash", 40, 1, 3600, "Shortest time in seconds between stings.");
            rashMaxSeconds = cfg.getInt(
                "rashMaxSeconds",
                "rash",
                100,
                1,
                3600,
                "Longest time in seconds between two stings. The time is random between min and max.");
            rashCanKill = cfg.getBoolean(
                "rashCanKill",
                "rash",
                false,
                "If false, a sting never takes the last health, it only motivates you to change the diaper.");
            powderMinutes = cfg
                .getInt("powderMinutes", "rash", 5, 1, 120, "How many minutes one Baby Powder pauses the rash timer.");

            forcedPreset = cfg.getString(
                "forcedPreset",
                "server",
                "",
                "Metabolism preset forced on every player: adult, teen, toddler or newborn. Empty = everyone chooses. "
                    + "/met preset force and /met preset release change it for a world and count more than this.")
                .trim();
            if (!forcedPreset.isEmpty()
                && com.littlehorizons.mod.metabolism.MetabolismPreset.byKey(forcedPreset) == null) {
                FMLLog.warning(
                    "[LittleHorizons] Unknown forcedPreset '%s' in the config, no preset is forced.",
                    forcedPreset);
            }
            notifyAdminsOfPlayerChanges = cfg.getBoolean(
                "notifyAdminsOfPlayerChanges",
                "server",
                true,
                "Tell operators in chat (and the log) when a player changes the own metabolism settings or tries to while "
                    + "a preset is forced. /met preset force and release are always announced.");
            allowOfflineLan = cfg.getBoolean(
                "allowOfflineLan",
                "server",
                false,
                "Only for testing: worlds opened to LAN accept players without checking their Minecraft account, so "
                    + "anyone in the network can join under any name. Dedicated servers are not affected.");

            rideOnCarSpeed = cfg.getFloat(
                "rideOnCarSpeed",
                "fun",
                7.0F,
                1.0F,
                20.0F,
                "Ride-On Car: top speed in blocks per second (walking 4.3, sprinting 5.6, average horse about 9.7).");
            hudEnabled = cfg.getBoolean(
                "hudEnabled",
                "hud",
                true,
                "Show the small HUD with the character, speech bubble and diaper (urges, accidents, diaper state). It "
                    + "only shows while you wear a diaper or have a metabolism type enabled.");
            hudCorner = cfg.getInt(
                "hudCorner",
                "hud",
                0,
                0,
                3,
                "Where the HUD is: 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right.");
            hudOffsetX = cfg
                .getInt("hudOffsetX", "hud", 4, 0, 2000, "Distance of the HUD from the screen edge, horizontal.");
            hudOffsetY = cfg
                .getInt("hudOffsetY", "hud", 4, 0, 2000, "Distance of the HUD from the screen edge, vertical.");
            hudSize = cfg.getInt("hudSize", "hud", 32, 16, 128, "Size of one HUD sprite in GUI pixels.");
            hudCharacter = cfg.getString(
                "hudCharacter",
                "hud",
                "white_wolf",
                "HUD character mascot folder under textures/gui/hud/characters/ (default: white_wolf).");

            String t = "table";
            changeRequiresFull = cfg.getBoolean(
                "changeRequiresFull",
                t,
                false,
                "Changing table: if true the worn diaper must be completely full (wetness or messiness at the maximum), "
                    + "otherwise any used diaper can be changed.");
            changeNeedsFreshDiaper = cfg.getBoolean(
                "changeNeedsFreshDiaper",
                t,
                true,
                "Changing table: the diaper in the hand of the person who changes must be clean (wetness 0, messiness 0).");
            selfChangeSeconds = cfg.getInt(
                "selfChangeSeconds",
                t,
                30,
                0,
                600,
                "Changing table: lie down with a fresh diaper in the hand and you change yourself after this many "
                    + "seconds (with crinkling). 0 disables changing yourself.");
            selfChangeBuffPercent = cfg.getInt(
                "selfChangeBuffPercent",
                t,
                25,
                0,
                100,
                "Changing table: Regeneration and Haste last this percent of the normal time after changing yourself.");
            changeRegenMinutes = cfg.getInt(
                "changeRegenMinutes",
                t,
                30,
                0,
                600,
                "Regeneration I for both players after a diaper change, in minutes. 0 = none.");
            changeHasteMinutes = cfg.getInt(
                "changeHasteMinutes",
                t,
                15,
                0,
                600,
                "Haste I for both players after a diaper change, in minutes. 0 = none.");

            String sl = "sleep";
            bedwettingEnabled = cfg.getBoolean(
                "bedwettingEnabled",
                sl,
                true,
                "Sleeping through the night can cause accidents for enabled metabolism types.");
            bedwettingWetChance = cfg.getFloat(
                "bedwettingWetChance",
                sl,
                0.75F,
                0.0F,
                1.0F,
                "Probability (0..1) of a wet accident when sleeping through the night.");
            bedwettingMessChance = cfg.getFloat(
                "bedwettingMessChance",
                sl,
                0.40F,
                0.0F,
                1.0F,
                "Probability (0..1) of a messy accident when sleeping through the night.");
            bedwettingMaxUnits = cfg.getInt(
                "bedwettingMaxUnits",
                sl,
                2,
                1,
                10,
                "Maximum fill units added per enabled type during a full night of sleep.");

            String e = "eating";
            eatingEffects = cfg.getBoolean(
                "eatingEffects",
                e,
                true,
                "Eating and drinking increase the urge to wet and mess (only for enabled metabolism types).");
            eatWetPressure = cfg.getFloat(
                "eatWetPressure",
                e,
                0.05F,
                0.0F,
                1.0F,
                "Pressure added to the wetness metabolism by a normal food. It lowers the effective control by this amount.");
            eatMessPressure = cfg.getFloat(
                "eatMessPressure",
                e,
                0.08F,
                0.0F,
                1.0F,
                "Pressure added to the messiness metabolism by a normal food.");
            drinkWetPressure = cfg.getFloat(
                "drinkWetPressure",
                e,
                0.10F,
                0.0F,
                1.0F,
                "Pressure added to the wetness metabolism per drink (milk, potions, ...).");
            drinkMessPressure = cfg.getFloat(
                "drinkMessPressure",
                e,
                0.02F,
                0.0F,
                1.0F,
                "Pressure added to the messiness metabolism per drink.");
            foodReferenceHunger = cfg.getInt(
                "foodReferenceHunger",
                e,
                4,
                1,
                40,
                "Hunger points (a drumstick is 2) of a normal food. It adds exactly the base pressure above; a food that "
                    + "restores twice as much adds twice the pressure.");
            foodScaleMin = cfg.getFloat(
                "foodScaleMin",
                e,
                0.1F,
                0.0F,
                1.0F,
                "Smallest factor for the pressure of tiny foods (a single berry).");
            foodScaleMax = cfg
                .getFloat("foodScaleMax", e, 4.0F, 1.0F, 20.0F, "Largest factor for the pressure of huge meals.");
            pressureFadeSeconds = cfg.getInt(
                "pressureFadeSeconds",
                e,
                1200,
                1,
                86400,
                "How long it takes for a pressure of 1.0 to fade away, in seconds. 0.1 fades in a tenth of that time.");
            urgeDelayMinSeconds = cfg.getInt(
                "urgeDelayMinSeconds",
                e,
                30,
                1,
                3600,
                "Shortest delay in seconds until a meal causes an extra urge (wetness; messiness takes twice as long).");
            minorAfterDelay = cfg.getBoolean(
                "minorAfterDelay",
                "balance",
                true,
                "After the pause that follows relief a light urge (Minor) starts, like in the original since 0.1.14. "
                    + "If false the state is just reset to calm.");
            urgeDelayMaxSeconds = cfg.getInt(
                "urgeDelayMaxSeconds",
                e,
                90,
                1,
                3600,
                "Longest delay in seconds until a meal causes an extra urge.");

            String g = "gregtech";
            fluidExtractorAmmoniaPerWetness = cfg.getInt(
                "fluidExtractorAmmoniaPerWetness",
                g,
                200,
                0,
                100000,
                "Fluid Extractor (MV): litres of ammonia per unit of wetness. The diaper is destroyed. 0 = no recipe.");
            waterPerWetness = cfg.getInt(
                "waterPerWetness",
                g,
                100,
                0,
                100000,
                "Centrifuge and Fluid Extractor: litres of Water per unit of wetness that is only water. 0 = none.");
            extractorFecesPerMessiness = cfg.getInt(
                "extractorFecesPerMessiness",
                g,
                4,
                0,
                64,
                "Extractor (MV): feces per unit of messiness. The diaper is destroyed. 0 = no recipe.");
            fecesMethane = cfg.getInt(
                "fecesMethane",
                g,
                100,
                0,
                100000,
                "Fluid Extractor (MV): litres of methane per feces. 0 = no recipe.");
            reactorRecipe = cfg
                .getBoolean("reactorRecipe", g, true, "Chemical Reactor: 1 feces + 3 ash + water give 1 fertilizer.");
            reactorWaterLiters = cfg
                .getInt("reactorWaterLiters", g, 200, 1, 100000, "Chemical Reactor feces recipe: litres of water.");
            assemblerRecipe = cfg.getBoolean(
                "assemblerRecipe",
                g,
                true,
                "Assembler: Cloth Diaper, Plastic Diaper (3 paper, 2 woven cotton, 1 cotton, 3 sheets, Glue) and Double Diapers.");
            doubleClothString = cfg.getInt(
                "doubleClothString",
                g,
                4,
                0,
                64,
                "Assembler Double Cloth Diaper recipe: pieces of String (besides the two Cloth Diapers). 0 = none.");
            doublePlasticGlueLiters = cfg.getInt(
                "doublePlasticGlueLiters",
                g,
                72,
                0,
                100000,
                "Assembler Double Plastic, SAP, Night and Nano Diaper recipes: litres of Glue (besides the two diapers). 0 = none.");
            assemblerEUt = cfg
                .getInt("assemblerEUt", g, 30, 1, 100000, "Assembler double diaper recipe: EU/t (30 = LV).");
            assemblerTicks = cfg
                .getInt("assemblerTicks", g, 100, 1, 100000, "Assembler double diaper recipe: duration in ticks.");
            unpackagerEUt = cfg
                .getInt("unpackagerEUt", g, 16, 1, 8192, "Unpackager, opening a Diaper Pack: EU/t (LV = 32).");
            unpackagerTicks = cfg
                .getInt("unpackagerTicks", g, 40, 1, 100000, "Unpackager, opening a Diaper Pack: duration in ticks.");
            diaperFactoryId = cfg.getInt(
                "diaperFactoryId",
                g,
                26600,
                0,
                32766,
                "Diaper Factory: GregTech machine ID. Only change it if another mod uses the same one: factories that are already built disappear. 0 = no Diaper Factory.");
            diaperFactoryTicks = cfg.getInt(
                "diaperFactoryTicks",
                g,
                800,
                1,
                100000,
                "Diaper Factory: duration for one Diaper Pack in ticks, before overclocking. Double Diapers take 50 % longer.");
            diaperFactoryGlueLiters = cfg.getInt(
                "diaperFactoryGlueLiters",
                g,
                1728,
                1,
                32000,
                "Diaper Factory: litres of Glue for a pack of 16 single diapers. Double diapers take twice the amount of everything except the dye.");
            diaperFactoryDyeLitersPerPack = cfg.getInt(
                "diaperFactoryDyeLitersPerPack",
                g,
                864,
                1,
                32000,
                "Diaper Factory: litres of Chemical Dye for a pack with a design, the same for single and double diapers.");
            diaperFactorySheetsPerPack = cfg.getInt(
                "diaperFactorySheetsPerPack",
                g,
                36,
                1,
                1024,
                "Diaper Factory: Thin Polyethylene Sheets for a pack.");
            diaperFactoryPulpPlastic = cfg.getInt(
                "diaperFactoryPulpPlastic",
                g,
                96,
                1,
                1024,
                "Diaper Factory: Cellulose Pulp for a pack of Plastic Diapers.");
            diaperFactoryPulpSap = cfg.getInt(
                "diaperFactoryPulpSap",
                g,
                48,
                1,
                1024,
                "Diaper Factory: Cellulose Pulp for a pack of SAP Diapers.");
            diaperFactoryPulpNight = cfg.getInt(
                "diaperFactoryPulpNight",
                g,
                60,
                1,
                1024,
                "Diaper Factory: Cellulose Pulp for a pack of Night Diapers.");
            diaperFactoryPulpNano = cfg.getInt(
                "diaperFactoryPulpNano",
                g,
                60,
                1,
                1024,
                "Diaper Factory: Cellulose Pulp for a pack of Nano Diapers.");
            diaperFactorySapPolymer = cfg
                .getInt("diaperFactorySapPolymer", g, 48, 1, 1024, "Diaper Factory: SAP for a pack of SAP Diapers.");
            diaperFactoryNightPolymer = cfg.getInt(
                "diaperFactoryNightPolymer",
                g,
                72,
                1,
                1024,
                "Diaper Factory: Surface-Crosslinked SAP for a pack of Night Diapers.");
            diaperFactoryNanoPolymer = cfg.getInt(
                "diaperFactoryNanoPolymer",
                g,
                72,
                1,
                1024,
                "Diaper Factory: Graphene-SAP for a pack of Nano Diapers.");
            washerRecipe = cfg.getBoolean(
                "washerRecipe",
                g,
                true,
                "Ore Washer: washes a used diaper like a cauldron does (clean diaper with the same design, feces per "
                    + "messiness if cauldronFeces is on). Uses water and energy.");
            washerWaterLiters = cfg
                .getInt("washerWaterLiters", g, 200, 1, 100000, "Ore Washer diaper recipes: litres of water.");
            washerEUt = cfg.getInt("washerEUt", g, 16, 1, 100000, "Ore Washer diaper recipes: EU/t.");
            washerTicks = cfg.getInt("washerTicks", g, 100, 1, 100000, "Ore Washer diaper recipes: duration in ticks.");
            simpleWasherRecipe = cfg.getBoolean(
                "simpleWasherRecipe",
                g,
                true,
                "Simple Washer (also the Simple Wash mode of the Steam Washer): cleans a used diaper quickly, "
                    + "same design, but gives NO feces. Uses water.");
            simpleWasherWaterLiters = cfg
                .getInt("simpleWasherWaterLiters", g, 100, 1, 100000, "Simple Washer diaper recipes: litres of water.");
            simpleWasherEUt = cfg.getInt("simpleWasherEUt", g, 16, 1, 100000, "Simple Washer diaper recipes: EU/t.");
            simpleWasherTicks = cfg.getInt(
                "simpleWasherTicks",
                g,
                20,
                1,
                100000,
                "Simple Washer diaper recipes: duration in ticks (20 = 1 second).");
            motiveRecipes = cfg.getBoolean(
                "motiveRecipes",
                g,
                true,
                "Printer: clean plain diaper + dye + circuit = printed diaper. Chemical Bath: Chlorine makes it plain again.");
            // Key renamed (was printerDyeLiters, default 144) so that old config files pick up the new default of 72.
            printerDyeLiters = cfg.getInt(
                "printerDyeLitersPerMotive",
                g,
                72,
                1,
                100000,
                "Printer diaper recipes: litres of dye per diaper.");
            // Keys renamed (were printerEUt 2 and printerTicks 400) so that old config files pick up the new defaults.
            printerEUt = cfg.getInt("diaperPrinterEUt", g, 16, 1, 100000, "Printer diaper recipes: EU/t (16 = LV).");
            printerTicks = cfg
                .getInt("diaperPrinterTicks", g, 200, 1, 100000, "Printer diaper recipes: duration in ticks.");
            plasticDiaperGlueLiters = cfg.getInt(
                "plasticDiaperGlueLiters",
                g,
                144,
                0,
                100000,
                "Assembler Plastic, SAP, Night and Nano Diaper recipes: litres of Glue. 0 = none (Plastic only).");
            motiveGlueLiters = cfg.getInt(
                "motiveGlueLiters",
                g,
                36,
                1,
                100000,
                "Assembler, leftover Plastic Diaper Motives: litres of Glue per diaper.");
            reactorEUt = cfg.getInt("reactorEUt", g, 30, 1, 100000, "Chemical Reactor feces recipe: EU/t (30 = LV).");
            reactorTicks = cfg
                .getInt("reactorTicks", g, 200, 1, 100000, "Chemical Reactor feces recipe: duration in ticks.");
            extractorEUt = cfg
                .getInt("extractorEUt", g, 120, 1, 100000, "Extractor and Fluid Extractor recipes: EU/t (120 = MV).");
            extractorTicks = cfg.getInt(
                "extractorTicks",
                g,
                100,
                1,
                100000,
                "Extractor and Fluid Extractor recipes: duration in ticks.");
            centrifugeRecipe = cfg.getBoolean(
                "centrifugeRecipe",
                g,
                true,
                "Centrifuge (LV): a filled diaper is destroyed and gives ammonia, fertilizer and materials. Needs a restart.");
            centrifugeAmmoniaPerWetness = cfg.getInt(
                "centrifugeAmmoniaPerWetness",
                g,
                100,
                0,
                100000,
                "Centrifuge: litres of ammonia per unit of wetness. 0 = no ammonia.");
            centrifugeFecesPerMessiness = cfg.getInt(
                "centrifugeFecesPerMessiness",
                g,
                2,
                0,
                64,
                "Centrifuge: feces per unit of messiness. 0 = no feces.");
            cfg.getCategory(g)
                .remove("centrifugePullUpCelluloseCount");
            cfg.getCategory(g)
                .remove("centrifugeClothCelluloseCount");
            centrifugePlasticCellulose = cfg.getInt(
                "centrifugePlasticCellulose",
                g,
                4,
                0,
                64,
                "Centrifuge: cellulose items from a Plastic Diaper.");
            centrifugePlasticSheets = cfg.getInt(
                "centrifugePlasticSheets",
                g,
                2,
                0,
                64,
                "Centrifuge: Polyethylene Sheets (foil) from a Plastic Diaper.");
            centrifugeSapCellulose = cfg
                .getInt("centrifugeSapCellulose", g, 2, 0, 64, "Centrifuge: Cellulose Pulp from a SAP Diaper.");
            centrifugeSapSheets = cfg
                .getInt("centrifugeSapSheets", g, 2, 0, 64, "Centrifuge: Thin Polyethylene Sheets from a SAP Diaper.");
            centrifugeSapSodium = cfg
                .getInt("centrifugeSapSodium", g, 2, 0, 64, "Centrifuge: Sodium Dust from a SAP Diaper.");
            centrifugeNightCellulose = cfg
                .getInt("centrifugeNightCellulose", g, 2, 0, 32, "Centrifuge: Cellulose Pulp from a Night Diaper.");
            centrifugeNightSheets = cfg.getInt(
                "centrifugeNightSheets",
                g,
                2,
                0,
                32,
                "Centrifuge: Thin Polyethylene Sheets from a Night Diaper.");
            centrifugeNightPolymer = cfg.getInt(
                "centrifugeNightPolymer",
                g,
                2,
                0,
                32,
                "Centrifuge: Superabsorbent Polymer from a Night Diaper.");
            centrifugeNanoCellulose = cfg
                .getInt("centrifugeNanoCellulose", g, 2, 0, 32, "Centrifuge: Cellulose Pulp from a Nano Diaper.");
            centrifugeNanoSheets = cfg.getInt(
                "centrifugeNanoSheets",
                g,
                2,
                0,
                32,
                "Centrifuge: Thin Polyethylene Sheets from a Nano Diaper.");
            centrifugeNanoPolymer = cfg.getInt(
                "centrifugeNanoPolymer",
                g,
                2,
                0,
                32,
                "Centrifuge: Surface-Crosslinked SAP from a Nano Diaper.");
            sapChainRecipe = cfg.getBoolean(
                "sapChainRecipe",
                g,
                true,
                "MV SAP chemical chain (Acrylic Acid, SAP Gel, Superabsorbent Polymer) and MV Assembler recipes.");
            sapChemEUt = cfg.getInt("sapChemEUt", g, 120, 1, 100000, "SAP Chemical Reactor recipes: EU/t (120 = MV).");
            sapChemTicks = cfg
                .getInt("sapChemTicks", g, 200, 1, 100000, "SAP Chemical Reactor recipes: duration in ticks.");
            sapMaceratorEUt = cfg
                .getInt("sapMaceratorEUt", g, 16, 1, 100000, "SAP Gel -> Polymer Macerator recipe: EU/t.");
            sapMaceratorTicks = cfg.getInt(
                "sapMaceratorTicks",
                g,
                100,
                1,
                100000,
                "SAP Gel -> Polymer Macerator recipe: duration in ticks.");
            sapAssemblerEUt = cfg
                .getInt("sapAssemblerEUt", g, 120, 1, 100000, "SAP Diaper / Booster MV Assembler recipes: EU/t.");
            sapAssemblerTicks = cfg.getInt(
                "sapAssemblerTicks",
                g,
                100,
                1,
                100000,
                "SAP Diaper / Booster MV Assembler recipes: duration in ticks.");
            nightAssemblerEUt = cfg.getInt(
                "nightAssemblerEUt",
                g,
                480,
                1,
                Integer.MAX_VALUE,
                "Night Diaper / Booster Assembler recipes: EU/t (480 = HV).");
            nightAssemblerTicks = cfg
                .getInt("nightAssemblerTicks", g, 100, 1, 100000, "Night Diaper Assembler recipes: duration in ticks.");
            nanoAssemblerEUt = cfg.getInt(
                "nanoAssemblerEUt",
                g,
                7680,
                1,
                Integer.MAX_VALUE,
                "Nano Diaper / Booster Assembler recipes: EU/t (7680 = IV).");
            nanoAssemblerTicks = cfg
                .getInt("nanoAssemblerTicks", g, 100, 1, 100000, "Nano Diaper Assembler recipes: duration in ticks.");
            surfaceCrosslinkedSapRecipe = cfg.getBoolean(
                "surfaceCrosslinkedSapRecipe",
                g,
                true,
                "Surface-Crosslinked SAP recipe (HV Chemical Reactor and Large Chemical Reactor).");
            surfaceCrosslinkedSapEUt = cfg.getInt(
                "surfaceCrosslinkedSapEUt",
                g,
                480,
                1,
                Integer.MAX_VALUE,
                "Surface-Crosslinked SAP recipe: EU/t (480 = HV).");
            surfaceCrosslinkedSapTicks = cfg.getInt(
                "surfaceCrosslinkedSapTicks",
                g,
                200,
                1,
                100000,
                "Surface-Crosslinked SAP recipe: duration in ticks.");
            surfaceCrosslinkedSapGlycolLiters = cfg.getInt(
                "surfaceCrosslinkedSapGlycolLiters",
                g,
                1000,
                0,
                64000,
                "Surface-Crosslinked SAP recipe: liters of Ethylene Glycol. 0 = no recipe.");
            grapheneSapRecipe = cfg.getBoolean(
                "grapheneSapRecipe",
                g,
                true,
                "Graphene-SAP recipe (IV Chemical Reactor and Large Chemical Reactor).");
            grapheneSapEUt = cfg
                .getInt("grapheneSapEUt", g, 7680, 1, Integer.MAX_VALUE, "Graphene-SAP recipe: EU/t (7680 = IV).");
            grapheneSapTicks = cfg
                .getInt("grapheneSapTicks", g, 300, 1, 100000, "Graphene-SAP recipe: duration in ticks.");
            grapheneSapAcidLiters = cfg.getInt(
                "grapheneSapAcidLiters",
                g,
                1000,
                0,
                64000,
                "Graphene-SAP recipe: liters of Sulfuric Acid (gives the same amount of Water). 0 = no recipe.");
            voidAssemblerEUt = cfg.getInt(
                "voidAssemblerEUt",
                g,
                30720,
                1,
                Integer.MAX_VALUE,
                "Void Diaper Assembler recipe: EU/t (30720 = LuV).");
            voidAssemblerTicks = cfg
                .getInt("voidAssemblerTicks", g, 400, 1, 100000, "Void Diaper Assembler recipe: duration in ticks.");
            voidCentrifugeEUt = cfg
                .getInt("voidCentrifugeEUt", g, 120, 1, 100000, "Centrifuge emptying a Void Diaper: EU/t (120 = MV).");
            voidCentrifugeTicks = cfg.getInt(
                "voidCentrifugeTicks",
                g,
                100,
                1,
                100000,
                "Centrifuge emptying a Void Diaper: duration of one run in ticks.");
            voidCentrifugeMaxWetPerRun = cfg.getInt(
                "voidCentrifugeMaxWetPerRun",
                g,
                64,
                0,
                100000,
                "Centrifuge emptying a Void Diaper: most Wet taken out per run, the rest stays in the diaper. "
                    + "0 = as much as fits into the output tank of a single machine.");
            voidCentrifugeMaxMessyPerRun = cfg.getInt(
                "voidCentrifugeMaxMessyPerRun",
                g,
                32,
                0,
                100000,
                "Centrifuge emptying a Void Diaper: most Messy taken out per run, the rest stays in the diaper. "
                    + "0 = as much as fits into the output slots of a single machine.");
            celluloseItem = cfg.getString(
                "celluloseItem",
                g,
                "miscutils:item.BasicAgrichemItem:11",
                "Registry name of the cellulose item for the centrifuge (modid:name or modid:name:meta). Default is "
                    + "GT++ Cellulose Pulp. If it is not found the centrifuge recipes give no cellulose.");
            centrifugeEUt = cfg.getInt("centrifugeEUt", g, 30, 1, 100000, "Centrifuge recipe: EU/t (30 = LV).");
            centrifugeTicks = cfg.getInt(
                "centrifugeTicks",
                g,
                200,
                1,
                100000,
                "Centrifuge recipe: duration in ticks (200 = 10 seconds).");
            puddleAmmonia = cfg.getInt(
                "puddleAmmonia",
                g,
                100,
                0,
                100000,
                "Centrifuge (LV): litres of ammonia per wiped puddle when spinning a soaked Rag or Mop clean. 0 = no recipe.");
            fluidExtractorPuddleAmmonia = cfg.getInt(
                "fluidExtractorPuddleAmmonia",
                g,
                200,
                0,
                100000,
                "Fluid Extractor (MV): litres of ammonia per wiped puddle from a soaked Rag or Mop (destroys the tool). 0 = no recipe.");
        } finally {
            if (cfg.hasChanged()) cfg.save();
        }
    }

    /** Cellulose Pulp the Diaper Factory needs for one pack of single diapers of that type. */
    public static int diaperFactoryPulp(DiaperType type) {
        if (type.isSap()) return diaperFactoryPulpSap;
        if (type.isNight()) return diaperFactoryPulpNight;
        if (type.isNano()) return diaperFactoryPulpNano;
        return diaperFactoryPulpPlastic;
    }

    /** SAP the Diaper Factory needs for one pack of single diapers of that type, 0 if the type has none. */
    public static int diaperFactoryPolymer(DiaperType type) {
        if (type.isSap()) return diaperFactorySapPolymer;
        if (type.isNight()) return diaperFactoryNightPolymer;
        if (type.isNano()) return diaperFactoryNanoPolymer;
        return 0;
    }
}
