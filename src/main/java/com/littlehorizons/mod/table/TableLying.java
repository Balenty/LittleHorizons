package com.littlehorizons.mod.table;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.BlockChangingTable;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.network.MessageLying;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.undergarment.ToddlerLeash;

import cpw.mods.fml.common.network.NetworkRegistry;

/**
 * Server side bookkeeping of who lies on which changing table.
 *
 * Why not the vanilla bed: vanilla sleeping needs night time, wakes the player up again by day (and then sets the
 * spawn point), and can skip the night. So "lying" here is custom: the player is moved onto the table and held still
 * (speed modifier, no jumping), other players see a lying pose (rotated model, see ClientEvents), and sneaking gets
 * the player up again.
 */
public final class TableLying {

    public static final class State {

        public final int dimension;
        public final int x;
        public final int y;
        public final int z;
        public final int facing;
        public final int startTick;
        /** Centre of the whole table (middle between head and foot part), where the player lies. */
        public final double centerX;
        public final double centerZ;
        /** Tick (player.ticksExisted) when the self-change is done, 0 = no self-change running. */
        public int selfChangeEnd;
        /** Caretaker currently changing this lying player, or null. */
        public UUID helperId;
        /** Tick (player.ticksExisted) when the caretaker change is done, 0 = none running. */
        public int helperChangeEnd;
        /** Tick (player.ticksExisted) of the last broadcast to the clients. */
        int lastSync;

