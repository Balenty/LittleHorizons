package com.littlehorizons.mod.effects;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.MatDecor;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.ItemFootwear;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.network.MessageState;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * Gameplay effects of wearing a diaper: accident root, "full diaper" slowdown and crinkling footsteps.
 *
 * The root and the slowdown are movement-speed attribute modifiers and NOT potion effects, so they have no HUD
 * icon, no particles and no special rendering from other mods (some GTNH mods draw Slowness as ice). The server
 * adds the modifier; vanilla syncs attribute changes to the player's client, which then moves accordingly.
 * The modifiers are not saved, so they disappear on relog; they are re-applied while the conditions still hold.
 */
public final class DiaperEffects {

    private static final UUID ROOT_ID = UUID.fromString("5a13e27e-bcf6-47a3-a61d-402fccdc14a9");
    private static final UUID LYING_ID = UUID.fromString("6da45e2a-d7c2-4bc2-a4f7-633e4327acbd");
    private static final UUID PANTS_ID = UUID.fromString("62913578-4cf3-4c2c-a21d-f5f6fe21b08e");
    private static final UUID DOUBLE_ID = UUID.fromString("0c3e9d1a-4f55-4d0c-9a53-3b7d6a1e2f84");
    private static final UUID BOOTIES_ID = UUID.fromString("c4d1f6a2-6f0b-4d0e-9b0a-2b7f5e8c1d93");
    private static final UUID SLOW_ID = UUID.fromString("b505eb3f-5f5d-4c92-b602-a1e0bb013f26");
    private static final double BOOTIES_SPEED = 0.10D;
    private static final String TAG_ROOT_UNTIL = "littlehorizons.rootUntil";
    private static final String TAG_PANTS_UNTIL = "littlehorizons.pantsUntil";
    private static final String TAG_RASH_COUNTDOWN = "littlehorizons.rashCountdown";
    private static final String TAG_RASH_STING_UNTIL = "littlehorizons.rashStingUntil";
    private static final String TAG_POWDER_UNTIL = "littlehorizons.powderUntil";
    private static final String TAG_PROTECT_KIND = "littlehorizons.protectKind";
    private static final int RASH_STING_TICKS = 80;
    public static final int PROTECT_NONE = 0;
    public static final int PROTECT_POWDER = 1;
    public static final int PROTECT_CREAM = 2;
    private static final int RASH_MESSAGE_VARIANTS = 2;

    /** Diaper rash damage: ignores armor, death message "death.attack.littlehorizons.rash". */
    public static final DamageSource RASH = new RashDamage();

    private static final class RashDamage extends DamageSource {

        RashDamage() {
            super("littlehorizons.rash");
            setDamageBypassesArmor();
        }
    }

    private static final double STEP_DISTANCE = 1.8D; // roughly every two walking blocks
    /** Per-player {prevX, prevZ, accumulatedDistance} tracked server-side (distanceWalkedModified is client-side). */
    private static final Map<EntityPlayer, double[]> LAST_STEP = new WeakHashMap<EntityPlayer, double[]>();

    private DiaperEffects() {}

    // ---- attribute helpers -----------------------------------------------------------------------------------

    /** Operation 2 multiplies the final speed by (1 + amount): -1.0 = standing still, -0.15 = 15% slower. */
    private static void setSpeedModifier(EntityPlayer player, UUID id, String name, double amount) {
        IAttributeInstance speed = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        AttributeModifier existing = speed.getModifier(id);
        if (existing != null) {
            if (existing.getAmount() == amount) return;
            speed.removeModifier(existing);
        }
        speed.applyModifier(new AttributeModifier(id, name, amount, 2).setSaved(false));
    }

    private static void removeSpeedModifier(EntityLivingBase entity, UUID id) {
        IAttributeInstance speed = entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        AttributeModifier existing = speed.getModifier(id);
        if (existing != null) speed.removeModifier(existing);
    }

    // ---- accident root ---------------------------------------------------------------------------------------

    /** Server side: roots the player for a short moment (accident, with a diaper on). */
    public static void root(EntityPlayer player) {
        root(player, LHConfig.accidentRootTicks);
    }

