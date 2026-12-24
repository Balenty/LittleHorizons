package com.littlehorizons.mod.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bone hierarchy and pivots of the diaper model, taken from the original geo file (armor/diaper.geo.json). A cube
 * belongs to the bone of the same name. In Bedrock/GeckoLib a bone's animation moves and scales everything below it, so
 * the tapes follow "front" and the back ruffle follows "back". Animations scale around the pivot of the bone.
 */
public final class DiaperBones {

    private static final Map<String, String> PARENT = new HashMap<String, String>();
    private static final Map<String, float[]> PIVOT = new HashMap<String, float[]>();

    static {
        PARENT.put("front", "diaper");
        PARENT.put("tapes", "front");
        PARENT.put("sides", "diaper");
        PARENT.put("back", "diaper");
        PARENT.put("back_ruffle", "back");
        PARENT.put("bottom", "diaper");
        PARENT.put("back_bottom", "diaper");
        PARENT.put("front_bottom", "diaper");

        // Bedrock coordinates (y up). Only the animated bones need a pivot.
        PIVOT.put("front", new float[] { 0F, 14.9F, 0F });
        PIVOT.put("back", new float[] { 0F, -0.1F, 0F });
        PIVOT.put("bottom", new float[] { 0F, 10.9F, 1F });
        PIVOT.put("back_bottom", new float[] { 0F, 9.29F, 0F });
        PIVOT.put("front_bottom", new float[] { 0F, 11.9F, 0F });
    }

    private DiaperBones() {}

    /** The bones that have an animation and affect this bone, outermost ancestor first, the bone itself last. */
    public static List<String> animatedChain(String bone) {
        List<String> chain = new ArrayList<String>();
        for (String b = bone; b != null; b = PARENT.get(b)) {
            if (PIVOT.containsKey(b)) chain.add(b);
        }
        Collections.reverse(chain);
        return chain;
    }

    /** Bedrock pivot {x, y, z} of an animated bone. */
    public static float[] pivot(String bone) {
        return PIVOT.get(bone);
    }
}
