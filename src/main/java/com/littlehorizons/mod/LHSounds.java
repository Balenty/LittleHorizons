package com.littlehorizons.mod;

/**
 * Sound names. 1.7.10 has no SoundEvents registry, sounds are plain strings.
 */
public final class LHSounds {

    /** Our own event in sounds.json; the game picks one of crinkle00..crinkle05 at random on every play. */
    public static final String CRINKLE = LittleHorizonsMod.MODID + ":crinkle";

    /** Flush of the Dunny, made by scripts/GenerateDunnyFlush.java. */
    public static final String DUNNY_FLUSH = LittleHorizonsMod.MODID + ":dunny_flush";

    /** Working sound of the Diaper Factory, made by scripts/GenerateFactoryLoop.java. */
    public static final String FACTORY_LOOP = LittleHorizonsMod.MODID + ":factory_loop";

    /** Messiness accident. Modern SoundEvents.CHICKEN_EGG = "mob.chicken.plop" in 1.7.10. */
    public static final String ACCIDENT_MESS = "mob.chicken.plop";

    /**
     * Wetness accident. Modern SoundEvents.BOTTLE_EMPTY does not exist in 1.7.10; the closest vanilla sound is
     * the trickling water. Change it here if you prefer another one (e.g. "random.splash").
     */
    public static final String ACCIDENT_WET = "liquid.water";

    private LHSounds() {}
}