    /**
     * Server side: roots the player for the given time after an accident, 40 % shorter with a Pacifier. A longer root
     * that is already running is not shortened.
     */
    public static void root(EntityPlayer player, int ticks) {
        if (BaublesIntegration.isWearingPacifier(player)) ticks = ticks * 60 / 100;
        if (ticks <= 0) return;
        setSpeedModifier(player, ROOT_ID, "littlehorizons.accident.root", -1.0D);
        NBTTagCompound data = player.getEntityData();
        long until = player.worldObj.getTotalWorldTime() + ticks;
        if (until > data.getLong(TAG_ROOT_UNTIL)) data.setLong(TAG_ROOT_UNTIL, until);
    }

    /** Server side: an accident in trousers without a diaper makes walking hard for a while. */
    public static void soiledPants(EntityPlayer player) {
        int level = LHConfig.pantsSlowLevel;
        int ticks = LHConfig.pantsSlowSeconds * 20;
        if (level < 0 || ticks <= 0) return;
        setSpeedModifier(player, PANTS_ID, "littlehorizons.soiled_pants", -0.15D * (level + 1));
        NBTTagCompound data = player.getEntityData();
        long until = player.worldObj.getTotalWorldTime() + ticks;
        if (until > data.getLong(TAG_PANTS_UNTIL)) data.setLong(TAG_PANTS_UNTIL, until);
    }

    /** Server side: immediately removes the soiled-pants slowdown (used by Wet Wipes). Returns true if active. */
    public static boolean clearSoiledPants(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        boolean had = data.hasKey(TAG_PANTS_UNTIL) || player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getModifier(PANTS_ID) != null;
        if (had) {
            removeSpeedModifier(player, PANTS_ID);
            data.removeTag(TAG_PANTS_UNTIL);
        }
        return had;
    }

    /** Server side, every tick: ends the timed effects (root, soiled pants) when their time is up. */
    public static void tickRoot(EntityPlayer player) {
        expire(player, ROOT_ID, TAG_ROOT_UNTIL);
        expire(player, PANTS_ID, TAG_PANTS_UNTIL);
    }

