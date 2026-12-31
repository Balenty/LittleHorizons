package com.littlehorizons.mod.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.effects.SizeEffect;
import com.littlehorizons.mod.undergarment.BoosterType;

import cpw.mods.fml.common.registry.GameRegistry;

public final class LHItems {

    public static ItemDiaper DIAPER;
    public static ItemDiaperPack DIAPER_PACK;
    public static ItemMotive MOTIVE_CLOTH;
    public static ItemMotive MOTIVE_PLASTIC;
    public static Item BABY_POWDER;
    public static Item BABY_POWDER_TIN;
    public static Item FECES;
    public static ItemCleaningTool RAG;
    public static ItemCleaningTool MOP;
    public static ItemDiaperBag DIAPER_BAG;
    public static ItemDiaperBooster DIAPER_BOOSTER;
    public static ItemDiaperBooster SAP_BOOSTER;
    public static ItemDiaperBooster NIGHT_BOOSTER;
    public static ItemDiaperBooster NANO_BOOSTER;
    public static Item SAP_GEL;
    public static Item DRY_SAP_GEL;
    public static Item SAP_POWDER;
    public static Item SURFACE_CROSSLINKED_SAP;
    public static Item GRAPHENE_SAP;
    public static Fluid ACRYLIC_ACID;
    public static Item ACRYLIC_ACID_CELL;
    public static ItemWetWipes WET_WIPES;
    public static ItemSizePotion POTION_SHRINKING;
    public static ItemSizePotion POTION_GROWTH;
    public static ItemRashCream RASH_CREAM;
    public static ItemBabyBottle BABY_BOTTLE;
    public static ItemBabyBowl BABY_BOWL;
    /** Old single servings, no longer craftable. */
    public static ItemBabyFood BABY_FOOD;
    public static ItemPacifier PACIFIER;
    public static ItemPlasticPants PLASTIC_PANTS;
    public static ItemLockablePants LOCKABLE_PANTS;
    public static ItemToddlerLeash TODDLER_LEASH;
    public static ItemOnesie ONESIE;
    public static ItemBabyWear MITTENS;
    public static ItemBabyWear BONNET;
    public static ItemFootwear BOOTIES;
    public static ItemFootwear GRIPPY_SOCKS;
    public static ItemRideOnCar RIDE_ON_CAR;
    public static Item PACIFIER_FORM;
    public static Item PACIFIER_CAST;

    private LHItems() {}

    private static ArmorMaterial material() {
        // Base material fallback; actual armor reduction & shield display are computed dynamically per NBT via
        // ISpecialArmor.
        return EnumHelper.addArmorMaterial("LH_DIAPER", 60, new int[] { 0, 0, LHConfig.clothArmorPoints, 0 }, 15);
    }

