package com.littlehorizons.mod.metabolism;

import net.minecraft.entity.player.EntityPlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.BlockUrinePuddle;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.effects.PlayArea;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * The pang state machine, ported 1:1 from the original mod's Metabolism class. One call of {@link #tick} per
 * player tick; the state machine advances once per second.
 *
 * Difference to the original: it ran on the client and synced to the server. Here it runs on the server only,
 * so item NBT changes are authoritative and no network messages are needed.
 */
public final class Metabolism {

    private static final int DEFAULT_PANG_DURATION = 10;
    private static final int DELAY_SECONDS = 60;
    private static final int MIN_INTERVAL = MetabolismSettings.MIN_INTERVAL;

    private final EntityPlayer player;
    private final MetabolismType type;
    private final MetabolismState s;

    private Metabolism(EntityPlayer player, MetabolismType type, MetabolismState state) {
        this.player = player;
        this.type = type;
        this.s = state;
    }

    /** Server side, one metabolism step: call once per second. */
    public static void tick(EntityPlayer player) {
        if (!player.isEntityAlive()) return;
        int playArea = PlayArea.update(player);
        if (playArea != PlayArea.NONE) Progress.grant(player, LHAchievement.PLAYTIME);
        if (playArea == PlayArea.WITH_TOYS) Progress.mark(player, Progress.PLAY_AREA_TOYS);
        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState state = MetabolismState.load(player, type);
            if (!state.enabled) continue;
            new Metabolism(player, type, state).step(playArea);
            state.save(player);
        }
    }

    /**
     * Used by the dunny: resets the state machine (control decay, interval, pang) of every ENABLED type, like the
     * original's reset(). Returns how many types were reset (0 = metabolism is switched off).
     */
    public static int resetControl(EntityPlayer player) {
        int count = 0;
        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState state = MetabolismState.load(player, type);
            if (!state.enabled) continue;
            state.resetState();
            state.pressure = 0; // the dunny empties everything
            state.urgeCountdown = 0;
            state.save(player);
            count++;
        }
        return count;
    }

    /**
     * Used after a diaper change: an accident or relief phase that is still running ends at once and the state goes
     * back to calm. Urges that are about to come (Minor, Major, Delay) and the rest of the state stay as they are.
     */
    public static void calmAfterChange(EntityPlayer player) {
        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState state = MetabolismState.load(player, type);
            if (!state.enabled) continue;
            if (state.pang == Pang.Accident || state.pang == Pang.Relief) {
                state.pang = Pang.None;
                state.pangDuration = 0;
                state.save(player);
            }
        }
    }

    private static boolean canLeak(EntityPlayer player) {
        return LHConfig.enableLeakage
            && !com.littlehorizons.mod.integration.BaublesIntegration.isWearingPlasticPants(player);
    }

    /**
     * Server side: called when the player wakes up after sleeping through the night. For each enabled metabolism type
     * there is a configurable chance of waking up with a fuller diaper (or a puddle / feces if unprotected).
     */
    public static void onSleptThroughNight(EntityPlayer player) {
        if (player.worldObj.isRemote) return;
        if (Undergarment.worn(player) != null) Progress.mark(player, Progress.SLEPT_IN_DIAPER);
        if (!LHConfig.bedwettingEnabled) {
            Progress.grant(player, LHAchievement.DRY_NIGHT);
            return;
        }
        boolean wetHappened = false;
        boolean messHappened = false;
        boolean leaked = false;
        Undergarment u = Undergarment.worn(player);

        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState state = MetabolismState.load(player, type);
            if (!state.enabled) continue;
            float chance = type == MetabolismType.Wet ? LHConfig.bedwettingWetChance : LHConfig.bedwettingMessChance;
            if (chance <= 0.0F || player.getRNG()
                .nextFloat() >= chance) continue;

            int maxAdd = Math.max(1, LHConfig.bedwettingMaxUnits);
            int units = 1 + (maxAdd > 1 ? player.getRNG()
                .nextInt(maxAdd) : 0);

            if (type == MetabolismType.Wet) {
                wetHappened = true;
                if (u == null) {
                    if (canLeak(player)) BlockUrinePuddle.tryPlaceNearBed(player.worldObj, player);
                } else {
                    int before = u.getLiquids();
                    int max = u.getMaxLiquids();
                    u.setLiquids(Undergarment.addCapped(before, units, max));
                    if (!u.isUnlimited() && before + units > max) {
                        leaked = true;
                        if (canLeak(player)) BlockUrinePuddle.tryPlaceNearBed(player.worldObj, player);
                    }
                }
            } else {
                messHappened = true;
                if (u == null) {
                    if (canLeak(player)) {
                        player.entityDropItem(
                            new net.minecraft.item.ItemStack(com.littlehorizons.mod.items.LHItems.FECES, 1),
                            0.0F);
                    }
                } else {
                    u.setSolids(Undergarment.addCapped(u.getSolids(), units, u.getMaxSolids()));
                }
            }
            state.resetState();
            state.pressure = 0;
            state.urgeCountdown = 0;
            state.save(player);
        }

        if (!wetHappened && !messHappened) {
            Progress.grant(player, LHAchievement.DRY_NIGHT);
            return;
        }
        Progress.accident(player, messHappened);
        Progress.grant(player, LHAchievement.WET_SHEETS);
        DiaperEffects.updateFullPenalty(player);
        if (LHConfig.accidentMessages) {
            int variant = 1 + player.getRNG()
                .nextInt(MESSAGE_VARIANTS);
            String kind;
            if (u == null) {
                kind = "nodiaper";
            } else if (leaked || u.isWetFull() || u.isMessyFull()) {
                kind = "full";
            } else {
                kind = "diaper";
            }
            Chat.warn(player, "message.littlehorizons.sleep." + kind + "." + variant);
        }
    }

    /** Set by triggerAccident(); the decay checks of the same second are skipped then. */
    private boolean accidentThisStep;

    private void step(int playArea) {
        s.tickCount++;
        if (playArea != PlayArea.NONE) play(playArea == PlayArea.WITH_TOYS);
        accidentThisStep = false;
        decayPressure();
        handlePangState();
        if (!accidentThisStep) handleControlDecay();
        if (!accidentThisStep && playArea == PlayArea.NONE) handleIntervalDecay();
        if (!accidentThisStep) handleEatingUrge();
    }

    /**
     * One second in a play area: makes up for this second's decay. With toys the control also comes back slowly, but
     * only up to a part of the maximum; a higher value stays as it is.
     */
    private void play(boolean toys) {
        s.controlBonus += Math.max(0, -s.controlDecay);
        if (!toys) return;
        double limit = PlayArea.RECOVERY_LIMIT * s.control;
        double missing = limit - (s.controlDecay * s.tickCount + s.control + s.controlBonus);
        if (missing <= 0) return;
        double step = limit / PlayArea.RECOVERY_SECONDS;
        s.controlBonus += Math.min(missing, step);
        if (missing <= step) Progress.grant(player, LHAchievement.PRACTICE_MAKES_PERFECT);
    }

    /** Pressure from food and drinks fades away linearly. */
    private void decayPressure() {
        if (s.pressure > 0) {
            s.pressure = Math.max(0, s.pressure - 1.0 / Math.max(1, LHConfig.pressureFadeSeconds));
        }
    }

    /**
     * A meal causes an extra urge after a short delay, without waiting for the interval. It is strong or weak by
     * the usual rule (intensity against the current control, which the pressure has lowered). If the metabolism is
     * busy at that moment (accident, relief, pause) the extra urge is dropped.
     */
    private void handleEatingUrge() {
        if (s.urgeCountdown <= 0) return;
        s.urgeCountdown--;
        if (s.urgeCountdown > 0 || s.pang != Pang.None) return;
        pangStart(s.intensity > s.currentControl ? Pang.Major : Pang.Minor, DEFAULT_PANG_DURATION);
        if (LHConfig.accidentMessages) {
            int variant = 1 + player.getRNG()
                .nextInt(MESSAGE_VARIANTS);
            Chat.warn(player, "message.littlehorizons.urge." + type.key() + "." + variant);
        }
    }

    /**
     * Server side: the player has eaten ({@code drink} = false) or drunk something. {@code hunger} is how much hunger
     * it restores (-1 = unknown, counts as a normal portion). The pressure scales with it: a berry gives a fraction,
     * a big breaded steak a multiple of the base pressure.
     */
    public static void onConsumed(EntityPlayer player, boolean drink, int hunger) {
        if (!LHConfig.eatingEffects) return;
        float scale = 1.0F;
        if (hunger > 0) {
            scale = (float) hunger / Math.max(1, LHConfig.foodReferenceHunger);
            scale = Math.max(LHConfig.foodScaleMin, Math.min(LHConfig.foodScaleMax, scale));
        }
        for (MetabolismType type : MetabolismType.values()) {
            float add = type == MetabolismType.Wet ? (drink ? LHConfig.drinkWetPressure : LHConfig.eatWetPressure)
                : (drink ? LHConfig.drinkMessPressure : LHConfig.eatMessPressure);
            add *= scale;
            if (add <= 0) continue;
            MetabolismState state = MetabolismState.load(player, type);
            if (!state.enabled) continue;
            state.pressure = Math.min(1.0, state.pressure + add);
            if (add >= MIN_PRESSURE_FOR_URGE) {
                int lo = Math.max(1, LHConfig.urgeDelayMinSeconds);
                int hi = Math.max(lo, LHConfig.urgeDelayMaxSeconds);
                int delay = lo + player.getRNG()
                    .nextInt(hi - lo + 1);
                if (type == MetabolismType.Mess) delay *= 2; // digestion takes longer
                // eating again never postpones an urge that is already on its way
                if (state.urgeCountdown <= 0 || delay < state.urgeCountdown) state.urgeCountdown = delay;
            }
            state.save(player);
        }
    }

    /** Small snacks and sips only add pressure; they do not cause an extra urge of their own. */
    private static final double MIN_PRESSURE_FOR_URGE = 0.04;

    private void handlePangState() {
        switch (s.pang) {
            case Delay:
                handleDelay();
                break;
            case Relief:
                handleRelief();
                break;
            case Accident:
                handleAccident();
                break;
            case Major:
            case Minor:
                handlePangs();
                break;
            case None:
            default:
                handlePangNone();
                break;
        }
    }

    private void handleDelay() {
        if (s.pangDuration <= 0) {
            pangStop();
            if (LHConfig.minorAfterDelay) {
                pangStart(Pang.Minor, DEFAULT_PANG_DURATION); // as in the original since 0.1.14
            } else {
                s.resetState();
            }
        } else {
            pangTick();
        }
    }

    private void handleRelief() {
        if (s.pangDuration <= 0) {
            pangStop();
            s.resetState();
            pangStart(Pang.Delay, DELAY_SECONDS);
        } else {
            pangTick();
        }
    }

    private void handleAccident() {
        if (s.pangDuration <= 0) {
            pangStop();
            pangStart(Pang.Relief, DEFAULT_PANG_DURATION / 2);
        } else {
            pangTick();
        }
    }

    private void handlePangs() {
        if (s.pangDuration <= 0) {
            boolean accident = false;
            if (s.pang == Pang.Major) {
                accident = player.getRNG()
                    .nextDouble() > s.currentControl;
            }
            pangStop();
            if (accident) triggerAccident();
        } else {
            pangTick();
        }
    }

    private void handlePangNone() {
        if (s.tickCount % Math.max(DEFAULT_PANG_DURATION, Math.ceil(s.currentInterval)) != 0) return;
        Pang pang = s.intensity > s.currentControl ? Pang.Major : Pang.Minor;
        pangStart(pang, DEFAULT_PANG_DURATION);
    }

    /** Accident and relief pause the decay of control and interval (original 0.1.14). */
    private boolean isCalmingDown() {
        return s.pang == Pang.Accident || s.pang == Pang.Relief;
    }

    private void handleControlDecay() {
        if (isDelayed() || isCalmingDown()) return;
        double decayed = Math.max(0, (s.controlDecay * s.tickCount) + s.control + s.controlBonus);
        if (decayed <= 0) {
            triggerAccident(); // the deadline does not depend on the pressure
        } else {
            s.currentControl = Math.max(0, decayed - s.pressure); // food pressure lowers the effective control
        }
    }

    private void handleIntervalDecay() {
        if (isDelayed() || isCalmingDown()
            || s.tickCount % Math.max(DEFAULT_PANG_DURATION, Math.ceil(s.currentInterval)) != 0) return;
        double newInterval = s.currentInterval * (1 - s.intervalDecay);
        if (newInterval <= MIN_INTERVAL) {
            triggerAccident();
        } else {
            s.currentInterval = newInterval;
        }
    }

    private boolean isDelayed() {
        return s.pang == Pang.Delay && s.pangDuration > 0;
    }

    private void triggerAccident() {
        // Fix against the original: restart the decay clock. Without this the control stays at 0 once it has decayed
        // away, and every following second is another accident (forever, the player stays rooted).
        s.tickCount = 0;
        s.controlBonus = 0;
        s.pressure = 0; // an accident empties everything
        s.urgeCountdown = 0;
        accidentThisStep = true;
        s.currentInterval = s.interval;
        s.currentControl = s.control;
        pangStart(Pang.Accident, DEFAULT_PANG_DURATION / 2);
    }

    private void pangStart(Pang pang, int duration) {
        s.pang = pang;
        s.pangDuration = duration;
        if (pang == Pang.Accident) onAccident();
    }

    private void pangStop() {
        s.pang = Pang.None;
        s.pangDuration = 0;
    }

    private void pangTick() {
        s.pangDuration--;
    }

    /** How many alternative chat lines exist per stage (see en_US.lang). */
    private static final int MESSAGE_VARIANTS = 2;

    /**
     * Original PangEventHandler: an accident fills the worn diaper by one unit. New in this port: sound, a short
     * root, the "full diaper" slowness and chat messages that depend on how full the diaper is afterwards.
     */
    private void onAccident() {
        Undergarment u = Undergarment.worn(player);
        // No diaper: with trousers on it ends up in the trousers, without anything it is plain embarrassing.
        boolean pants = u == null && player.getCurrentArmor(1) != null;
        boolean naked = u == null && !pants;
        String stage = fill(u, pants);

        Progress.accident(player, type == MetabolismType.Mess);
        if (u == null) Progress.grant(player, LHAchievement.FORGOT_SOMETHING);
        if (stage.equals("full")) Progress.grant(player, LHAchievement.FULL_HOUSE);
        if (stage.equals("leak")) Progress.grant(player, LHAchievement.OVERFLOW_ERROR);
        if (stage.equals("void")) Progress.grant(player, LHAchievement.WHERE_DID_IT_GO);

        playSound();
        if (naked) {
            DiaperEffects.root(player, LHConfig.nakedFreezeSeconds * 20); // frozen with shame
        } else {
            DiaperEffects.root(player);
        }
        if (pants) DiaperEffects.soiledPants(player);
        DiaperEffects.updateFullPenalty(player); // slows right away if the diaper just became full

        if (LHConfig.accidentMessages) {
            int variant = 1 + player.getRNG()
                .nextInt(MESSAGE_VARIANTS);
            Chat.warn(player, "message.littlehorizons.accident." + type.key() + "." + stage + "." + variant);
        }
    }

    private void playSound() {
        player.worldObj.playSoundAtEntity(
            player,
            type == MetabolismType.Wet ? LHSounds.ACCIDENT_WET : LHSounds.ACCIDENT_MESS,
            1.0F,
            1.0F);
    }

    /** Server side: operators may let go without an urge. */
    public static boolean canReleaseAnytime(EntityPlayer player) {
        return player.canCommandSenderUseCommand(2, "metabolism");
    }

    /**
     * Server side: the player lets go on purpose (release key or the button in the metabolism window). Needs a diaper
     * and, except for operators, a type that is switched on and a current urge. It fills the diaper like an accident,
     * but it is none: no freeze, no
     * accident count, and the usual pause follows.
     */
    public static void release(EntityPlayer player, MetabolismType type) {
        if (!player.isEntityAlive()) return;
        String key = "message.littlehorizons.release." + type.key() + ".";
        MetabolismState state = MetabolismState.load(player, type);
        boolean anytime = canReleaseAnytime(player);
        if (!state.enabled && !anytime) {
            Chat.warn(player, key + "off");
            return;
        }
        Undergarment u = Undergarment.worn(player);
        if (u == null) {
            Chat.warn(player, "message.littlehorizons.release.nodiaper");
            return;
        }
        if (state.pang != Pang.Minor && state.pang != Pang.Major && !anytime) {
            Chat.warn(player, key + "nourge");
            return;
        }
        Metabolism m = new Metabolism(player, type, state);
        String stage = m.fill(u, false);
        if (state.enabled) { // a type that is switched off does not tick, a pang would get stuck
            state.resetState();
            state.pressure = 0;
            state.urgeCountdown = 0;
            m.pangStart(Pang.Relief, DEFAULT_PANG_DURATION / 2); // the pause follows by itself
            state.save(player);
        }
        m.playSound();
        DiaperEffects.updateFullPenalty(player);
        boolean over = stage.equals("leak");
        Chat.warn(player, key + (over ? "leak" : stage.equals("full") ? "full" : "done"));
    }

    /** Puts one unit where it belongs and returns the stage for the chat message. */
    private String fill(Undergarment u, boolean pants) {
        String stage;
        if (u == null) {
            stage = pants ? "pants" : "naked";
            if (!player.worldObj.isRemote && canLeak(player)) {
                if (type == MetabolismType.Mess) {
                    // A messy accident without a diaper: 1 feces drops on the ground.
                    player.entityDropItem(
                        new net.minecraft.item.ItemStack(com.littlehorizons.mod.items.LHItems.FECES, 1),
                        0.0F);
                } else {
                    // A wet accident without a diaper: leaves a slippery urine puddle at the player's feet.
                    BlockUrinePuddle.tryPlace(player.worldObj, player);
                }
            }
        } else {
            boolean wet = type == MetabolismType.Wet;
            int max = wet ? u.getMaxLiquids() : u.getMaxSolids();
            int before = wet ? u.getLiquids() : u.getSolids();
            if (u.isUnlimited()) {
                // The Void Diaper swallows everything: never full, never leaks.
                int after = Undergarment.addCapped(before, 1, max);
                if (wet) {
                    u.setLiquids(after);
                } else {
                    u.setSolids(after);
                }
                stage = "void";
            } else if (before >= max) {
                stage = "leak"; // it was already full, so this one goes everywhere
                if (wet && !player.worldObj.isRemote && canLeak(player)) {
                    BlockUrinePuddle.tryPlace(player.worldObj, player);
                }
            } else {
                int after = before + 1;
                if (wet) {
                    u.setLiquids(after);
                } else {
                    u.setSolids(after);
                }
                double fraction = (double) after / max;
                if (after >= max) {
                    stage = "full";
                } else if (fraction <= 0.34) {
                    stage = "light";
                } else if (fraction <= 0.67) {
                    stage = "medium";
                } else {
                    stage = "heavy";
                }
            }
        }
        return stage;
    }
}
