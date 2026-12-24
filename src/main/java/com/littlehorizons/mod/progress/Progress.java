package com.littlehorizons.mod.progress;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.blocks.BlockPlushie;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.BottleFill;
import com.littlehorizons.mod.items.OnesieDesign;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * Hands out the achievements and remembers what a player has done: counters, collections and the flags that complete
 * the checkbox quests. Server side only. Everything is kept in the persisted player data, so it survives death.
 */
public final class Progress {

    // Flags without an achievement, only for quests.
    public static final String METABOLISM_WINDOW = "metabolism_window";
    public static final String METABOLISM_SETTINGS = "metabolism_settings";
    public static final String SLEPT_IN_DIAPER = "slept_in_diaper";
    public static final String PLAY_AREA_TOYS = "play_area_toys";

    private static final String TAG = "progress";
    private static final String DONE = "done.";
    private static final String COUNT = "count.";
    private static final String SET = "set.";

    private static final int FREQUENT_FLYER_ACCIDENTS = 100;
    private static final int CARETAKER_CHANGES = 25;
    private static final int ROAD_TRIP_BLOCKS = 1000;

    private Progress() {}

    /** Real players on the server only, no machines. */
    private static boolean counts(EntityPlayer player) {
        return player instanceof EntityPlayerMP && !(player instanceof FakePlayer) && !player.worldObj.isRemote;
    }

    private static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound root = LockedPants.data(player, true);
        if (!root.hasKey(TAG, 10)) root.setTag(TAG, new NBTTagCompound());
        return root.getCompoundTag(TAG);
    }

    // ---- flags -------------------------------------------------------------------------------------------------

    public static void mark(EntityPlayer player, String key) {
        if (counts(player)) data(player).setBoolean(DONE + key, true);
    }

    public static boolean isMarked(EntityPlayer player, String key) {
        NBTTagCompound root = LockedPants.data(player, false);
        return root != null && root.getCompoundTag(TAG)
            .getBoolean(DONE + key);
    }

    // ---- achievements ------------------------------------------------------------------------------------------

    /** Vanilla refuses an achievement without its parent, so the parents are handed out first. */
    public static void grant(EntityPlayer player, LHAchievement goal) {
        if (!counts(player)) return;
        mark(player, goal.key);
        if (((EntityPlayerMP) player).func_147099_x()
            .hasAchievementUnlocked(goal.achievement)) return;
        if (goal.parent != null) grant(player, goal.parent);
        player.triggerAchievement(goal.achievement);
    }

    private static int count(EntityPlayer player, String key, int add) {
        NBTTagCompound data = data(player);
        int value = data.getInteger(COUNT + key);
        if (value < Integer.MAX_VALUE - add) value += add;
        data.setInteger(COUNT + key, value);
        return value;
    }

    /** Adds one entry to a collection. True once all {@code size} entries are there. */
    private static boolean collect(EntityPlayer player, String key, int index, int size) {
        NBTTagCompound data = data(player);
        int bits = data.getInteger(SET + key);
        int next = bits | 1 << index;
        if (next != bits) data.setInteger(SET + key, next);
        return next == (1 << size) - 1;
    }

    // ---- what happened -----------------------------------------------------------------------------------------

    public static void accident(EntityPlayer player, boolean messy) {
        if (!counts(player)) return;
        grant(player, LHAchievement.GET_USED_TO_IT);
        if (messy) grant(player, LHAchievement.NUMBER_TWO);
        if (count(player, "accidents", 1) >= FREQUENT_FLYER_ACCIDENTS) grant(player, LHAchievement.FREQUENT_FLYER);
    }

    public static void helperChange(EntityPlayer lying, EntityPlayer helper) {
        grant(lying, LHAchievement.FRESH_START);
        if (!counts(lying) || !counts(helper)) return;
        grant(lying, LHAchievement.TEAMWORK);
        grant(helper, LHAchievement.TEAMWORK);
        if (count(helper, "changes", 1) >= CARETAKER_CHANGES) grant(helper, LHAchievement.PROFESSIONAL_CARETAKER);
    }

    public static void sip(EntityPlayer player, BottleFill fill, boolean seated) {
        if (!counts(player)) return;
        grant(player, LHAchievement.CHEERS);
        if (seated) grant(player, LHAchievement.BEST_SEAT);
        if (collect(player, "drinks", fill.ordinal(), BottleFill.values().length)) {
            grant(player, LHAchievement.TASTE_TESTER);
        }
    }

    public static void plushieBonus(EntityPlayer player, int variant) {
        if (!counts(player)) return;
        grant(player, LHAchievement.BEDTIME_BUDDY);
        if (collect(player, "plushies", variant, BlockPlushie.VARIANTS.length)) {
            grant(player, LHAchievement.SLUMBER_PARTY);
        }
    }

    public static void drove(EntityPlayer player, int blocks) {
        if (counts(player) && count(player, "driven", blocks) >= ROAD_TRIP_BLOCKS) {
            grant(player, LHAchievement.ROAD_TRIP);
        }
    }

    /** Once per second: what the player wears. */
    public static void checkOutfit(EntityPlayer player) {
        if (!counts(player)) return;
        Undergarment diaper = Undergarment.worn(player);
        String motive = null;
        if (diaper != null) {
            grant(player, LHAchievement.PADDED);
            if (!DiaperDesign.PLAIN_ID.equals(diaper.design().id)) {
                motive = diaper.design().id;
                grant(player, LHAchievement.FASHION_STATEMENT);
            }
            if (diaper.isBoosted()) grant(player, LHAchievement.EXTRA_STUFFING);
            if (diaper.isUnlimited()) grant(player, LHAchievement.EVENT_HORIZON);
            if (collect(player, "diapers", diaper.type().meta, DiaperType.values().length)) {
                grant(player, LHAchievement.COLLECTOR);
            }
        }
        int onesie = BaublesIntegration.getWornOnesieMeta(player);
        if (onesie < 0) return;
        grant(player, LHAchievement.DRESSED_UP);
        int design = OnesieDesign.clamp(onesie);
        if (design == 0) return; // Plain White is not one of the 18 designs
        if (collect(player, "onesies", design - 1, OnesieDesign.count() - 1)) {
            grant(player, LHAchievement.WALK_IN_WARDROBE);
        }
        if (motive != null && motive.equals(OnesieDesign.diaperMotive(design))) {
            grant(player, LHAchievement.MATCHING_SET);
        }
    }
}
