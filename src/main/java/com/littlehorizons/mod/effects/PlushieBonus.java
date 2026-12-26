package com.littlehorizons.mod.effects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.blocks.BlockPlushie;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityPlushie;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.progress.Progress;

/**
 * Sleeping through the night in a Crib with a Plushie close by gives a buff that depends on the animal. Only one
 * Plushie counts: the one the player cuddled last if it is in range, else the nearest one.
 */
public final class PlushieBonus {

    /** How far (in blocks, each direction) a Plushie may be from either half of the Crib. */
    private static final int RANGE = 2;
    private static final String TAG_CUDDLED = "littlehorizons.cuddledPlushie";
    /** Minutes per animal, in the order of {@link BlockPlushie#VARIANTS}. */
    private static final int[] MINUTES = { 10, 5, 5, 10, 10 };

    private PlushieBonus() {}

    public static Potion potion(int variant) {
        switch (variant) {
            case 1:
                return Potion.damageBoost; // Wolf
            case 2:
                return Potion.resistance; // Husky
            case 3:
                return Potion.jump; // Tiger
            case 4:
                return Potion.nightVision; // Cat
            default:
                return Potion.field_76434_w; // Teddy: Health Boost
        }
    }

    public static int minutes(int variant) {
        return MINUTES[variant];
    }

    /** Server side: this Plushie is the favorite until another one is cuddled. */
    public static void rememberCuddle(EntityPlayer player, int x, int y, int z) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("pos", new int[] { x, y, z, player.worldObj.provider.dimensionId });
        player.getEntityData()
            .setTag(TAG_CUDDLED, tag);
    }

    /** Server side, on waking up. {@code crib} holds {x, y, z} of both Crib halves. */
    public static void apply(EntityPlayer player, int[][] crib) {
        int variant = find(player, crib);
        if (variant < 0) return;
        Potion potion = potion(variant);
        // Half as long again with a Bonnet; counted in half minutes
        int halves = minutes(variant) * (BaublesIntegration.getWornMeta(player, LHItems.BONNET) >= 0 ? 3 : 2);
        player.addPotionEffect(new PotionEffect(potion.id, halves * 30 * 20, 0));
        player.worldObj.playSoundAtEntity(player, "step.cloth", 0.7F, 1.35F);
        Chat.flavor(
            player,
            "message.littlehorizons.plushie.sleep",
            new ChatComponentTranslation("plushie.littlehorizons." + BlockPlushie.VARIANTS[variant]),
            new ChatComponentTranslation(potion.getName()),
            halves / 2 + (halves % 2 == 0 ? "" : ".5"));
        Progress.plushieBonus(player, variant);
    }

    private static int find(EntityPlayer player, int[][] crib) {
        World world = player.worldObj;
        int[] cuddled = player.getEntityData()
            .getCompoundTag(TAG_CUDDLED)
            .getIntArray("pos");
        int nearest = -1;
        int best = Integer.MAX_VALUE;
        for (int[] half : crib) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                for (int dy = -RANGE; dy <= RANGE; dy++) {
                    for (int dz = -RANGE; dz <= RANGE; dz++) {
                        int x = half[0] + dx;
                        int y = half[1] + dy;
                        int z = half[2] + dz;
                        if (world.getBlock(x, y, z) != LHBlocks.PLUSHIE) continue;
                        TileEntity te = world.getTileEntity(x, y, z);
                        if (!(te instanceof TileEntityPlushie)) continue;
                        int variant = ((TileEntityPlushie) te).variant % BlockPlushie.VARIANTS.length;
                        if (cuddled.length == 4 && cuddled[0] == x
                            && cuddled[1] == y
                            && cuddled[2] == z
                            && cuddled[3] == world.provider.dimensionId) return variant;
                        int distance = dx * dx + dy * dy + dz * dz;
                        if (distance < best) {
                            best = distance;
                            nearest = variant;
                        }
                    }
                }
            }
        }
        return nearest;
    }
}
