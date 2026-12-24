package com.littlehorizons.mod.undergarment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A diaper look. The original mod loads these from data packs
 * (data/littlehorizons/littlehorizons/diaper_designs/*.json);
 * 1.7.10 has no data-pack system, so the shipped designs are compiled in. Capacities of -1 mean
 * "use the config default".
 */
public final class DiaperDesign {

    public static final String PLAIN_ID = "diaper_white";

    /**
     * The order in NEI and the creative tab; the index is also the Printer circuit. 1 to 6 are the designs that also
     * exist as onesie, with the same numbers as in OnesieDesign. Saves only contain the id.
     */
    private static final DiaperDesign[] BUILT_IN = { new DiaperDesign("diaper_white", "Diaper", 5, 3),
        new DiaperDesign("diaper_peekabudragon", "Peekabu Dragon", 5, 3),
        new DiaperDesign("diaper_peekabugiraffe", "Peekabu Giraffe", 5, 3),
        new DiaperDesign("diaper_peekabuhusky", "Peekabu Husky", 5, 3),
        new DiaperDesign("diaper_peekaburaccoon", "Peekabu Raccoon", 5, 3),
        new DiaperDesign("diaper_littlepawz", "Little Pawz", 5, 3),
        new DiaperDesign("diaper_bunnyhopps", "Bunnyhopps", 5, 3), new DiaperDesign("diaper_petals", "Petals", 5, 3),
        new DiaperDesign("diaper_petalsstripe", "Petals (Striped)", 5, 3),
        new DiaperDesign("diaper_snowday", "Snow Day", 5, 3),
        new DiaperDesign("diaper_snowdaystripe", "Snow Day (Striped)", 5, 3),
        new DiaperDesign("diaper_tryagainscaden", "Try Agains Caden", 5, 3),
        new DiaperDesign("diaper_tryagainsdevin", "Try Agains Devin", 5, 3),
        new DiaperDesign("diaper_tryagainsjax", "Try Agains Jax", 5, 3),
        new DiaperDesign("diaper_tryagainsosito", "Try Agains Osito", 5, 3),
        new DiaperDesign("diaper_tryagainstuffy", "Try Agains Tuffy", 5, 3) };
    private static final List<DiaperDesign> ALL;

    static {
        List<DiaperDesign> list = new ArrayList<DiaperDesign>();
        Collections.addAll(list, BUILT_IN);
        ALL = Collections.unmodifiableList(list);
    }

    public final String id;
    public final String displayName;
    public final int maxLiquids;
    public final int maxSolids;

    private DiaperDesign(String id, String displayName, int maxLiquids, int maxSolids) {
        this.id = id;
        this.displayName = displayName;
        this.maxLiquids = maxLiquids;
        this.maxSolids = maxSolids;
    }

    public static List<DiaperDesign> all() {
        return ALL;
    }

    /** The position in {@link #all()} and the circuit number in the Printer; never stored. */
    public int index() {
        return ALL.indexOf(this);
    }

    /** The design with that index, or the plain design if it is out of range (e.g. old durability values). */
    public static DiaperDesign byIndex(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : ALL.get(0);
    }

    /** Returns the design with that id, or the plain design if unknown. */
    public static DiaperDesign byId(String id) {
        if (id != null) {
            for (DiaperDesign d : ALL) {
                if (d.id.equals(id)) return d;
            }
        }
        return ALL.get(0);
    }

    /**
     * Whether the FRONT part (not only FRONT_BOTTOM and BOTTOM) shows wetness. Taken from the original design
     * JSONs: white, little pawz, petals and petals (striped).
     */
    public boolean wetsFront() {
        return id.equals("diaper_white") || id.equals("diaper_littlepawz")
            || id.equals("diaper_petals")
            || id.equals("diaper_petalsstripe");
    }

    public String armorTexture() {
        return "littlehorizons:textures/models/armor/" + id + ".png";
    }

    public String iconName() {
        return "littlehorizons:" + id;
    }
}
