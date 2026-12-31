package com.littlehorizons.mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.ItemDiaperShelf;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.entity.EntityRideOnCar;
import com.littlehorizons.mod.items.BabyFoodSort;
import com.littlehorizons.mod.items.BottleFill;
import com.littlehorizons.mod.items.ItemBabyBottle;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemBabyPowderTin;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperBooster;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.ItemRashCream;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.items.RefillableMeal;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Crafting recipes.
 *
 * <pre>
 * Cloth Diaper   PPP / WCW / SWS        P = paper, S = string, W = Woven Cotton (HarvestCraft), C = Natura Cotton
 * Plastic Diaper Assembler (LV): 3 paper, 2 woven cotton, 1 cotton, 3 polyethylene sheets, Glue
 * Designs: Printer (Woven Cotton / sheet + dye + circuit) and Assembler, see GregTechIntegration
 * Dunny          SSS / SBS / LS_        S = stone, B = water bucket, L = lever
 * </pre>
 *
 * Woven Cotton is looked up by item name first; if that fails, the ore dictionary entry "materialCloth" (which
 * Woven Cotton has in GTNH) is accepted. Cotton falls back to "cropCotton" the same way. If Woven Cotton or Cotton
 * cannot be found at all (e.g. outside GTNH) the Cloth Diaper gets a paper-only recipe and a warning is logged.
 */
public final class LHRecipes {

    /** Ore dictionary name that groups all accepted cotton items. */
    public static final String COTTON_ORE = "lhCotton";

    /** GregTech's dust of the material Paper, shown as "Chad" in game. */
    public static final String CHAD_ORE = "dustPaper";

    /** Ore dictionary group for the baby powder recipe: GregTech Flour (Wheat dust) and Talc. */
    public static final String POWDER_BASE_ORE = "lhPowderBase";

    /** Found in register(), reused for the plastic diaper in registerLate(): an ItemStack, an ore name, or null. */
    private static Object wovenIngredient;
    private static boolean hasCotton;

    private LHRecipes() {}

