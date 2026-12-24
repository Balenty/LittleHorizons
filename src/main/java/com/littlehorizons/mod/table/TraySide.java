package com.littlehorizons.mod.table;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import com.littlehorizons.mod.blocks.TileEntityHighChair;
import com.littlehorizons.mod.items.ItemBabyBottle;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemBabyFood;

/**
 * Which place on the tray of a High Chair a player looks at. The clickable box of the chair is a whole block, so its
 * hit
 * position says little about the tray; the line of sight is tested against the tray and the items on it instead.
 */
public final class TraySide {

    /** Center of place 0 and 1 across the chair, in blocks from its middle, as seen with the tray pointing to +Z. */
    private static final double[] PLACE_X = { -0.2D, 0.2D };
    private static final double TRAY_TOP = 19.6D / 16.0D;
    private static final double TRAY_MIDDLE = 4.6D / 16.0D;
    private static final double TRAY_HALF_DEPTH = 3.3D / 16.0D;
    private static final double BOTTLE_HEIGHT = 5.25D / 16.0D;
    /** Baby Bowl, old Baby Food and an empty Bowl. */
    private static final double BOWL_HEIGHT = 2.2D / 16.0D;
    private static final double REACH = 6.0D;

    private TraySide() {}

    /** Server side; x, y, z is the lower half of the chair. */
    static int lookedAt(TileEntityHighChair chair, int x, int y, int z, int facing, EntityPlayer player) {
        Vec3 look = player.getLookVec();
        double eyeX = player.posX - x - 0.5D;
        double eyeY = player.posY + player.getEyeHeight() - y;
        double eyeZ = player.posZ - z - 0.5D;
        Vec3 eye = toChair(eyeX, eyeY, eyeZ, facing);
        Vec3 dir = toChair(look.xCoord, look.yCoord, look.zCoord, facing);
        double[] heights = new double[PLACE_X.length];
        for (int i = 0; i < heights.length; i++) {
            if (chair.get(i) == null) continue;
            Item item = chair.get(i)
                .getItem();
            heights[i] = item instanceof ItemBabyBottle ? BOTTLE_HEIGHT
                : item instanceof ItemBabyBowl || item instanceof ItemBabyFood || item == Items.bowl ? BOWL_HEIGHT
                    : 1.0D / 16.0D;
        }
        return place(eye, dir, heights);
    }

    /** Turns a horizontal vector like the renderer does, backwards: afterwards the tray points to +Z. */
    static Vec3 toChair(double x, double y, double z, int facing) {
        switch (facing & 3) {
            case 1:
                return Vec3.createVectorHelper(z, y, -x);
            case 2:
                return Vec3.createVectorHelper(-x, y, -z);
            case 3:
                return Vec3.createVectorHelper(-z, y, x);
            default:
                return Vec3.createVectorHelper(x, y, z);
        }
    }

    /**
     * @param heights height of the item on each place, 0 = empty
     * @return the item in the line of sight, else the half of the tray, else the place closest to the line of sight
     */
    static int place(Vec3 eye, Vec3 dir, double[] heights) {
        Vec3 end = eye.addVector(dir.xCoord * REACH, dir.yCoord * REACH, dir.zCoord * REACH);
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < PLACE_X.length; i++) {
            if (heights[i] <= 0) continue;
            double half = heights[i] < BOTTLE_HEIGHT ? 0.14D : 0.075D;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                PLACE_X[i] - half,
                TRAY_TOP,
                TRAY_MIDDLE - half,
                PLACE_X[i] + half,
                TRAY_TOP + heights[i],
                TRAY_MIDDLE + half);
            MovingObjectPosition hit = box.calculateIntercept(eye, end);
            if (hit == null) continue;
            double distance = eye.squareDistanceTo(hit.hitVec);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        if (best >= 0) return best;

        if (dir.yCoord < 0 && eye.yCoord > TRAY_TOP) {
            double t = (TRAY_TOP - eye.yCoord) / dir.yCoord;
            double hitZ = eye.zCoord + dir.zCoord * t;
            if (t <= REACH && Math.abs(hitZ - TRAY_MIDDLE) <= TRAY_HALF_DEPTH) {
                return eye.xCoord + dir.xCoord * t < 0 ? 0 : 1;
            }
        }
        return distance(eye, dir, PLACE_X[0]) <= distance(eye, dir, PLACE_X[1]) ? 0 : 1;
    }

    /** Squared distance of a place from the line of sight. */
    private static double distance(Vec3 eye, Vec3 dir, double placeX) {
        double x = placeX - eye.xCoord;
        double y = TRAY_TOP - eye.yCoord;
        double z = TRAY_MIDDLE - eye.zCoord;
        double along = Math.max(0, x * dir.xCoord + y * dir.yCoord + z * dir.zCoord);
        x -= along * dir.xCoord;
        y -= along * dir.yCoord;
        z -= along * dir.zCoord;
        return x * x + y * y + z * z;
    }
}
