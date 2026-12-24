package com.littlehorizons.mod.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.littlehorizons.mod.undergarment.DiaperDesign;

/**
 * Dyes and the designs they stand for. The Printer takes the dye and the circuit with the number of the design
 * ({@link DiaperDesign#index()}). The circuit numbers in here are only for old motive items in the Assembler, where
 * several designs share a dye. The item damage of a motive is the dye index and must not change.
 */
public final class MotiveColors {

    public static final class Dye {

        /**
         * The lower-case GregTech dye name; the Printer fluids are "dye.watermixed.&lt;suffix&gt;" / "dye.chemical.".
         */
        public final String fluidSuffix;
        public final String label;
        /** Item tint (the dye colour mixed with white so dark dyes stay readable). */
        public final int tint;

        Dye(String fluidSuffix, String label, int rgb) {
            this.fluidSuffix = fluidSuffix;
            this.label = label;
            int r = (int) (((rgb >> 16) & 255) * 0.65 + 255 * 0.35);
            int g = (int) (((rgb >> 8) & 255) * 0.65 + 255 * 0.35);
            int b = (int) ((rgb & 255) * 0.65 + 255 * 0.35);
            this.tint = (r << 16) | (g << 8) | b;
        }
    }

    public static final class Entry {

        /** Dye index of the old motive item. */
        public final int dye;
        /** Dye index for the Printer. */
        public final int printerDye;
        /** Circuit for the old motive item. */
        public final int circuit;
        public final DiaperDesign design;

        Entry(int dye, int circuit, int printerDye, DiaperDesign design) {
            this.dye = dye;
            this.printerDye = printerDye;
            this.circuit = circuit;
            this.design = design;
        }
    }

    private static final Dye[] DYES = { new Dye("dyelightblue", "Light Blue", 0x6080FF),
        new Dye("dyeblue", "Blue", 0x0020FF), new Dye("dyegreen", "Green", 0x30A030),
        new Dye("dyelime", "Lime", 0x80FF80), new Dye("dyecyan", "Cyan", 0x00FFFF),
        new Dye("dyeyellow", "Yellow", 0xFFFF00), new Dye("dyeorange", "Orange", 0xFF8000),
        new Dye("dyegray", "Gray", 0x808080), new Dye("dyepink", "Pink", 0xFFC0C0) };

    private static final Map<String, Entry> MAP = new HashMap<String, Entry>();

    static {
        // Dye = the main colour of the design; the circuit number tells designs with the same dye apart.
        // Bunnyhopps is printed with Pink like the onesie, its old motive item stays Light Blue.
        put("diaper_bunnyhopps", 0, 1, 8);
        put("diaper_snowday", 0, 2);
        put("diaper_snowdaystripe", 0, 3);
        put("diaper_littlepawz", 1, 1);
        put("diaper_peekabuhusky", 1, 2);
        put("diaper_peekabudragon", 2, 1);
        put("diaper_tryagainscaden", 3, 1);
        put("diaper_tryagainsdevin", 4, 1);
        put("diaper_peekabugiraffe", 5, 1);
        put("diaper_tryagainsjax", 5, 2);
        put("diaper_tryagainsosito", 6, 1);
        put("diaper_tryagainstuffy", 6, 2);
        put("diaper_peekaburaccoon", 7, 1);
        put("diaper_petals", 8, 1);
        put("diaper_petalsstripe", 8, 2);
    }

    private MotiveColors() {}

    private static void put(String designId, int dye, int circuit) {
        put(designId, dye, circuit, dye);
    }

    private static void put(String designId, int dye, int circuit, int printerDye) {
        MAP.put(designId, new Entry(dye, circuit, printerDye, DiaperDesign.byId(designId)));
    }

    public static int dyeCount() {
        return DYES.length;
    }

    /** The dye with that index (= motive damage value), or null. */
    public static Dye dye(int index) {
        return index >= 0 && index < DYES.length ? DYES[index] : null;
    }

    /** Dyes and old circuit of a design, or null for the plain design. */
    public static Entry of(DiaperDesign design) {
        return MAP.get(design.id);
    }

    /** All designs made with that dye, ordered by circuit number. */
    public static List<Entry> designsOf(int dye) {
        List<Entry> list = new ArrayList<Entry>();
        for (Entry entry : MAP.values()) {
            if (entry.dye == dye) list.add(entry);
        }
        java.util.Collections.sort(list, new java.util.Comparator<Entry>() {

            @Override
            public int compare(Entry a, Entry b) {
                return a.circuit - b.circuit;
            }
        });
        return list;
    }
}
