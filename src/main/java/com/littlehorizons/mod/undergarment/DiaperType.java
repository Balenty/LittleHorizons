package com.littlehorizons.mod.undergarment;

import net.minecraft.item.Item;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.items.LHItems;

/**
 * Diaper variant stored in canonical NBT ({@code type} = {@code "pull_up" | "cloth" | "plastic" | "sap" | "night" |
 * "nano" | "void"} + {@code doubled} = {@code false | true}) on the single unified
 * {@link com.littlehorizons.mod.items.ItemDiaper}.
 */
public enum DiaperType {

    // Declaration order = order in NEI and the creative tab. Items store meta and NBT, never the ordinal.
    PULL_UP("pull_up", "pull_up", false, false, 0),
    CLOTH("cloth", "cloth", false, false, 1),
    CLOTH_DOUBLE("cloth_double", "cloth", false, true, 3),
    PLASTIC("plastic", "plastic", true, false, 2),
    PLASTIC_DOUBLE("plastic_double", "plastic", true, true, 4),
    SAP("sap", "sap", true, false, 5),
    SAP_DOUBLE("sap_double", "sap", true, true, 6),
    /** HV diaper with Surface-Crosslinked SAP, otherwise like the SAP Diaper. */
    NIGHT("night", "night", true, false, 8),
    NIGHT_DOUBLE("night_double", "night", true, true, 9),
    /** IV diaper with Graphene-SAP, otherwise like the SAP Diaper. */
    NANO("nano", "nano", true, false, 10),
    NANO_DOUBLE("nano_double", "nano", true, true, 11),
    /** LuV endgame diaper: unlimited capacity, never full, no double variant, no booster; emptied in a Centrifuge. */
    VOID("void", "void", true, false, 7);

    /** Capacity reported by diapers that never fill up. */
    public static final int UNLIMITED = Integer.MAX_VALUE;

    /** Language / group suffix (e.g. {@code item.littlehorizons.diaper_pull_up.name}). */
    public final String key;
    /** Canonical {@code type} NBT flag, the same for the single and the double variant. */
    public final String baseType;
    /** True for polyethylene-backed plastic diapers; false for woven-cotton cloth diapers and pull-ups. */
    public final boolean plastic;
    /** Canonical {@code doubled} NBT flag: two diapers layered together. */
    public final boolean doubled;
    /** Synced item metadata (0..11) so NEI crafting-output lookup distinguishes the base recipes cleanly. */
    public final int meta;

    DiaperType(String key, String baseType, boolean plastic, boolean doubled, int meta) {
        this.key = key;
        this.baseType = baseType;
        this.plastic = plastic;
        this.doubled = doubled;
        this.meta = meta;
    }

    public boolean isPullUp() {
        return this == PULL_UP;
    }

    public boolean isSap() {
        return this == SAP || this == SAP_DOUBLE;
    }

    public boolean isNight() {
        return this == NIGHT || this == NIGHT_DOUBLE;
    }

    public boolean isNano() {
        return this == NANO || this == NANO_DOUBLE;
    }

    /** How much of the type color ends up in the icon: 0 = none, 1 = fully colored. Kept low on purpose. */
    private static final float TINT_STRENGTH = 0.14F;
    /** The same for the label of the Diaper Pack, which may be colorful. */
    private static final float PACK_STRENGTH = 0.6F;

    /** Soft color (RGB) the icon and the HUD diaper are multiplied with. */
    public int tint() {
        return softened(color(), TINT_STRENGTH);
    }

    /** Color (RGB) the label of a Diaper Pack is multiplied with. */
    public int packColor() {
        return softened(color(), PACK_STRENGTH);
    }

    /**
     * Full color (RGB) of the type, the same for single and double; also used for the SAP powders
     * (GenerateSapTextures).
     */
    public int color() {
        switch (this) {
            case PULL_UP:
                return 0xFF5FA8;
            case CLOTH:
            case CLOTH_DOUBLE:
                return 0xFFC850;
            case SAP:
            case SAP_DOUBLE:
                return 0x40A8FF;
            case NIGHT:
            case NIGHT_DOUBLE:
                return 0x8A50FF;
            case NANO:
            case NANO_DOUBLE:
                return 0x20E8A0;
            case VOID:
                return 0x303038;
            default:
                return 0xFFFFFF;
        }
    }