    /** PostInit: everything that only needs vanilla items and the items of HarvestCraft / Natura. */
    public static void register() {
        ItemStack woven = find("harvestcraft", 0, "wovencottonItem");
        ItemStack naturaCotton = find("natura", 3, "barleyFood"); // Natura:barleyFood:3 = Cotton, the only cotton used

        if (naturaCotton != null) OreDictionary.registerOre(COTTON_ORE, naturaCotton);
        boolean cottonByName = naturaCotton != null;
        hasCotton = cottonByName;

        // Woven cotton: the exact item if found by name, else anything in the "materialCloth" ore dictionary entry.
        wovenIngredient = woven;
        if (wovenIngredient == null && !OreDictionary.getOres("materialCloth")
            .isEmpty()) {
            wovenIngredient = "materialCloth";
        }
        FMLLog.info(
            "[LittleHorizons] recipe ingredients: woven cotton by name=%s, woven via oredict=%s, cotton by name=%s, cotton total=%s",
            woven != null,
            wovenIngredient instanceof String,
            cottonByName,
            hasCotton);

        DiaperDesign plain = DiaperDesign.byIndex(0);
        ItemStack whiteWool = new ItemStack(Blocks.wool, 1, 0);
        ItemStack pullUp = Undergarment.createClean(DiaperType.PULL_UP, plain);
        if (wovenIngredient != null && hasCotton) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    pullUp,
                    " C ",
                    "SWS",
                    " L ",
                    'C',
                    naturaCotton,
                    'S',
                    Items.string,
                    'W',
                    wovenIngredient,
                    'L',
                    whiteWool));
        } else {
            GameRegistry.addShapedRecipe(pullUp, "S S", " L ", 'S', Items.string, 'L', whiteWool);
        }

        ItemStack cloth = Undergarment.createClean(DiaperType.CLOTH, plain);
        if (wovenIngredient != null && hasCotton) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    cloth,
                    "WCW",
                    "SWS",
                    "LLL",
                    'W',
                    wovenIngredient,
                    'C',
                    naturaCotton,
                    'S',
                    Items.string,
                    'L',
                    whiteWool));
        } else {
            FMLLog.warning(
                "[LittleHorizons] Woven Cotton / Natura Cotton not found (are Pam's HarvestCraft and Natura installed?). "
                    + "Using a wool-and-string Cloth Diaper recipe instead.");
            GameRegistry.addShapedRecipe(cloth, "L L", "SLS", "LLL", 'L', whiteWool, 'S', Items.string);
        }

        // Dunny. The bottom row is "lever, stone" with the third slot empty, exactly as written in the wish list;
        // Potty: on purpose cheap enough for the first minutes of a new world.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(new ItemStack(LHBlocks.POTTY), "P  ", "PCP", 'P', "plankWood", 'C', Items.clay_ball));

        // shaped recipes may be mirrored, so lever on the right works as well. Change the pattern here if you like.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(LHBlocks.DUNNY),
                "SSS",
                "SBS",
                "LS ",
                'S',
                new ItemStack(Blocks.stone),
                'B',
                Items.water_bucket,
                'L',
                Blocks.lever));

        // Changing table in all 16 wool colors: 3 matching Wool on top, 3 planks in the middle, 2 wooden fences as
        // legs. "fenceWood" is filled by GTNH, Forestry, Natura and Et Futurum; the vanilla fence is added in any case.
        OreDictionary.registerOre("fenceWood", new ItemStack(Blocks.fence));
        for (int c = 0; c < ItemPacifier.COLOR_KEYS.length; c++) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.CHANGING_TABLE, 1, c),
                    "WWW",
                    "PPP",
                    "F F",
                    'W',
                    new ItemStack(Blocks.wool, 1, c),
                    'P',
                    "plankWood",
                    'F',
                    "fenceWood"));
        }

        // Cleaning tools for Urine Puddles: Rag (quick & cheap, low capacity) and Mop (Stick + Woven Cotton, higher
        // capacity). Underpad is registered in registerLate() because it uses Thin Polyethylene Sheet.
        if (wovenIngredient != null) {
            GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(LHItems.RAG), wovenIngredient, Items.string));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.MOP),
                    " S ",
                    " S ",
                    "WWW",
                    'S',
                    "stickWood",
                    'W',
                    wovenIngredient));
        } else {
            GameRegistry
                .addRecipe(new ShapelessOreRecipe(new ItemStack(LHItems.RAG), Items.paper, Items.paper, Items.string));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.MOP),
                    " S ",
                    " S ",
                    "PPP",
                    'S',
                    "stickWood",
                    'P',
                    Items.paper));
        }

        // Diaper Pail: 1 Trapdoor on top + 1 Chest in the middle + 5 Iron Ingots (18 slots).
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(LHBlocks.DIAPER_PAIL),
                " T ",
                "ICI",
                "III",
                'T',
                Blocks.trapdoor,
                'C',
                "chestWood",
                'I',
                "ingotIron"));

        // Diaper Bag: Leather + String + Woven Cotton (or Wool fallback).
        Object bagCloth = wovenIngredient != null ? wovenIngredient
            : new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE);
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(LHItems.DIAPER_BAG),
                "LSL",
                "WWW",
                "WWW",
                'L',
                Items.leather,
                'S',
                Items.string,
                'W',
                bagCloth));

        // Applying any Diaper Booster to any non-boosted diaper in a crafting grid.
        RecipeSorter.register(
            LittleHorizonsMod.MODID + ":booster_apply",
            BoosterApplyRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new BoosterApplyRecipe());

        // One diaper out of a Diaper Pack; the pack stays in the grid until it is empty.
        RecipeSorter.register(
            LittleHorizonsMod.MODID + ":open_pack",
            OpenPackRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new OpenPackRecipe());

        // Refilling a Baby Powder Tin in a crafting grid (1 Baby Powder per charge, up to 32/32; right-click or LV
        // Canning Machine fills all 32 at once).
        RecipeSorter.register(
            LittleHorizonsMod.MODID + ":powder_tin_refill",
            PowderTinRefillRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new PowderTinRefillRecipe());

        // Wet Wipes: 2 Paper + 1 Woven Cotton (or Wool) + 1 Water Bucket -> 4 Wet Wipes (bucket returned).
        // GregTech also adds Assembler recipes (Woven Cotton + Water -> 6, Paper + Water -> 3).
        GameRegistry.addRecipe(
            new ShapelessOreRecipe(
                new ItemStack(LHItems.WET_WIPES, 4),
                Items.paper,
                Items.paper,
                bagCloth,
                Items.water_bucket));

        // Baby Bottle drinks: an empty bottle (or one with the same drink) + ingredients -> full bottle. Drinks whose
        // HarvestCraft item is missing are left out. The Baby Bowl is filled the same way, see registerBabyBowl().
        RecipeSorter.register(
            LittleHorizonsMod.MODID + ":refill",
            RefillRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        ItemStack milk = new ItemStack(Items.milk_bucket);
        ItemStack sugar = new ItemStack(Items.sugar);
        addBottleFill(BottleFill.MILK, milk);
        addBottleFill(BottleFill.SWEET_MILK, milk, sugar);
        addBottleFill(BottleFill.COCOA_MILK, milk, sugar, harvestCraft("cocoapowderItem"));
        addBottleFill(BottleFill.BANANA_MILK, milk, harvestCraft("bananaItem"));
        addBottleFill(BottleFill.STRAWBERRY_MILK, milk, harvestCraft("strawberryItem"));
        addBottleFill(BottleFill.HONEY_MILK, milk, harvestCraft("honeyItem"));
        addBottleFill(BottleFill.APPLE_JUICE, harvestCraft("applejuiceItem"));
        addBottleFill(BottleFill.ORANGE_JUICE, harvestCraft("orangejuiceItem"));
        addBottleFill(BottleFill.GRAPE_JUICE, harvestCraft("grapejuiceItem"));
        addBottleFill(BottleFill.CARROT_JUICE, harvestCraft("carrotjuiceItem"));
        addBottleFill(BottleFill.TEA, harvestCraft("teaItem"));
        addBottleFill(BottleFill.VEGETABLE_SOUP, harvestCraft("vegetablesoupItem"));
        addBottleFill(BottleFill.COCONUT_MILK, harvestCraft("coconutmilkItem"));

        // Toddler Leash: Leather, any Wool (colors can be mixed), String and a Lead.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(LHItems.TODDLER_LEASH),
                "LLL",
                "WWW",
                "SGS",
                'L',
                Items.leather,
                'W',
                new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE),
                'S',
                Items.string,
                'G',
                Items.lead));

        // Any Paint Brush (Extra Utilities). It is its own container item, so it stays in the grid, but its stored
        // color is cleared. Without Extra Utilities its slot stays empty, see addBrushRecipe().
        ItemStack brush = paintBrush();
        if (brush == null) {
            FMLLog.info("[LittleHorizons] Paint Brush (Extra Utilities) not found, its recipes work without it.");
        }

        // Repainting: item / dye / Paint Brush in one column. Pacifiers are recolored in the Chemical Reactor only,
        // see GregTechIntegration. The car is built in the LV Assembler, or on a crafting table without GregTech.
        RecipeSorter.register(
            LittleHorizonsMod.MODID + ":recolor",
            RecolorRecipe.class,
            RecipeSorter.Category.SHAPED,
            "after:minecraft:shaped");
        addRecolorRecipes(LHItems.RIDE_ON_CAR, brush);
        addRecolorRecipes(Item.getItemFromBlock(LHBlocks.POTTY), brush);
        addRecolorRecipes(Item.getItemFromBlock(LHBlocks.DIAPER_SHELF), brush);
        if (!Loader.isModLoaded("gregtech")) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.LOCKABLE_PANTS),
                    " I ",
                    "IPI",
                    " I ",
                    'I',
                    "ingotIron",
                    'P',
                    LHItems.PLASTIC_PANTS));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.RIDE_ON_CAR, 1, EntityRideOnCar.DEFAULT_COLOR),
                    " S ",
                    "PDP",
                    "B B",
                    'S',
                    "stickWood",
                    'P',
                    "plankWood",
                    'D',
                    "dyeRed",
                    'B',
                    Items.slime_ball));
        }

        // Non-GregTech fallbacks for Diaper Rash Cream & Pacifier (in GTNH they use MV Mixer / LV Assembler).
        if (!Loader.isModLoaded("gregtech")) {
            GameRegistry.addRecipe(
                new ShapelessOreRecipe(
                    // A quarter full (8 of 32 uses): four times the ingredients would not fit into the grid.
                    new ItemStack(LHItems.RASH_CREAM, 1, ItemRashCream.MAX_USES * 3 / 4),
                    LHItems.BABY_POWDER,
                    LHItems.BABY_POWDER,
                    Items.milk_bucket,
                    Items.paper));
            for (int c = 0; c < ItemPacifier.DYE_ORES.length; c++) {
                GameRegistry.addRecipe(
                    new ShapelessOreRecipe(
                        new ItemStack(LHItems.PACIFIER, 1, c),
                        Items.slime_ball,
                        bagCloth,
                        ItemPacifier.DYE_ORES[c]));
            }
        }

        // ---- Nursery decoration & utility blocks ----------------------------------------------------------------
        // Baby Mobile (4 themes: Stars=Yellow, Clouds=Light Blue, Hearts=Pink, Forest=Green)
        String[] mobileDyes = { "dyeYellow", "dyeLightBlue", "dyePink", "dyeGreen" };
        for (int i = 0; i < mobileDyes.length; i++) {
            addBrushRecipe(
                new ItemStack(LHBlocks.BABY_MOBILE, 1, i),
                brush,
                new String[] { " S ", "TCT", "DBD" },
                'S',
                Items.string,
                'T',
                "stickWood",
                'C',
                "plankWood",
                'D',
                mobileDyes[i]);
        }

        // Plushies (5 animals: Teddy=Brown, Wolf=Light Gray, Husky=Blue, Tiger=Orange, Cat=Pink), any wool color
        String[] plushDyes = { "dyeBrown", "dyeLightGray", "dyeBlue", "dyeOrange", "dyePink" };
        for (int i = 0; i < plushDyes.length; i++) {
            addBrushRecipe(
                new ItemStack(LHBlocks.PLUSHIE, 1, i),
                brush,
                new String[] { "DCB", "CWC", "CWC" },
                'D',
                plushDyes[i],
                'C',
                bagCloth,
                'W',
                new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE));
        }

        // Diaper Shelf (2x2 drawer-like nursery shelf)
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(LHBlocks.DIAPER_SHELF),
                "CPC",
                "PPP",
                "CPC",
                'P',
                "plankWood",
                'C',
                "chestWood"));

        // Nightlight (4 shapes: Moon=Yellow, Star=Orange, Cloud=Light Blue, Heart=Pink). Shaped ore recipes may be
        // mirrored, so the lever fits bottom left and bottom right.
        String[] lightDyes = { "dyeYellow", "dyeOrange", "dyeLightBlue", "dyePink" };
        for (int i = 0; i < lightDyes.length; i++) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.NIGHTLIGHT, 1, i),
                    " D ",
                    "GGG",
                    "LP ",
                    'D',
                    lightDyes[i],
                    'L',
                    Blocks.lever,
                    'G',
                    Items.glowstone_dust,
                    'P',
                    "plankWood"));
        }

        // Playmat (4 patterns -> 6 mats each): 6 White Carpets, 2 dyes (either order) and a Paint Brush
        String[][] matDyes = { { "dyeYellow", "dyeLime" }, // Pastel
            { "dyeRed", "dyePurple" }, // Rainbow
            { "dyeLightBlue", "dyeYellow" }, // Stars
            { "dyePink", "dyeLightBlue" } }; // Checker
        for (int i = 0; i < matDyes.length; i++) {
            addBrushRecipe(
                new ItemStack(LHBlocks.PLAYMAT, 6, i),
                brush,
                new String[] { "CCC", "CCC", "XBY" },
                'X',
                matDyes[i][0],
                'Y',
                matDyes[i][1],
                'C',
                new ItemStack(Blocks.carpet, 1, 0));
        }

        // Toy Blocks (4 color themes)
        String[] toyDyes = { "dyeRed", "dyePink", "dyeLightBlue", "dyeBrown" };
        for (int i = 0; i < toyDyes.length; i++) {
            addBrushRecipe(
                new ItemStack(LHBlocks.TOY_BLOCKS, 1, i),
                brush,
                new String[] { " P ", "PDP", " B " },
                'P',
                "plankWood",
                'D',
                toyDyes[i]);
        }

        // Functional Crib (4 styles: White, Oak, Pastel Blue, Pastel Pink), with any wooden fences like the changing
        // table
        int[] cribWool = { 0, 4, 3, 6 };
        for (int i = 0; i < cribWool.length; i++) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.CRIB, 1, i),
                    "F F",
                    "WWW",
                    "PPP",
                    'F',
                    "fenceWood",
                    'W',
                    new ItemStack(Blocks.wool, 1, cribWool[i]),
                    'P',
                    "plankWood"));
        }

        // High Chair, Playpen Rail and Playpen Gate in the styles of the Crib (same wool colors).
        for (int i = 0; i < cribWool.length; i++) {
            ItemStack wool = new ItemStack(Blocks.wool, 1, cribWool[i]);
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.HIGH_CHAIR, 1, i),
                    "PW ",
                    "PPP",
                    "F F",
                    'P',
                    "plankWood",
                    'W',
                    wool,
                    'F',
                    "fenceWood"));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.PLAYPEN_RAIL, 4, i),
                    "FWF",
                    "FPF",
                    'F',
                    "fenceWood",
                    'W',
                    wool,
                    'P',
                    "plankWood"));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.PLAYPEN_GATE, 1, i),
                    "RSR",
                    'R',
                    new ItemStack(LHBlocks.PLAYPEN_RAIL, 1, i),
                    'S',
                    "stickWood"));
        }

        // Plain White Onesie, laid out like a shirt; the designs are printed in the Printer.
        if (wovenIngredient != null) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.ONESIE, 1, 0),
                    "WSW",
                    "WWW",
                    "W W",
                    'W',
                    wovenIngredient,
                    'S',
                    Items.string));
            // The other white clothes, printed the same way
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.MITTENS, 1, 0),
                    "W W",
                    " L ",
                    " S ",
                    'W',
                    wovenIngredient,
                    'L',
                    new ItemStack(Blocks.wool, 1, 0),
                    'S',
                    Items.string));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.BOOTIES, 1, 0),
                    "WSW",
                    "L L",
                    'W',
                    wovenIngredient,
                    'S',
                    Items.string,
                    'L',
                    new ItemStack(Blocks.wool, 1, 0)));
            Object rubber = OreDictionary.getOres("plateRubber")
                .isEmpty() ? Items.slime_ball : "plateRubber";
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.GRIPPY_SOCKS, 1, 0),
                    "WSW",
                    " R ",
                    'W',
                    wovenIngredient,
                    'S',
                    Items.string,
                    'R',
                    rubber));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.BONNET, 1, 0),
                    "WWW",
                    "S S",
                    'W',
                    wovenIngredient,
                    'S',
                    Items.string));
        }

        // Double diapers (both materials) are made in the Assembler only, see GregTechIntegration.
    }

    /** Any Paint Brush of Extra Utilities, null without that mod. */
    private static ItemStack paintBrush() {
        return find("ExtraUtilities", OreDictionary.WILDCARD_VALUE, "paintbrush");
    }

    /**
     * Registers a shaped recipe in which 'B' is the Paint Brush. Without a brush (null) that slot is empty, and a row
     * that held nothing else is dropped.
     */
    private static void addBrushRecipe(ItemStack output, ItemStack brush, String[] rows, Object... ingredients) {
        GameRegistry.addRecipe(new ShapedOreRecipe(output, brushRecipe(brush, rows, ingredients)));
    }

    private static Object[] brushRecipe(ItemStack brush, String[] rows, Object... ingredients) {
        List<Object> recipe = new ArrayList<Object>();
        for (String row : rows) {
            String used = brush != null ? row : row.replace('B', ' ');
            if (!used.trim()
                .isEmpty()) recipe.add(used);
        }
        for (Object ingredient : ingredients) recipe.add(ingredient);
        if (brush != null) {
            recipe.add('B');
            recipe.add(brush);
        }
        return recipe.toArray();
    }

    /** One recipe per target color for an item whose damage is its color; it accepts the 15 other colors only. */
    private static void addRecolorRecipes(Item item, ItemStack brush) {
        for (int to = 0; to < ItemPacifier.DYE_ORES.length; to++) {
            String dye = ItemPacifier.DYE_ORES[item instanceof ItemDiaperShelf ? BlockDiaperShelf.dyeIndex(to) : to];
            GameRegistry.addRecipe(new RecolorRecipe(item, to, brushRecipe(brush, RECOLOR_ROWS, 'I', item, 'D', dye)));
        }
    }

    private static final String[] RECOLOR_ROWS = { "I", "D", "B" };

    /** Item / dye / Paint Brush in one column. The item keeps its NBT, e.g. the label of a Diaper Shelf. */
    private static final class RecolorRecipe extends ShapedOreRecipe {

        private final Item item;

        RecolorRecipe(Item item, int to, Object[] recipe) {
            super(new ItemStack(item, 1, to), recipe);
            this.item = item;
            // A list is what the recipe itself uses for ore names: any of its stacks matches, and NEI cycles through.
            ArrayList<ItemStack> others = new ArrayList<ItemStack>();
            for (int from = 0; from < ItemPacifier.DYE_ORES.length; from++) {
                if (from != to) others.add(new ItemStack(item, 1, from));
            }
            getInput()[0] = others;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack out = super.getCraftingResult(inv);
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && s.getItem() == item && s.hasTagCompound()) {
                    out.setTagCompound(
                        (NBTTagCompound) s.getTagCompound()
                            .copy());
                }
            }
            return out;
        }
    }

    private static ItemStack harvestCraft(String name) {
        return find("harvestcraft", 0, name);
    }

    /** Registers the recipe of a Baby Bottle drink, unless an ingredient is missing (null). */
    private static void addBottleFill(BottleFill fill, ItemStack... ingredients) {
        Object[] inputs = new Object[ingredients.length + 1];
        inputs[0] = new ItemStack(LHItems.BABY_BOTTLE, 1, ItemBabyBottle.MAX_SIPS);
        for (int i = 0; i < ingredients.length; i++) {
            if (ingredients[i] == null) {
                FMLLog.warning("[LittleHorizons] Baby Bottle drink %s has no recipe: ingredient missing.", fill.key);
                return;
            }
            inputs[i + 1] = ingredients[i];
        }
        GameRegistry.addRecipe(new RefillRecipe(fill.createFull(), inputs));
        fill.craftable = true;
    }

    /**
     * Shapeless recipe that fills a Baby Bottle or Baby Bowl. NEI shows the empty container; a partly used one is
     * accepted too if it holds the same, so fillings are never mixed or thrown away by accident.
     */
    private static final class RefillRecipe extends ShapelessOreRecipe {

        private final RefillableMeal container;
        private final Object content;

        RefillRecipe(ItemStack full, Object... inputs) {
            super(full, inputs);
            container = (RefillableMeal) full.getItem();
            content = container.contentOf(full);
        }

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            List<Object> missing = new ArrayList<Object>(getInput());
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                boolean found = false;
                for (Iterator<Object> it = missing.iterator(); it.hasNext() && !found;) {
                    if (accepts(it.next(), s)) {
                        it.remove();
                        found = true;
                    }
                }
                if (!found) return false;
            }
            return missing.isEmpty();
        }

        /** The container keeps the name it got in an Anvil. */
        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack out = super.getCraftingResult(inv);
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && s.getItem() == container && s.hasDisplayName()) {
                    out.setStackDisplayName(s.getDisplayName());
                }
            }
            return out;
        }

        /** @param ingredient an ItemStack, or the list of all items with an ore dictionary name */
        private boolean accepts(Object ingredient, ItemStack s) {
            if (ingredient instanceof List) {
                for (Object each : (List<?>) ingredient) {
                    if (OreDictionary.itemMatches((ItemStack) each, s, false)) return true;
                }
                return false;
            }
            ItemStack wanted = (ItemStack) ingredient;
            if (wanted.getItem() != container) return OreDictionary.itemMatches(wanted, s, false);
            if (s.getItem() != container) return false;
            return RefillableMeal.isEmpty(s) || s.getItemDamage() > 0 && container.contentOf(s) == content;
        }
    }

    /** Shapeless crafting recipe: any non-boosted diaper + 1 booster -> same diaper with boosted NBT. */
    private static final class BoosterApplyRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            return getCraftingResult(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack diaper = null;
            int boosterType = Undergarment.BOOSTER_NONE;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                if (s.getItem() instanceof ItemDiaper) {
                    if (diaper != null) return null;
                    Undergarment u = Undergarment.of(s);
                    if (u == null || u.isBoosted() || u.isUnlimited() || u.isSoaked()) return null;
                    diaper = s;
                } else if (s.getItem() instanceof ItemDiaperBooster) {
                    if (boosterType != Undergarment.BOOSTER_NONE) return null;
                    boosterType = ((ItemDiaperBooster) s.getItem()).type.id;
                } else {
                    return null;
                }
            }
            if (diaper == null || boosterType == Undergarment.BOOSTER_NONE) return null;
            ItemStack out = diaper.copy();
            out.stackSize = 1;
            Undergarment u = Undergarment.of(out);
            if (u != null) u.setBoosterType(boosterType);
            return out;
        }

        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return Undergarment.create(DiaperType.CLOTH, DiaperDesign.byIndex(0), 0, 0, true);
        }
    }

    /**
     * Shapeless crafting recipe: Diaper Pack -> 1 diaper; the opened pack is the container item. Only for a single pack
     * in the slot: from a stack, every opened pack would have to leave the grid and shift-click would open them all.
     */
    private static final class OpenPackRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            return getCraftingResult(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack pack = null;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                if (pack != null || !(s.getItem() instanceof ItemDiaperPack) || s.stackSize != 1) return null;
                pack = s;
            }
            return pack != null ? ItemDiaperPack.diapers(pack, 1) : null;
        }

        @Override
        public int getRecipeSize() {
            return 1;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return Undergarment.createClean(DiaperType.CLOTH, DiaperDesign.byIndex(0));
        }
    }

    /** Shapeless crafting recipe: damaged/empty Baby Powder Tin + 1..8 Baby Powder -> restores 1 charge per powder. */
    private static final class PowderTinRefillRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            return getCraftingResult(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack tin = null;
            int powderCount = 0;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                if (s.getItem() == LHItems.BABY_POWDER_TIN) {
                    if (tin != null || s.getItemDamage() <= 0) return null;
                    tin = s;
                } else if (s.getItem() == LHItems.BABY_POWDER) {
                    powderCount++;
                } else {
                    return null;
                }
            }
            if (tin == null || powderCount <= 0 || powderCount > tin.getItemDamage()) return null;
            ItemStack out = tin.copy();
            out.stackSize = 1;
            out.setItemDamage(Math.max(0, tin.getItemDamage() - powderCount));
            return out;
        }

        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return new ItemStack(LHItems.BABY_POWDER_TIN, 1, 0);
        }
    }

    /**
     * Load complete, when GregTech's dusts and foils are in the ore dictionary: the Plastic Diaper and Baby Powder.
     * Baby powder: 1 Flour or 1 Talc gives 2 baby powder.
     */
    public static void registerLate() {
        // ---- Plastic Diaper: no crafting recipe any more, it is made in the Assembler (GregTechIntegration) -------
        Object sheet = null;
        if (!OreDictionary.getOres("foilPolyethylene")
            .isEmpty()) {
            sheet = "foilPolyethylene";
        } else {
            sheet = ItemLookup.find("gregtech:gt.metaitem.01:29874", 1); // Polyethylene Sheet, exact item
        }
        ItemStack woven = firstStack(wovenIngredient);
        ItemStack cotton = naturaCotton();
        ItemStack foil = firstStack(sheet);
        if (woven != null) {
            // Assembler Pull-Up: 1 Woven Cotton + 1 White Wool + 1 String.
            pullUpInputs = new ItemStack[] { withCount(woven, 1), new ItemStack(Blocks.wool, 1, 0),
                new ItemStack(Items.string, 1) };
            // Assembler Cloth Diaper: 2 Woven Cotton + 2 White Wool + 1 String.
            clothDiaperInputs = new ItemStack[] { withCount(woven, 2), new ItemStack(Blocks.wool, 2, 0),
                new ItemStack(Items.string, 1) };
        }
        ItemStack celluloseEight = find("miscutils", 11, "item.BasicAgrichemItem");
        if (celluloseEight != null) celluloseEight = withCount(celluloseEight, 8);
        if (foil != null && celluloseEight != null) {
            plasticDiaperInputs = new ItemStack[] { new ItemStack(Items.paper, 3), celluloseEight, withCount(foil, 3) };
        } else if (foil != null && woven != null && cotton != null) {
            plasticDiaperInputs = new ItemStack[] { new ItemStack(Items.paper, 3), withCount(woven, 2),
                withCount(cotton, 1), withCount(foil, 3) };
        } else {
            FMLLog.warning(
                "[LittleHorizons] Plastic Diaper has no assembler recipe: sheet=%s, cellulose=%s (GregTech and GT++ needed).",
                foil != null,
                celluloseEight != null);
        }

        // ---- Cellulose Pulp via Mortar: 1 Plant Ball -> 8 Cellulose Pulp; 1 Chad -> 1 Cellulose Pulp ----
        ItemStack celluloseOne = find("miscutils", 11, "item.BasicAgrichemItem");
        if (celluloseOne != null) {
            ItemStack plantBall = find("gregtech", 32020, "gt.metaitem.02");
            if (plantBall != null) {
                GameRegistry
                    .addRecipe(new ShapelessOreRecipe(withCount(celluloseOne, 8), plantBall, "craftingToolMortar"));
            }
            // GregTech grinds Paper to Chad with the Mortar. Paper itself is only used if there is no Chad.
            Object paperSource = OreDictionary.getOres(CHAD_ORE)
                .isEmpty() ? Items.paper : CHAD_ORE;
            GameRegistry.addRecipe(new ShapelessOreRecipe(celluloseOne, paperSource, "craftingToolMortar"));

            // Diaper Cellulose Booster: PP / CC / CC -> 2 Boosters (Assembler: 2 Paper + 4 Cellulose Pulp -> 3).
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.DIAPER_BOOSTER, 2),
                    "PP ",
                    "CC ",
                    "CC ",
                    'P',
                    Items.paper,
                    'C',
                    celluloseOne));
        } else {
            GameRegistry.addRecipe(
                new ShapelessOreRecipe(
                    new ItemStack(LHItems.DIAPER_BOOSTER, 2),
                    Items.paper,
                    Items.paper,
                    Items.string));
        }

        // ---- Underpad: 3 Paper / 3 Natura Cotton / 3 Thin Polyethylene Sheet -> 3 Underpads (Assembler -> 5) ---
        if (cotton != null && sheet != null) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.UNDERPAD, 3),
                    "PPP",
                    "CCC",
                    "FFF",
                    'P',
                    Items.paper,
                    'C',
                    cotton,
                    'F',
                    sheet));
        } else {
            Object mid = cotton != null ? cotton
                : (wovenIngredient != null ? wovenIngredient
                    : new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE));
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHBlocks.UNDERPAD, 3),
                    "PPP",
                    "CCC",
                    "PPP",
                    'P',
                    Items.paper,
                    'C',
                    mid));
        }

        // ---- Baby Powder: refine Talc or Flour with a Mortar (or in the Macerator, see GregTechIntegration) -----
        for (String name : new String[] { "dustTalc", "dustWheat", "foodFlour" }) {
            for (ItemStack stack : OreDictionary.getOres(name)) {
                OreDictionary.registerOre(POWDER_BASE_ORE, stack);
            }
        }
        if (OreDictionary.getOres(POWDER_BASE_ORE)
            .isEmpty()) {
            FMLLog.warning("[LittleHorizons] No Flour or Talc found in the ore dictionary, baby powder has no recipe.");
        } else if (!OreDictionary.getOres("craftingToolMortar")
            .isEmpty()) {
                GameRegistry.addRecipe(
                    new ShapelessOreRecipe(
                        new ItemStack(LHItems.BABY_POWDER, 2),
                        POWDER_BASE_ORE,
                        "craftingToolMortar"));
            } else {
                GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(LHItems.BABY_POWDER, 2), POWDER_BASE_ORE));
            }

        // ---- Baby Powder Tin: Wood Planks, Light Blue Dye, Saw and Paint Brush -> empty tin (0/32 charges) --------
        ItemStack emptyTin = new ItemStack(LHItems.BABY_POWDER_TIN, 1, ItemBabyPowderTin.MAX_USES);
        if (!OreDictionary.getOres("craftingToolSaw")
            .isEmpty()) {
            addBrushRecipe(
                emptyTin,
                paintBrush(),
                new String[] { " S ", "P P", "DPB" },
                'S',
                "craftingToolSaw",
                'P',
                "plankWood",
                'D',
                "dyeLightBlue");
        } else {
            addBrushRecipe(
                emptyTin,
                paintBrush(),
                new String[] { "P P", "DPB" },
                'P',
                "plankWood",
                'D',
                "dyeLightBlue");
        }

        // ---- Baby Bottle: Glass Bottle + Rubber Sheet + Knife -> empty Baby Bottle ------------------------------
        ItemStack emptyBottle = new ItemStack(LHItems.BABY_BOTTLE, 1, ItemBabyBottle.MAX_SIPS);
        boolean hasRubberSheet = !OreDictionary.getOres("plateRubber")
            .isEmpty();
        boolean hasKnife = !OreDictionary.getOres("craftingToolKnife")
            .isEmpty();
        if (hasRubberSheet && hasKnife) {
            GameRegistry
                .addRecipe(new ShapelessOreRecipe(emptyBottle, Items.glass_bottle, "plateRubber", "craftingToolKnife"));
        } else {
            GameRegistry.addRecipe(
                new ShapelessOreRecipe(
                    emptyBottle,
                    Items.glass_bottle,
                    hasRubberSheet ? "plateRubber" : Items.slime_ball,
                    Items.string));
        }

        registerBabyBowl();

        // ---- Casting Form (Pacifier Mold): Blank Cast (TConstruct) + Hammer + File (like other GTNH forms) ------
        ItemStack blankCast = ItemLookup.find("TConstruct:blankPattern:1", 1);
        if (blankCast == null) blankCast = ItemLookup.find("gregtech:gt.metaitem.01:32300", 1);
        Object castBase = blankCast != null ? blankCast : new ItemStack(Items.clay_ball);
        boolean hasHammer = !OreDictionary.getOres("craftingToolHardHammer")
            .isEmpty();
        boolean hasFile = !OreDictionary.getOres("craftingToolFile")
            .isEmpty();
        if (hasHammer && hasFile) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(LHItems.PACIFIER_FORM),
                    "H ",
                    "CF",
                    'H',
                    "craftingToolHardHammer",
                    'C',
                    castBase,
                    'F',
                    "craftingToolFile"));
        } else {
            GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(LHItems.PACIFIER_FORM), castBase, Items.flint));
        }
    }

    /**
     * The empty Baby Bowl, a Bowl painted white with a spoon hammered from an Iron Rod, and its 13 fillings: empty bowl
     * + ingredients + Mortar -> 8 spoons, for about the price of the 8 sips in a bottle. The ingredients (an ItemStack
     * or an ore dictionary name each) are kept for the Mixer, see GregTechIntegration. A sort whose HarvestCraft crop
     * is missing is left out, like the drinks.
     */
    private static void registerBabyBowl() {
        ItemStack empty = new ItemStack(LHItems.BABY_BOWL, 1, ItemBabyBowl.MAX_SIPS);
        String metal = OreDictionary.getOres("stickIron")
            .isEmpty() ? "ingotIron" : "stickIron";
        if (!OreDictionary.getOres("craftingToolHardHammer")
            .isEmpty()) {
            addBrushRecipe(
                empty,
                paintBrush(),
                new String[] { "  H", " WS", "BD " },
                'H',
                "craftingToolHardHammer",
                'D',
                "dyeWhite",
                'W',
                Items.bowl,
                'S',
                metal);
        } else {
            addBrushRecipe(
                empty,
                paintBrush(),
                new String[] { " WS", "BD " },
                'D',
                "dyeWhite",
                'W',
                Items.bowl,
                'S',
                metal);
        }

        ItemStack sugar = new ItemStack(Items.sugar);
        addBowlFill(BabyFoodSort.PORRIDGE, "cropWheat", "cropWheat");
        addBowlFill(BabyFoodSort.SWEET_PORRIDGE, "cropWheat", "cropWheat", sugar);
        addBowlFill(BabyFoodSort.COCOA, new ItemStack(Items.dye, 1, 3), "cropWheat", sugar);
        addBowlFill(BabyFoodSort.BANANA, crop("cropBanana", "bananaItem"));
        addBowlFill(BabyFoodSort.STRAWBERRY, crop("cropStrawberry", "strawberryItem"));
        addBowlFill(BabyFoodSort.HONEY, harvestCraft("honeyItem"), "cropWheat");
        addBowlFill(BabyFoodSort.APPLE, new ItemStack(Items.apple));
        addBowlFill(BabyFoodSort.ORANGE, crop("cropOrange", "orangeItem"));
        addBowlFill(BabyFoodSort.GRAPE, crop("cropGrape", "grapeItem"));
        addBowlFill(BabyFoodSort.CARROT, "cropCarrot");
        addBowlFill(BabyFoodSort.MELON, new ItemStack(Items.melon));
        addBowlFill(BabyFoodSort.VEGETABLES, "cropCarrot", "cropPotato");
        addBowlFill(BabyFoodSort.COCONUT, crop("cropCoconut", "coconutItem"));
    }

    /** An ore dictionary name if it has items, else the item of HarvestCraft, or null without both. */
    private static Object crop(String ore, String item) {
        return OreDictionary.getOres(ore)
            .isEmpty() ? harvestCraft(item) : ore;
    }

    /** Registers the recipe of a Baby Bowl filling, unless an ingredient is missing (null). */
    private static void addBowlFill(BabyFoodSort sort, Object... ingredients) {
        List<Object> inputs = new ArrayList<Object>();
        inputs.add(new ItemStack(LHItems.BABY_BOWL, 1, ItemBabyBowl.MAX_SIPS));
        for (Object ingredient : ingredients) {
            if (ingredient == null) {
                FMLLog.warning("[LittleHorizons] Baby Bowl filling %s has no recipe: ingredient missing.", sort.key);
                return;
            }
            inputs.add(ingredient);
        }
        if (!OreDictionary.getOres("craftingToolMortar")
            .isEmpty()) inputs.add("craftingToolMortar");
        GameRegistry.addRecipe(new RefillRecipe(sort.createFull(), inputs.toArray()));
        sort.ingredients = ingredients;
    }

    /** Ingredients of the cheaper Pull-Up Assembler recipe, or null. */
    public static ItemStack[] pullUpInputs;

    /** Ingredients of the cheaper Cloth Diaper Assembler recipe, or null. */
    public static ItemStack[] clothDiaperInputs;

    /** Ingredients of a plastic diaper for the Assembler, or null if something is missing. */
    public static ItemStack[] plasticDiaperInputs;

    /** One Woven Cotton (HarvestCraft, or the first "materialCloth" item), or null. */
    public static ItemStack wovenCotton() {
        ItemStack stack = firstStack(wovenIngredient);
        if (stack != null) stack.stackSize = 1;
        return stack;
    }

    /** One Natura Cotton (Natura:barleyFood:3), or null if Natura is missing. */
    public static ItemStack naturaCotton() {
        return find("natura", 3, "barleyFood");
    }

    /** The first concrete item of an ItemStack or ore dictionary name, or null. */
    public static ItemStack firstStack(Object ingredient) {
        if (ingredient instanceof ItemStack) return ((ItemStack) ingredient).copy();
        if (ingredient instanceof String) {
            for (ItemStack stack : OreDictionary.getOres((String) ingredient)) {
                return stack.copy();
            }
        }
        return null;
    }

    private static ItemStack withCount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.stackSize = count;
        if (copy.getItemDamage() == OreDictionary.WILDCARD_VALUE) copy.setItemDamage(0);
        return copy;
    }

    /** Case-insensitive lookup in the item registry, so a different capitalisation of the name still works. */
    private static ItemStack find(String modid, int meta, String... names) {
        String prefix = modid.toLowerCase() + ":";
        for (Object key : Item.itemRegistry.getKeys()) {
            String k = String.valueOf(key);
            String lower = k.toLowerCase();
            if (!lower.startsWith(prefix)) continue;
            String local = lower.substring(prefix.length());
            for (String name : names) {
                if (!local.equals(name.toLowerCase())) continue;
                Item item = (Item) Item.itemRegistry.getObject(k);
                if (item != null) return new ItemStack(item, 1, meta);
            }
        }
        return null;
    }
}