    public static void init() {
        DIAPER = new ItemDiaper(material());
        GameRegistry.registerItem(DIAPER, "diaper");
        DIAPER_PACK = new ItemDiaperPack();
        GameRegistry.registerItem(DIAPER_PACK, "diaper_pack");
        MOTIVE_CLOTH = new ItemMotive(false);
        MOTIVE_PLASTIC = new ItemMotive(true);
        for (ItemMotive motive : new ItemMotive[] { MOTIVE_CLOTH, MOTIVE_PLASTIC }) {
            GameRegistry.registerItem(motive, motive.registryName());
        }
        BABY_POWDER = new ItemBabyPowder();
        GameRegistry.registerItem(BABY_POWDER, "baby_powder");
        BABY_POWDER_TIN = new ItemBabyPowderTin();
        GameRegistry.registerItem(BABY_POWDER_TIN, "baby_powder_tin");
        FECES = new ItemFeces();
        GameRegistry.registerItem(FECES, "feces");
        RAG = new ItemCleaningTool("rag", LHConfig.ragCapacity);
        GameRegistry.registerItem(RAG, "rag");
        MOP = new ItemCleaningTool("mop", LHConfig.mopCapacity);
        GameRegistry.registerItem(MOP, "mop");
        DIAPER_BAG = new ItemDiaperBag();
        GameRegistry.registerItem(DIAPER_BAG, "diaper_bag");
        DIAPER_BOOSTER = booster(BoosterType.CELLULOSE);
        SAP_BOOSTER = booster(BoosterType.SAP);
        NIGHT_BOOSTER = booster(BoosterType.NIGHT);
        NANO_BOOSTER = booster(BoosterType.NANO);
        SAP_GEL = new ItemFormula("sap_gel", ItemFormula.WET_SODIUM_POLYACRYLATE);
        GameRegistry.registerItem(SAP_GEL, "sap_gel");
        DRY_SAP_GEL = new ItemFormula("dry_sap_gel", ItemFormula.SODIUM_POLYACRYLATE);
        GameRegistry.registerItem(DRY_SAP_GEL, "dry_sap_gel");
        SAP_POWDER = new ItemFormula("sap_powder", ItemFormula.SODIUM_POLYACRYLATE);
        GameRegistry.registerItem(SAP_POWDER, "sap_powder");
        SURFACE_CROSSLINKED_SAP = new ItemPolymer("surface_crosslinked_sap", ItemFormula.SURFACE_CROSSLINKED_SAP);
        GameRegistry.registerItem(SURFACE_CROSSLINKED_SAP, "surface_crosslinked_sap");
        GRAPHENE_SAP = new ItemPolymer("graphene_sap", ItemFormula.GRAPHENE_SAP);
        GameRegistry.registerItem(GRAPHENE_SAP, "graphene_sap");

        Fluid acid = new Fluid("acrylic_acid").setDensity(1050)
            .setViscosity(1200)
            .setUnlocalizedName(com.littlehorizons.mod.LittleHorizonsMod.MODID + ".acrylic_acid");
        FluidRegistry.registerFluid(acid);
        ACRYLIC_ACID = FluidRegistry.getFluid("acrylic_acid");
        ACRYLIC_ACID_CELL = new ItemAcrylicAcidCell();
        GameRegistry.registerItem(ACRYLIC_ACID_CELL, "acrylic_acid_cell");
        WET_WIPES = new ItemWetWipes();
        GameRegistry.registerItem(WET_WIPES, "wet_wipes");
        POTION_SHRINKING = new ItemSizePotion("potion_shrinking", SizeEffect.SMALL);
        GameRegistry.registerItem(POTION_SHRINKING, "potion_shrinking");
        POTION_GROWTH = new ItemSizePotion("potion_growth", SizeEffect.BIG);
        GameRegistry.registerItem(POTION_GROWTH, "potion_growth");
        RASH_CREAM = new ItemRashCream();
        GameRegistry.registerItem(RASH_CREAM, "rash_cream");
        BABY_BOTTLE = new ItemBabyBottle();
        GameRegistry.registerItem(BABY_BOTTLE, "baby_bottle");
        BABY_BOWL = new ItemBabyBowl();
        GameRegistry.registerItem(BABY_BOWL, "baby_bowl");
        BABY_FOOD = new ItemBabyFood();
        GameRegistry.registerItem(BABY_FOOD, "baby_food");
        PACIFIER = new ItemPacifier();
        GameRegistry.registerItem(PACIFIER, "pacifier");
        PLASTIC_PANTS = new ItemPlasticPants();
        GameRegistry.registerItem(PLASTIC_PANTS, "plastic_pants");
        LOCKABLE_PANTS = new ItemLockablePants();
        GameRegistry.registerItem(LOCKABLE_PANTS, "lockable_plastic_pants");
        TODDLER_LEASH = new ItemToddlerLeash();
        GameRegistry.registerItem(TODDLER_LEASH, "toddler_leash");
        RIDE_ON_CAR = new ItemRideOnCar();
        GameRegistry.registerItem(RIDE_ON_CAR, "ride_on_car");
        // Like GTNH's casting forms: stack of 64, no tooltip.
        PACIFIER_FORM = simple("pacifier_form", 64);
        GameRegistry.registerItem(PACIFIER_FORM, "pacifier_form");
        // Like GregTech's molds: stack of 64, "Mold for making ..." tooltip.
        PACIFIER_CAST = new Item() {

            @Override
            @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
            @SuppressWarnings({ "unchecked", "rawtypes" })
            public void addInformation(net.minecraft.item.ItemStack stack,
                net.minecraft.entity.player.EntityPlayer player, java.util.List tooltip, boolean advanced) {
                tooltip.add(net.minecraft.util.StatCollector.translateToLocal("tooltip.littlehorizons.pacifier_cast"));
            }
        }.setUnlocalizedName(com.littlehorizons.mod.LittleHorizonsMod.MODID + ".pacifier_cast")
            .setTextureName(com.littlehorizons.mod.LittleHorizonsMod.MODID + ":pacifier_cast")
            .setMaxStackSize(64)
            .setCreativeTab(ItemDiaper.TAB);
        GameRegistry.registerItem(PACIFIER_CAST, "pacifier_cast");
        ONESIE = new ItemOnesie();
        GameRegistry.registerItem(ONESIE, "onesie");
        // Slot types of Baubles Expanded as text: the class is missing without Baubles.
        MITTENS = new ItemBabyWear("mittens", "gauntlet");
        GameRegistry.registerItem(MITTENS, "mittens");
        BONNET = new ItemBabyWear("bonnet", "head");
        GameRegistry.registerItem(BONNET, "bonnet");
        BOOTIES = footwear("booties", LHConfig.bootiesArmorPoints);
        GRIPPY_SOCKS = footwear("grippy_socks", LHConfig.grippySocksArmorPoints);
    }

    private static ItemFootwear footwear(String key, int armorPoints) {
        ArmorMaterial material = EnumHelper.addArmorMaterial(
            "LH_" + key.toUpperCase(java.util.Locale.ROOT),
            60,
            new int[] { 0, 0, 0, armorPoints },
            15);
        ItemFootwear item = new ItemFootwear(key, material);
        GameRegistry.registerItem(item, key);
        return item;
    }

    private static ItemDiaperBooster booster(BoosterType type) {
        ItemDiaperBooster item = new ItemDiaperBooster(type);
        GameRegistry.registerItem(item, type.itemKey);
        return item;
    }

    private static Item simple(String key, int maxStack) {
        return new Item().setUnlocalizedName(com.littlehorizons.mod.LittleHorizonsMod.MODID + "." + key)
            .setTextureName(com.littlehorizons.mod.LittleHorizonsMod.MODID + ":" + key)
            .setMaxStackSize(maxStack)
            .setCreativeTab(ItemDiaper.TAB);
    }
}
