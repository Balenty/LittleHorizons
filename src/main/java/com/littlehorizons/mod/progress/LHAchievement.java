package com.littlehorizons.mod.progress;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.Achievement;
import net.minecraftforge.common.AchievementPage;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * All achievements with their place on the page "Little Horizons". Texts: {@code achievement.littlehorizons.<key>} in
 * en_US.lang. Only what always happens first is a parent, see {@link Progress#grant}. Never rename a key: worlds store
 * the achievements under it.
 */
public enum LHAchievement {

    // Accidents
    GET_USED_TO_IT("get_used_to_it", null, 0, 0, diaper(DiaperType.CLOTH, 1, 0)),
    NUMBER_TWO("number_two", GET_USED_TO_IT, 2, -2, item(LHItems.FECES)),
    FREQUENT_FLYER("frequent_flyer", GET_USED_TO_IT, -2, 0, diaper(DiaperType.PLASTIC, 7, 4), true),
    FORGOT_SOMETHING("forgot_something", GET_USED_TO_IT, -2, 2, item(LHItems.RAG)),
    WET_SHEETS("wet_sheets", GET_USED_TO_IT, -2, -2, block(LHBlocks.UNDERPAD, 1)),
    FULL_HOUSE("full_house", GET_USED_TO_IT, 2, 2, diaper(DiaperType.CLOTH, 4, 2)),
    OVERFLOW_ERROR("overflow_error", FULL_HOUSE, 4, 2, item(LHItems.PLASTIC_PANTS)),
    THAT_BURNS("that_burns", FULL_HOUSE, 4, 4, diaper(DiaperType.PULL_UP, 2, 1)),
    SLIPPERY_WHEN_WET("slippery_when_wet", null, 6, 2, block(LHBlocks.UNDERPAD, 0)),

    // Changing and care
    FRESH_START("fresh_start", GET_USED_TO_IT, 0, 6, block(LHBlocks.CHANGING_TABLE, 0)),
    UNDER_THE_STARS("under_the_stars", FRESH_START, 2, 8, block(LHBlocks.BABY_MOBILE, 0)),
    NOTHING_BUT_NET("nothing_but_net", FRESH_START, 2, 10, block(LHBlocks.DIAPER_PAIL, 0)),
    STRAIGHT_TO_THE_PAIL("straight_to_the_pail", null, 4, 10, item(LHItems.DIAPER_BAG)),
    SWEET_RELIEF("sweet_relief", null, 6, 4, item(LHItems.RASH_CREAM)),
    POWDERED("powdered", null, 4, 8, item(LHItems.BABY_POWDER_TIN)),
    GOOD_AS_NEW("good_as_new", null, 6, 8, new ItemStack(net.minecraft.init.Items.cauldron)),
    SQUEAKY_CLEAN("squeaky_clean", null, 6, 10, item(LHItems.MOP)),

    // Diapers and onesies
    PADDED("padded", null, 9, 0, diaper(DiaperType.PULL_UP, 0, 0)),
    FASHION_STATEMENT("fashion_statement", PADDED, 11, -2,
        Undergarment.createClean(DiaperType.PLASTIC, DiaperDesign.byId("diaper_peekabudragon"))),
    EXTRA_STUFFING("extra_stuffing", PADDED, 11, 0, item(LHItems.DIAPER_BOOSTER)),
    COLLECTOR("collector", PADDED, 11, 2, block(LHBlocks.DIAPER_SHELF, 0), true),
    EVENT_HORIZON("event_horizon", PADDED, 11, 4, diaper(DiaperType.VOID, 0, 0), true),
    WHERE_DID_IT_GO("where_did_it_go", EVENT_HORIZON, 13, 4, new ItemStack(net.minecraft.init.Items.ender_pearl)),
    DRESSED_UP("dressed_up", null, 9, 8, new ItemStack(LHItems.ONESIE, 1, 0)),
    MATCHING_SET("matching_set", DRESSED_UP, 11, 8, new ItemStack(LHItems.ONESIE, 1, 1)),
    WALK_IN_WARDROBE("walk_in_wardrobe", DRESSED_UP, 11, 10, new ItemStack(LHItems.ONESIE, 1, 10), true),

    // Sleeping
    SLEEP_LIKE_A_BABY("sleep_like_a_baby", null, -9, 0, block(LHBlocks.CRIB, 0)),
    LULLABY("lullaby", SLEEP_LIKE_A_BABY, -7, -2, block(LHBlocks.BABY_MOBILE, 1)),
    BEDTIME_BUDDY("bedtime_buddy", SLEEP_LIKE_A_BABY, -7, 0, block(LHBlocks.PLUSHIE, 1)),
    SLUMBER_PARTY("slumber_party", BEDTIME_BUDDY, -5, 0, block(LHBlocks.PLUSHIE, 3), true),
    DRY_NIGHT("dry_night", null, -9, 4, block(LHBlocks.NIGHTLIGHT, 0)),

    // Everyday life
    BEST_FRIENDS("best_friends", null, -7, 4, block(LHBlocks.PLUSHIE, 0)),
    BIG_KID("big_kid", null, -5, 4, block(LHBlocks.DUNNY, 0)),
    CHEERS("cheers", null, -9, 8, item(LHItems.BABY_BOTTLE)),
    TASTE_TESTER("taste_tester", CHEERS, -7, 8, new ItemStack(net.minecraft.init.Items.milk_bucket), true),
    BEST_SEAT("best_seat", CHEERS, -7, 10, block(LHBlocks.HIGH_CHAIR, 0)),
    MUTE_BUTTON("mute_button", null, -5, 8, item(LHItems.PACIFIER)),
    BEEP_BEEP("beep_beep", null, -9, 14, new ItemStack(LHItems.RIDE_ON_CAR, 1, 14)),
    ROAD_TRIP("road_trip", BEEP_BEEP, -7, 14, new ItemStack(LHItems.RIDE_ON_CAR, 1, 4)),
    PLAYTIME("playtime", null, -4, 14, block(LHBlocks.PLAYMAT, 0)),
    PRACTICE_MAKES_PERFECT("practice_makes_perfect", PLAYTIME, -2, 14, block(LHBlocks.TOY_BLOCKS, 0)),

    // For two players
    HERE_COMES_THE_AIRPLANE("here_comes_the_airplane", null, -5, 10, new ItemStack(net.minecraft.init.Items.bread)),
    TEAMWORK("teamwork", null, 1, 14, block(LHBlocks.CHANGING_TABLE, 1)),
    PROFESSIONAL_CARETAKER("professional_caretaker", TEAMWORK, 3, 14, item(LHItems.WET_WIPES), true),
    JUST_CHECKING("just_checking", null, 5, 14, diaper(DiaperType.PLASTIC, 0, 0)),
    FOLLOW_ME("follow_me", null, 7, 14, item(LHItems.TODDLER_LEASH)),
    SPECIAL_DELIVERY("special_delivery", FOLLOW_ME, 9, 14, block(LHBlocks.CHANGING_TABLE, 2)),
    THROWN_AWAY_THE_KEY("thrown_away_the_key", null, 11, 14, item(LHItems.LOCKABLE_PANTS));

    public final String key;
    public final LHAchievement parent;
    public final Achievement achievement;

    LHAchievement(String key, LHAchievement parent, int column, int row, ItemStack icon) {
        this(key, parent, column, row, icon, false);
    }

    LHAchievement(String key, LHAchievement parent, int column, int row, ItemStack icon, boolean special) {
        this.key = key;
        this.parent = parent;
        String name = LittleHorizonsMod.MODID + "." + key;
        this.achievement = new Achievement(
            "achievement." + name,
            name,
            column,
            row,
            icon,
            parent == null ? null : parent.achievement);
        if (parent == null) achievement.initIndependentStat();
        if (special) achievement.setSpecial();
    }

    /** Once, after items and blocks are registered. */
    public static void register() {
        Achievement[] all = new Achievement[values().length];
        for (LHAchievement a : values()) {
            a.achievement.registerStat();
            all[a.ordinal()] = a.achievement;
        }
        AchievementPage.registerAchievementPage(new AchievementPage("Little Horizons", all));
    }

    private static ItemStack item(Item item) {
        return new ItemStack(item);
    }

    private static ItemStack block(Block block, int meta) {
        return new ItemStack(block, 1, meta);
    }

    private static ItemStack diaper(DiaperType type, int liquids, int solids) {
        return Undergarment.create(type, DiaperDesign.byIndex(0), liquids, solids, false);
    }
}
