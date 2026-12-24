package com.littlehorizons.mod.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.blocks.BlockCrib;

/**
 * Fixes {@link ForgeHooksClient#orientBedCamera} when client {@code entity.posY} sits above the bed block (e.g.
 * {@code bedY + 2.36} due to eye-height offset), by looking up the bed via {@link EntityPlayer#playerLocation} first.
 * Regular beds always orient toward the foot end; {@link BlockCrib} additionally nudges onto the pillow and tilts
 * upward toward the ceiling / {@code Baby Mobile}.
 */
@Mixin(value = ForgeHooksClient.class, remap = false)
public abstract class MixinForgeHooksClient {

    @Inject(method = "orientBedCamera", at = @At("HEAD"), cancellable = true, remap = false)
    private static void littlehorizons$orientBedCamera(Minecraft mc, EntityLivingBase entity, CallbackInfo ci) {
        if (mc == null || mc.theWorld == null || entity == null) return;
        int bx = 0;
        int by = 0;
        int bz = 0;
        Block bed = null;

        if (entity instanceof EntityPlayer) {
            ChunkCoordinates loc = ((EntityPlayer) entity).playerLocation;
            if (loc != null) {
                Block b = mc.theWorld.getBlock(loc.posX, loc.posY, loc.posZ);
                if (b != null && b.isBed(mc.theWorld, loc.posX, loc.posY, loc.posZ, entity)) {
                    bx = loc.posX;
                    by = loc.posY;
                    bz = loc.posZ;
                    bed = b;
                }
            }
        }
        if (bed == null) {
            int x = MathHelper.floor_double(entity.posX);
            int y = MathHelper.floor_double(entity.posY);
            int z = MathHelper.floor_double(entity.posZ);
            for (int dy = 0; dy >= -2; dy--) {
                Block b = mc.theWorld.getBlock(x, y + dy, z);
                if (b != null && b.isBed(mc.theWorld, x, y + dy, z, entity)) {
                    bx = x;
                    by = y + dy;
                    bz = z;
                    bed = b;
                    break;
                }
            }
        }
        if (bed == null) return;

        int dir = bed.getBedDirection(mc.theWorld, bx, by, bz) & 3;
        if (bed instanceof BlockCrib) {
            // Exact deterministic world eye position over the crib pillow (by + 0.465, +0.30 toward head, -75° pitch).
            // Cancels entity.posY and yOffset/f1 directly so mod/client height offsets cannot shift it.
            double headDx = BlockBed.field_149981_a[dir][0];
            double headDz = BlockBed.field_149981_a[dir][1];
            double targetX = bx + 0.5D + 0.3D * headDx;
            double targetY = by + 0.465D;
            double targetZ = bz + 0.5D + 0.3D * headDz;
            float f1 = (entity.yOffset - 1.62F) + 1.0F;

            GL11.glTranslatef(0.0F, -0.3F, 0.0F);
            GL11.glRotatef(-75.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef((float) (dir * 90), 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(
                (float) (entity.posX - targetX),
                (float) (entity.posY - targetY) - f1,
                (float) (entity.posZ - targetZ));
            ci.cancel();
            return;
        }
        GL11.glRotatef((float) (dir * 90), 0.0F, 1.0F, 0.0F);
        ci.cancel();
    }
}