    private static void expire(EntityPlayer player, UUID id, String tag) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(tag)) return;
        boolean applied = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getModifier(id) != null;
        if (!applied || player.worldObj.getTotalWorldTime() >= data.getLong(tag)) {
            removeSpeedModifier(player, id);
            data.removeTag(tag);
        }
    }

    /** Holds a player on the changing table: no walking (and no jumping, see isRooted) until it is removed. */
    public static void setLying(EntityPlayer player, boolean lying) {
        if (lying) {
            setSpeedModifier(player, LYING_ID, "littlehorizons.lying", -1.0D);
        } else {
            removeSpeedModifier(player, LYING_ID);
        }
    }

    /** Works on both sides: the client knows the modifier because attribute changes are synced to it. */
    public static boolean isRooted(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) return false;
        IAttributeInstance speed = entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        return speed.getModifier(ROOT_ID) != null || speed.getModifier(LYING_ID) != null;
    }

    // ---- full diaper slowdown --------------------------------------------------------------------------------

    /**
     * Server side, about once per second: a full diaper (wetness OR messiness at the maximum) slows the player
     * until the diaper is removed or replaced by a fresh one.
     */
    public static void updateFullPenalty(EntityPlayer player) {
        int level = LHConfig.fullDiaperSlowness;
        Undergarment u = Undergarment.worn(player);
        DiaperType type = u != null ? u.type() : null;
        // Pull-Ups stay discreet and lightweight even when full (no movement slowdown).
        boolean full = u != null && !type.isPullUp() && (u.isWetFull() || u.isMessyFull());
        // A onesie holds the full diaper up: half the slowdown.
        double weight = full && BaublesIntegration.getWornOnesieMeta(player) >= 0 ? 0.5D : 1.0D;
        if (full && level >= 0) {
            setSpeedModifier(player, SLOW_ID, "littlehorizons.full_diaper", -0.15D * (level + 1) * weight);
        } else {
            removeSpeedModifier(player, SLOW_ID);
        }
        // A full double diaper is extra heavy: slower on top of the normal full-diaper slowdown.
        boolean doubled = type != null && type.doubled;
        if (full && doubled && LHConfig.doubleFullExtraSlowPercent > 0) {
            setSpeedModifier(
                player,
                DOUBLE_ID,
                "littlehorizons.double_diaper",
                -LHConfig.doubleFullExtraSlowPercent / 100.0D * weight);
        } else {
            removeSpeedModifier(player, DOUBLE_ID);
        }
    }

    // ---- Booties ---------------------------------------------------------------------------------------------

    /**
     * Server side, every tick: a bit faster on Playmats. In the air the last state stays, so jumping changes nothing.
     */
    public static void updateBooties(EntityPlayer player) {
        if (!ItemFootwear.isWearing(player, LHItems.BOOTIES)) {
            removeSpeedModifier(player, BOOTIES_ID);
            return;
        }
        if (!player.onGround) return;
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY + 0.01D);
        int z = MathHelper.floor_double(player.posZ);
        // One block lower: standing on Toy Blocks or other things on the mat
        if (MatDecor.isMat(player.worldObj, x, y, z) || MatDecor.isMat(player.worldObj, x, y - 1, z)) {
            setSpeedModifier(player, BOOTIES_ID, "littlehorizons.booties", BOOTIES_SPEED);
        } else {
            removeSpeedModifier(player, BOOTIES_ID);
        }
    }

    // ---- diaper rash and baby powder -------------------------------------------------------------------------

    /**
     * Server side, once per second. While the worn diaper is completely full (wetness AND messiness at the maximum)
     * a random countdown runs and stings the wearer for a little damage every now and then. Baby powder freezes
     * the countdown for a few minutes.
     */
    public static void updateRash(EntityPlayer player) {
        float damage = LHConfig.rashDamage;
        NBTTagCompound data = player.getEntityData();
        Undergarment u = Undergarment.worn(player);
        boolean soiled = u != null && u.isWetFull() && u.isMessyFull();
        if (damage <= 0 || !soiled) {
            data.removeTag(TAG_RASH_COUNTDOWN); // a change of diaper starts over with a fresh random interval
            data.removeTag(TAG_RASH_STING_UNTIL);
            return;
        }
        if (player.worldObj.getTotalWorldTime() < data.getLong(TAG_POWDER_UNTIL)) return; // paused by baby powder
        if (BaublesIntegration.isWearingPacifier(player) && (player.ticksExisted / 20) % 2 == 0) return;

        int countdown = data.hasKey(TAG_RASH_COUNTDOWN) ? data.getInteger(TAG_RASH_COUNTDOWN)
            : nextRashInterval(player);
        countdown--;
        if (countdown > 0) {
            data.setInteger(TAG_RASH_COUNTDOWN, countdown);
            return;
        }
        data.setInteger(TAG_RASH_COUNTDOWN, nextRashInterval(player));
        if (!LHConfig.rashCanKill && player.getHealth() <= damage) return;
        if (player.attackEntityFrom(RASH, damage)) Progress.grant(player, LHAchievement.THAT_BURNS);
        data.setLong(TAG_RASH_STING_UNTIL, player.worldObj.getTotalWorldTime() + RASH_STING_TICKS);
        if (player instanceof EntityPlayerMP) {
            NetworkHandler.CHANNEL.sendTo(MessageState.of((EntityPlayerMP) player), (EntityPlayerMP) player);
        }
        if (LHConfig.accidentMessages) {
            int variant = 1 + player.getRNG()
                .nextInt(RASH_MESSAGE_VARIANTS);
            Chat.warn(player, "message.littlehorizons.rash." + variant);
        }
    }

    private static int nextRashInterval(EntityPlayer player) {
        int lo = Math.max(1, LHConfig.rashMinSeconds);
        int hi = Math.max(lo, LHConfig.rashMaxSeconds);
        int seconds = lo + player.getRNG()
            .nextInt(hi - lo + 1);
        // No scratching with Mittens on: half as long again until the next sting
        return BaublesIntegration.getWornMeta(player, LHItems.MITTENS) >= 0 ? seconds * 3 / 2 : seconds;
    }

    /** Server side: uses up baby powder. Returns false (and nothing happens) if no diaper is worn. */
    public static boolean applyPowder(EntityPlayer player) {
        if (Undergarment.worn(player) == null) return false;
        applyRashProtection(player, LHConfig.powderMinutes, PROTECT_POWDER);
        Progress.grant(player, LHAchievement.POWDERED);
        return true;
    }

    /** Server side: pauses diaper rash for at least {@code minutes} minutes and resets the countdown. */
    public static void applyRashProtection(EntityPlayer player, int minutes, int kind) {
        NBTTagCompound data = player.getEntityData();
        long until = player.worldObj.getTotalWorldTime() + Math.max(1, minutes) * 60L * 20L;
        if (until >= data.getLong(TAG_POWDER_UNTIL)) {
            data.setLong(TAG_POWDER_UNTIL, until);
            data.setByte(TAG_PROTECT_KIND, (byte) kind);
        }
        data.removeTag(TAG_RASH_COUNTDOWN);
        data.removeTag(TAG_RASH_STING_UNTIL);
    }

    /** Remaining ticks (0..80) of a fresh rash damage sting so the HUD can wince & highlight the chafing diaper. */
    public static int getRashStingTicks(EntityPlayer player) {
        if (getRashProtectionSeconds(player) > 0) return 0;
        Undergarment u = Undergarment.worn(player);
        if (u == null || !u.isWetFull() || !u.isMessyFull()) return 0;
        long rem = player.getEntityData()
            .getLong(TAG_RASH_STING_UNTIL) - player.worldObj.getTotalWorldTime();
        return rem > 0 ? (int) Math.min(RASH_STING_TICKS, rem) : 0;
    }

    public static int getRashProtectionSeconds(EntityPlayer player) {
        long rem = player.getEntityData()
            .getLong(TAG_POWDER_UNTIL) - player.worldObj.getTotalWorldTime();
        return rem > 0 ? (int) ((rem + 19L) / 20L) : 0;
    }

    public static int getRashProtectionKind(EntityPlayer player) {
        if (getRashProtectionSeconds(player) <= 0) return PROTECT_NONE;
        int k = player.getEntityData()
            .getByte(TAG_PROTECT_KIND);
        return k == PROTECT_CREAM ? PROTECT_CREAM : PROTECT_POWDER;
    }

    // ---- footsteps -------------------------------------------------------------------------------------------

    /** Server side, every tick: material-dependent crinkle sound when walking with a diaper on. */
    public static void footsteps(EntityPlayer player) {
        Undergarment u = Undergarment.worn(player);
        if (u == null) {
            LAST_STEP.remove(player);
            return;
        }
        double[] state = LAST_STEP.get(player);
        if (state == null) {
            LAST_STEP.put(player, new double[] { player.posX, player.posZ, 0.0D });
            return;
        }
        double dx = player.posX - state[0];
        double dz = player.posZ - state[1];
        state[0] = player.posX;
        state[1] = player.posZ;

        if (!player.onGround || player.isInWater() || player.isRiding() || player.capabilities.isFlying) return;
        double moved = Math.hypot(dx, dz);
        if (moved <= 0.001D || moved > 4.0D) return; // ignore standing still or teleports
        state[2] += moved;
        if (state[2] < STEP_DISTANCE) return;
        state[2] = 0.0D;

        DiaperType type = u.type();
        boolean plastic = type.plastic;
        boolean doubled = type.doubled;
        float volume;
        float basePitch;
        if (type.isPullUp()) {
            volume = 0.14F;
            basePitch = 1.15F;
        } else if (plastic) {
            volume = doubled ? 0.95F : 0.75F;
            basePitch = doubled ? 1.00F : 1.08F;
        } else {
            volume = doubled ? 0.45F : 0.30F;
            basePitch = doubled ? 0.82F : 0.88F;
        }
        if (player.isSneaking()) volume *= 0.4F;
        double fullness = Math.max(u.getLiquidsPercent(), u.getSolidsPercent());
        float pitch = basePitch - (float) (fullness * 0.08D)
            + player.getRNG()
                .nextFloat() * 0.18F;
        player.worldObj.playSoundAtEntity(player, LHSounds.CRINKLE, volume, pitch);
    }
}
