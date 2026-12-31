package com.littlehorizons.mod.effects;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.metabolism.MetabolismState;
import com.littlehorizons.mod.metabolism.MetabolismType;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * A worn diaper soaks up water while the player stands in it up to the hip or swims. The diaper remembers which part of
 * its Wetness is water, see {@link Undergarment#getWater}. It never leaks; Plastic Pants keep the water out. The Void
 * Diaper swallows whole source blocks instead.
 */
public final class BathWater {

    /** Above the feet; a full block of water just reaches it. */
    private static final double HIP = 0.8D;
    /** The first unit comes a little earlier, so that the player sees what happens. */
    private static final int FIRST_SECONDS = 3;

    /** Seconds until the next unit for everybody who is in the water; only a mark for the Void Diaper. */
    private static final Map<EntityPlayer, Integer> COUNTDOWN = new WeakHashMap<EntityPlayer, Integer>();

    private BathWater() {}

    /** Server side, once per second. */
    public static void update(EntityPlayer player) {
        if (!player.isEntityAlive() || player.isRiding() || !isHipDeep(player)) {
            COUNTDOWN.remove(player);
            return;
        }
        Undergarment u = Undergarment.worn(player);
        if (u == null || u.isWetFull()
            || !MetabolismState.load(player, MetabolismType.Wet).enabled
            || BaublesIntegration.isWearingPlasticPants(player)) return;
        if (u.isUnlimited()) {
            if (LHConfig.voidDiaperDrinksWater) drinkBlock(player, u);
        } else if (LHConfig.bathSoaking) {
            soak(player, u);
        }
    }

    private static void soak(EntityPlayer player, Undergarment u) {
        Integer left = COUNTDOWN.get(player);
        boolean first = left == null;
        int next = (first ? Math.min(FIRST_SECONDS, LHConfig.bathSoakSeconds) : left) - 1;
        if (first) Chat.warn(player, "message.littlehorizons.bath.start");
        if (next <= 0) {
            u.addWater(1);
            next = LHConfig.bathSoakSeconds;
            if (u.isWetFull()) {
                DiaperEffects.updateFullPenalty(player);
                Chat.warn(player, "message.littlehorizons.bath.full");
            }
        }
        COUNTDOWN.put(player, next);
    }

    // ---- Void Diaper -----------------------------------------------------------------------------------------

    /** Swallows one source block of water at the body, or else right next to it. */
    private static void drinkBlock(EntityPlayer player, Undergarment u) {
        int units = LHConfig.voidDiaperWetPerWaterBlock;
        if (player instanceof FakePlayer || !player.capabilities.allowEdit
            || u.getLiquids() > u.getMaxLiquids() - units) return;
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY + 0.01D);
        int z = MathHelper.floor_double(player.posZ);
        boolean done = false;
        for (int dy = 0; dy <= 1 && !done; dy++) {
            done = drink(player, x, y + dy, z);
        }
        for (int dy = -1; dy <= 2 && !done; dy++) {
            for (int dx = -1; dx <= 1 && !done; dx++) {
                for (int dz = -1; dz <= 1 && !done; dz++) {
                    done = drink(player, x + dx, y + dy, z + dz);
                }
            }
        }
        if (!done) return;
        u.addWater(units);
        player.worldObj.playSoundAtEntity(player, "game.player.swim.splash", 0.3F, 0.8F);
        if (COUNTDOWN.put(player, 0) == null) Chat.warn(player, "message.littlehorizons.bath.void");
    }

    /** Removes the block if it is a source block of vanilla water and the player may break it. */
    private static boolean drink(EntityPlayer player, int x, int y, int z) {
        World world = player.worldObj;
        if (y < 0 || !world.blockExists(x, y, z)) return false;
        Block block = world.getBlock(x, y, z);
        if (block != Blocks.water && block != Blocks.flowing_water || world.getBlockMetadata(x, y, z) != 0)
            return false;
        if (!world.canMineBlock(player, x, y, z)
            || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x, y, z, world, block, 0, player))) return false;
        return world.setBlockToAir(x, y, z);
    }

    private static boolean isHipDeep(EntityPlayer player) {
        World world = player.worldObj;
        double hip = player.boundingBox.minY + HIP;
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(hip);
        int z = MathHelper.floor_double(player.posZ);
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial() != Material.water) return false;
        if (!(block instanceof BlockLiquid) || world.getBlock(x, y + 1, z)
            .getMaterial() == Material.water) return true;
        return hip < y + 1 - BlockLiquid.getLiquidHeightPercent(world.getBlockMetadata(x, y, z));
    }
}
