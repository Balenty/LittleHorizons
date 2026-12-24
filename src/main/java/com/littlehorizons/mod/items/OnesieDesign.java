package com.littlehorizons.mod.items;

/**
 * The onesie designs, item damage = index, 0 = Plain White. The keys name the icon, the worn texture and the lang
 * entry; scripts/PreviewOnesies.java draws both images. Only append new designs.
 */
public final class OnesieDesign {

    /**
     * { key, GregTech dye that the Printer uses for it }; the index is also the circuit number. 1 to 6 have
     * the same circuit and dye as in DiaperDesign and MotiveColors
     */
    private static final String[][] DESIGNS = { { "plain_white", null }, { "peekabu_dragon", "dyegreen" },
        { "peekabu_giraffe", "dyeyellow" }, { "peekabu_husky", "dyeblue" }, { "peekabu_raccoon", "dyegray" },
        { "little_pawz", "dyeblue" }, { "bunnyhopps_day", "dyepink" }, { "bunnyhopps_night", "dyelightgray" },
        { "alphagatorz", "dyegreen" }, { "little_kings", "dyecyan" }, { "space", "dyeorange" },
        { "dinorawrz", "dyelightblue" }, { "preschool", "dyeblue" }, { "lavender", "dyepurple" },
        { "cushies", "dyepurple" }, { "kiddo", "dyecyan" }, { "super_dry_kids", "dyered" },
        { "dinorawrz_night", "dyemagenta" }, { "preschool_night", "dyeblue" } };

    private OnesieDesign() {}

    public static int count() {
        return DESIGNS.length;
    }

    /** Damage values of unknown designs are shown as Plain White. */
    public static int clamp(int index) {
        return index >= 0 && index < DESIGNS.length ? index : 0;
    }

    public static String key(int index) {
        return DESIGNS[clamp(index)][0];
    }

    /** Id of the diaper motive with the same name; not every design has such a diaper. */
    public static String diaperMotive(int index) {
        return "diaper_" + key(index).replace("_day", "")
            .replace("_night", "")
            .replace("_", "");
    }

    /**
     * Suffix of the dye fluids "dye.watermixed.&lt;suffix&gt;" and "dye.chemical.&lt;suffix&gt;", null for Plain White.
     */
    public static String dye(int index) {
        return DESIGNS[clamp(index)][1];
    }
}
