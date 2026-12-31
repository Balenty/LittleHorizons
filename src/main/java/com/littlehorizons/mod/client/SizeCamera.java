package com.littlehorizons.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

import com.littlehorizons.mod.network.LyingClient;
import com.littlehorizons.mod.network.SizeClient;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Potion of Shrinking / Growth in first person: the camera is a little lower or higher. Like for the lying view, the
 * client player is moved for the duration of one frame, so camera, overlays and crosshair fit together. The server
 * knows nothing of it.
 */
@SideOnly(Side.CLIENT)
public final class SizeCamera {

    /** Blocks per change of the scale: -0.35 at 75 %, +0.2 at 125 %. */
    private static final double DOWN = 1.4D;
    private static final double UP = 0.8D;
    /** The camera keeps this distance to blocks, a bit more than what is cut off in front of it. */
    private static final double MARGIN = 0.1D;

    /** How far the player is moved right now. */
    private static double applied;

    private SizeCamera() {}

    /** Moves the player if that is not done yet. True if {@link #pop} has to follow. */
    public static boolean push(float partialTicks) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (applied != 0D || player == null) return false;
        double shift = shiftOf(player, partialTicks);
        if (shift == 0D) return false;
        move(player, shift);
        applied = shift;
        return true;
    }

    public static void pop() {
        if (applied == 0D) return;
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player != null) move(player, -applied);
        applied = 0D;
    }

    private static void move(EntityPlayer player, double dy) {
        player.posY += dy;
        player.lastTickPosY += dy;
        player.prevPosY += dy;
    }

    private static double shiftOf(EntityPlayer player, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        float size = SizeClient.scaleOf(player.getEntityId());
        if (size == 1F || mc.theWorld == null
            || mc.gameSettings.thirdPersonView != 0
            || mc.renderViewEntity != player
            || player.isPlayerSleeping()
            || LyingClient.facingOf(player.getEntityId()) >= 0) return 0D;
        double wanted = (size - 1F) * (size < 1F ? DOWN : UP);
        double x = player.prevPosX + (player.posX - player.prevPosX) * partialTicks;
        double eye = player.prevPosY + (player.posY - player.prevPosY) * partialTicks; // posY is at the eyes here
        double z = player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks;
        AxisAlignedBB way = AxisAlignedBB.getBoundingBox(
            x - MARGIN,
            eye + Math.min(0D, wanted - MARGIN),
            z - MARGIN,
            x + MARGIN,
            eye + Math.max(0D, wanted + MARGIN),
            z + MARGIN);
        // Never into a block: stop in front of the first one on the way.
        double free = Math.abs(wanted);
        for (AxisAlignedBB box : mc.theWorld.func_147461_a(way)) {
            free = Math.min(free, (wanted > 0D ? box.minY - eye : eye - box.maxY) - MARGIN);
        }
        return Math.max(0D, free) * Math.signum(wanted);
    }
}