    /** White blended with {@code strength} (0 to 1) of the color. */
    private static int softened(int rgb, float strength) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int channel = rgb >> shift & 0xFF;
            out |= Math.round(255 - (255 - channel) * strength) << shift;
        }
        return out;
    }

    /** Void Diaper: unlimited capacity, so it has no fill-level recipes and no "full" penalties. */
    public boolean isVoid() {
        return this == VOID;
    }

    private int scale(int base) {
        if (!doubled) return base;
        // Rounded up; the tiny offset keeps float noise like 11.000001 from counting as 12.
        return Math.max(base + 1, (int) Math.ceil(base * LHConfig.doubleCapacityFactor - 0.0001D));
    }

    public int maxLiquids() {
        if (isVoid()) return UNLIMITED;
        if (this == PULL_UP) return LHConfig.pullUpMaxLiquids;
        if (isSap()) return scale(LHConfig.sapMaxLiquids);
        if (isNight()) return scale(LHConfig.nightMaxLiquids);
        if (isNano()) return scale(LHConfig.nanoMaxLiquids);
        return scale(plastic ? LHConfig.plasticMaxLiquids : LHConfig.clothMaxLiquids);
    }

    public int maxSolids() {
        if (isVoid()) return UNLIMITED;
        if (this == PULL_UP) return LHConfig.pullUpMaxSolids;
        if (isSap()) return scale(LHConfig.sapMaxSolids);
        if (isNight()) return scale(LHConfig.nightMaxSolids);
        if (isNano()) return scale(LHConfig.nanoMaxSolids);
        return scale(plastic ? LHConfig.plasticMaxSolids : LHConfig.clothMaxSolids);
    }

    public int armorPoints() {
        if (isVoid()) return LHConfig.voidArmorPoints;
        if (this == PULL_UP) return LHConfig.pullUpArmorPoints;
        if (isSap()) return LHConfig.sapArmorPoints + (doubled ? LHConfig.doubleSapArmorBonus : 0);
        if (isNight()) return LHConfig.nightArmorPoints + (doubled ? LHConfig.doubleNightArmorBonus : 0);
        if (isNano()) return LHConfig.nanoArmorPoints + (doubled ? LHConfig.doubleNanoArmorBonus : 0);
        if (plastic) return LHConfig.plasticArmorPoints + (doubled ? LHConfig.doublePlasticArmorBonus : 0);
        return LHConfig.clothArmorPoints + (doubled ? LHConfig.doubleClothArmorBonus : 0);
    }

    /** How many diapers worth of material a diaper of this type contains (recycling). */
    public int materialFactor() {
        return doubled ? 2 : 1;
    }

    public int centrifugeCellulose() {
        if (this == PULL_UP) return LHConfig.centrifugePullUpCellulose;
        if (isSap()) return materialFactor() * LHConfig.centrifugeSapCellulose;
        if (isNight()) return materialFactor() * LHConfig.centrifugeNightCellulose;
        if (isNano()) return materialFactor() * LHConfig.centrifugeNanoCellulose;
        return materialFactor() * (plastic ? LHConfig.centrifugePlasticCellulose : LHConfig.centrifugeClothCellulose);
    }

    /** Thin Polyethylene Sheets from the Centrifuge, 0 for cloth and the Void Diaper. */
    public int centrifugeSheets() {
        if (!plastic || isVoid()) return 0;
        if (isSap()) return materialFactor() * LHConfig.centrifugeSapSheets;
        if (isNight()) return materialFactor() * LHConfig.centrifugeNightSheets;
        if (isNano()) return materialFactor() * LHConfig.centrifugeNanoSheets;
        return materialFactor() * LHConfig.centrifugePlasticSheets;
    }

    /** The SAP this type is made with, or null if it needs none. */
    public Item polymer() {
        if (isSap()) return LHItems.SAP_POWDER;
        if (isNight()) return LHItems.SURFACE_CROSSLINKED_SAP;
        if (isNano()) return LHItems.GRAPHENE_SAP;
        return null;
    }

    /** EU/t of the Assembler recipe that makes the double variant (the tier of this diaper). */
    public int assemblerEUt() {
        if (isSap()) return LHConfig.sapAssemblerEUt;
        if (isNight()) return LHConfig.nightAssemblerEUt;
        if (isNano()) return LHConfig.nanoAssemblerEUt;
        return LHConfig.assemblerEUt;
    }

    /** Duration of the Assembler recipe that makes the double variant. */
    public int assemblerTicks() {
        if (isSap()) return LHConfig.sapAssemblerTicks;
        if (isNight()) return LHConfig.nightAssemblerTicks;
        if (isNano()) return LHConfig.nanoAssemblerTicks;
        return LHConfig.assemblerTicks;
    }

    /**
     * The double variant of a single diaper type, or null if this cannot be doubled (already double, Pull-Up or Void).
     */
    public DiaperType doubleVariant() {
        if (doubled || this == PULL_UP || isVoid()) return null;
        return fromFlags(baseType, true);
    }

    public static DiaperType fromFlags(String baseType, boolean doubled) {
        if ("pull_up".equals(baseType)) return PULL_UP;
        if ("void".equals(baseType)) return VOID;
        if ("nano".equals(baseType)) return doubled ? NANO_DOUBLE : NANO;
        if ("night".equals(baseType)) return doubled ? NIGHT_DOUBLE : NIGHT;
        if ("sap".equals(baseType)) return doubled ? SAP_DOUBLE : SAP;
        if ("plastic".equals(baseType)) return doubled ? PLASTIC_DOUBLE : PLASTIC;
        return doubled ? CLOTH_DOUBLE : CLOTH;
    }

    public static DiaperType byMeta(int meta) {
        for (DiaperType t : values()) {
            if (t.meta == meta) return t;
        }
        return CLOTH;
    }
}
