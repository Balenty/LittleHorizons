package com.littlehorizons.mod.effects;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;

/**
 * A play area: connected Playmats that contain at least one full 3x3 square. Mats with decoration on them count, too.
 * On it the control does not decay; with Toy Blocks and a Plushie on the mats it slowly comes back.
 */
public final class PlayArea {

    public static final int NONE = 0;
    public static final int MATS = 1;
    public static final int WITH_TOYS = 2;

    /** The control comes back up to this share of the maximum, from zero in {@link #RECOVERY_SECONDS}. */
    public static final double RECOVERY_LIMIT = 0.5D;
    public static final double RECOVERY_SECONDS = 600.0D;

    /** Only the 9x9 blocks around the player are searched. */
    private static final int REACH = 4;
    private static final int SIZE = 2 * REACH + 1;
    /** Leaving for a shorter time does not repeat the message. */
    private static final int MESSAGE_PAUSE_TICKS = 60 * 20;

    private static final class Visit {

        int level;
        long lastSeen;
    }

    private static final Map<EntityPlayer, Visit> VISITS = new WeakHashMap<EntityPlayer, Visit>();

    private PlayArea() {}

    /** Server side, once per second: what the player stands on. Tells the player when a play area begins. */
    public static int update(EntityPlayer player) {
        int level = find(player);
        if (level == NONE) return NONE;
        long now = player.worldObj.getTotalWorldTime();
        Visit visit = VISITS.get(player);
        if (visit == null || Math.abs(now - visit.lastSeen) > MESSAGE_PAUSE_TICKS) {
            visit = new Visit();
            VISITS.put(player, visit);
        }
        if (level > visit.level) {
            visit.level = level;
            Chat.flavor(player, "message.littlehorizons.play_area." + (level == WITH_TOYS ? "toys" : "mats"));
        }
        visit.lastSeen = now;
        return level;
    }

    private static int find(EntityPlayer player) {
        World world = player.worldObj;
        int px = MathHelper.floor_double(player.posX);
        int pz = MathHelper.floor_double(player.posZ);
        int y = MathHelper.floor_double(player.boundingBox.minY + 0.01D);
        if (!MatDecor.isMat(world, px, y, pz)) {
            y--; // jumping, or standing on the Toy Blocks
            if (!MatDecor.isMat(world, px, y, pz)) return NONE;
        }
        boolean[][] mats = new boolean[SIZE][SIZE];
        spread(world, px - REACH, y, pz - REACH, REACH, REACH, mats);
        if (!hasSquare(mats)) return NONE;
        boolean blocks = false;
        boolean plushie = false;
        for (int i = 0; i < SIZE; i++) {
            for (int k = 0; k < SIZE; k++) {
                if (!mats[i][k]) continue;
                Block block = world.getBlock(px - REACH + i, y, pz - REACH + k);
                blocks |= block == LHBlocks.TOY_BLOCKS;
                plushie |= block == LHBlocks.PLUSHIE;
            }
        }
        return blocks && plushie ? WITH_TOYS : MATS;
    }

    private static void spread(World world, int x0, int y, int z0, int i, int k, boolean[][] mats) {
        if (i < 0 || k < 0 || i >= SIZE || k >= SIZE || mats[i][k]) return;
        if (!world.blockExists(x0 + i, y, z0 + k) || !MatDecor.isMat(world, x0 + i, y, z0 + k)) return;
        mats[i][k] = true;
        spread(world, x0, y, z0, i + 1, k, mats);
        spread(world, x0, y, z0, i - 1, k, mats);
        spread(world, x0, y, z0, i, k + 1, mats);
        spread(world, x0, y, z0, i, k - 1, mats);
    }

    private static boolean hasSquare(boolean[][] mats) {
        for (int i = 1; i < SIZE - 1; i++) {
            for (int k = 1; k < SIZE - 1; k++) {
                boolean full = true;
                for (int n = 0; n < 9 && full; n++) full = mats[i - 1 + n / 3][k - 1 + n % 3];
                if (full) return true;
            }
        }
        return false;
    }
}