        State(int dimension, int x, int y, int z, int facing, int startTick, double centerX, double centerZ) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
            this.startTick = startTick;
            this.centerX = centerX;
            this.centerZ = centerZ;
        }
    }

    private static final Map<UUID, State> LYING = new HashMap<UUID, State>();
    private static final double RANGE = 64.0;
    /** How far (in blocks) the caretaker may stand from the middle of the table. */
    private static final double HELPER_RANGE = 1.5;
    private static final int SNEAK_GRACE_TICKS = 10;

    private TableLying() {}

    public static boolean isLying(EntityPlayer player) {
        return LYING.containsKey(player.getUniqueID());
    }

    /** The table the player lies on (position of the head part and facing), or null. */
    public static State getState(EntityPlayer player) {
        return LYING.get(player.getUniqueID());
    }

    public static boolean isHelperChanging(EntityPlayer player) {
        State s = LYING.get(player.getUniqueID());
        return s != null && s.helperChangeEnd > 0;
    }

    /** True if {@code helper} stands close enough to the table to start and continue changing {@code lying}. */
    public static boolean isHelperInRange(EntityPlayer lying, EntityPlayer helper) {
        State s = LYING.get(lying.getUniqueID());
        return s != null && inHelperRange(s, helper);
    }

    /**
     * Horizontal and vertical distance are checked separately: with the height of the table included in one distance,
     * someone standing right at the head or foot end would already be out of range.
     */
    private static boolean inHelperRange(State s, EntityPlayer helper) {
        double dx = helper.posX - s.centerX;
        double dz = helper.posZ - s.centerZ;
        double dy = helper.posY - (s.y + BlockChangingTable.TOP);
        return helper.dimension == s.dimension && dx * dx + dz * dz <= HELPER_RANGE * HELPER_RANGE
            && Math.abs(dy) <= HELPER_RANGE;
    }

    /** Starts a timed caretaker diaper change on the lying player (cancels any running self-change). */
    public static void startHelperChange(EntityPlayer lying, EntityPlayer helper, int seconds) {
        State s = LYING.get(lying.getUniqueID());
        if (s == null) return;
        s.selfChangeEnd = 0;
        s.helperId = helper.getUniqueID();
        s.helperChangeEnd = lying.ticksExisted + Math.max(1, seconds) * 20;
    }

    /** The player lying on the table at this position, or null. */
    public static EntityPlayer lyingOn(World world, int x, int y, int z) {
        for (Object o : world.playerEntities) {
            EntityPlayer player = (EntityPlayer) o;
            State s = LYING.get(player.getUniqueID());
            if (s != null && s.dimension == world.provider.dimensionId && s.x == x && s.y == y && s.z == z) {
                return player;
            }
        }
        return null;
    }

    public static void start(EntityPlayer player, World world, int x, int y, int z, int facing) {
        // x, y, z is the head part; the foot part is one block behind it, so the middle is half a block back.
        double centerX = x + 0.5 - 0.5 * BlockChangingTable.DX[facing & 3];
        double centerZ = z + 0.5 - 0.5 * BlockChangingTable.DZ[facing & 3];
        State state = new State(world.provider.dimensionId, x, y, z, facing, player.ticksExisted, centerX, centerZ);
        LYING.put(player.getUniqueID(), state);
        ToddlerLeash.onLyingDown(player);
        // Look towards the feet and a bit down, so the first person view shows the body and the diaper.
        float yaw = (float) Math
            .toDegrees(Math.atan2(BlockChangingTable.DX[facing & 3], -BlockChangingTable.DZ[facing & 3]));
        player.rotationYaw = yaw;
        player.prevRotationYaw = yaw;
        player.rotationYawHead = yaw;
        player.rotationPitch = 35F;
        player.prevRotationPitch = 35F;
        player.setPositionAndUpdate(centerX, y + BlockChangingTable.TOP, centerZ);
        DiaperEffects.setLying(player, true);
        broadcast(player, true, facing);

        boolean hasDiaper = TableChange.hasFreshDiaperSource(player);
        if (LHConfig.selfChangeSeconds > 0 && hasDiaper) {
            String problem = TableChange.selfChangeProblem(player);
            if (problem == null) {
                // Alone with a fresh diaper in the hand: change yourself, faster when Wet Wipes are on hand.
                int seconds = LHConfig.selfChangeSeconds;
                if (LHConfig.wipesSelfChangeSeconds > 0 && LHConfig.wipesSelfChangeSeconds < seconds
                    && TableChange.hasWipes(player)) {
                    seconds = LHConfig.wipesSelfChangeSeconds;
                }
                state.selfChangeEnd = player.ticksExisted + seconds * 20;
                int variant = 1 + player.getRNG()
                    .nextInt(2);
                Chat.flavor(player, "message.littlehorizons.table.self.start." + variant);
                return;
            }
            Chat.warn(player, problem);
            return;
        }
        int variant = 1 + player.getRNG()
            .nextInt(2);
        Chat.flavor(player, "message.littlehorizons.table.lie." + variant);
    }

    public static void stop(EntityPlayer player, boolean message) {
        State s = LYING.remove(player.getUniqueID());
        if (s == null) return;
        DiaperEffects.setLying(player, false);
        broadcast(player, false, s.facing);
        if (message && player.isEntityAlive()) {
            Chat.flavor(player, "message.littlehorizons.table.up");
        }
    }

    /** Logout, respawn, dimension change: forget silently. */
    public static void forget(EntityPlayer player) {
        State s = LYING.remove(player.getUniqueID());
        DiaperEffects.setLying(player, false);
        if (s != null) broadcast(player, false, s.facing);
    }

    /** The server has stopped. */
    public static void clear() {
        LYING.clear();
    }

    /** Server side, every tick for every player. */
    public static void tick(EntityPlayer player) {
        State s = LYING.get(player.getUniqueID());
        if (s == null) return;
        World world = player.worldObj;
        boolean tableGone = world.provider.dimensionId != s.dimension
            || world.getBlock(s.x, s.y, s.z) != LHBlocks.CHANGING_TABLE;
        boolean wantsUp = player.isSneaking() && player.ticksExisted - s.startTick > SNEAK_GRACE_TICKS;
        boolean tooFar = player.getDistanceSq(s.centerX, s.y + BlockChangingTable.TOP, s.centerZ) > 4.0;
        if (!player.isEntityAlive() || player.isRiding() || tableGone || wantsUp || tooFar) {
            stop(player, true);
            return;
        }
        if (s.helperChangeEnd > 0) {
            EntityPlayer helper = s.helperId != null ? world.func_152378_a(s.helperId) : null;
            boolean helperValid = helper != null && helper.isEntityAlive() && inHelperRange(s, helper);
            if (!helperValid) {
                s.helperId = null;
                s.helperChangeEnd = 0;
                Chat.warn(player, "message.littlehorizons.table.helper.cancel");
                if (helper != null && helper.isEntityAlive()) {
                    Chat.warn(helper, "message.littlehorizons.table.helper.cancel");
                }
            } else {
                if (player.getRNG()
                    .nextInt(15) == 0) {
                    float pitch = 0.9F + player.getRNG()
                        .nextFloat() * 0.2F;
                    world.playSoundAtEntity(player, LHSounds.CRINKLE, 1.2F, pitch);
                }
                if (player.ticksExisted >= s.helperChangeEnd) {
                    s.helperId = null;
                    s.helperChangeEnd = 0;
                    TableChange.finishHelperChange(player, helper);
                    return;
                }
            }
        }
        if (s.selfChangeEnd > 0) {
            // "I am changing myself": crinkling from time to time while the clock runs
            if (player.getRNG()
                .nextInt(15) == 0) {
                float pitch = 0.9F + player.getRNG()
                    .nextFloat() * 0.2F;
                world.playSoundAtEntity(player, LHSounds.CRINKLE, 1.2F, pitch);
            }
            if (player.ticksExisted >= s.selfChangeEnd) {
                s.selfChangeEnd = 0;
                TableChange.selfChange(player);
                return;
            }
        }
        // Keeps late joiners in sync. Not ticksExisted % 20: this runs once per movement packet, not once per tick.
        if (player.ticksExisted - s.lastSync >= 20 || player.ticksExisted < s.lastSync) {
            s.lastSync = player.ticksExisted;
            broadcast(player, true, s.facing);
        }
    }

    private static void broadcast(EntityPlayer player, boolean lying, int facing) {
        NetworkHandler.CHANNEL.sendToAllAround(
            new MessageLying(player.getEntityId(), lying, facing),
            new NetworkRegistry.TargetPoint(
                player.worldObj.provider.dimensionId,
                player.posX,
                player.posY,
                player.posZ,
                RANGE));
    }
}
