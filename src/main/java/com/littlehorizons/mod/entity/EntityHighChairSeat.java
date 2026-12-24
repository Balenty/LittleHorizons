package com.littlehorizons.mod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.LHBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Invisible seat in a High Chair. It exists only while somebody sits on it. */
public class EntityHighChairSeat extends Entity {

    /** Mounted offset that puts the bottom of a sitting player onto the cushion. */
    private static final double SEAT_HEIGHT = 0.73D;
    private static final double SEAT_BACK = 0.08D;

    public EntityHighChairSeat(World world) {
        super(world);
        setSize(0.1F, 0.1F);
        noClip = true;
    }

    public EntityHighChairSeat(World world, int x, int y, int z, int facing) {
        this(world);
        setLocationAndAngles(x + 0.5D, y, z + 0.5D, BlockHighChair.yawOf(facing), 0.0F);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        prevRotationYaw = rotationYaw;
        ticksExisted++;
        if (worldObj.isRemote) return;
        if (riddenByEntity != null && riddenByEntity.isDead) riddenByEntity = null;
        boolean chair = worldObj.getBlock(blockX(), blockY(), blockZ()) == LHBlocks.HIGH_CHAIR;
        // A little patience for a player who logs in on the chair and is put on the seat afterwards.
        if (chair && (riddenByEntity != null || ticksExisted < 20)) return;
        if (riddenByEntity != null) riddenByEntity.mountEntity(null);
        setDead();
    }

    private int blockX() {
        return MathHelper.floor_double(posX);
    }

    private int blockY() {
        return MathHelper.floor_double(posY + 0.1D);
    }

    private int blockZ() {
        return MathHelper.floor_double(posZ);
    }

    @Override
    public double getMountedYOffset() {
        return SEAT_HEIGHT;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double yaw = Math.toRadians(rotationYaw);
        riddenByEntity.setPosition(
            posX + Math.sin(yaw) * SEAT_BACK,
            posY + getMountedYOffset() + riddenByEntity.getYOffset(),
            posZ - Math.cos(yaw) * SEAT_BACK);
        if (worldObj.isRemote && riddenByEntity instanceof EntityLivingBase) {
            // The body always faces the tray, only the head turns.
            EntityLivingBase rider = (EntityLivingBase) riddenByEntity;
            rider.prevRenderYawOffset = bodyYaw(rider.prevRotationYawHead);
            rider.renderYawOffset = bodyYaw(rider.rotationYawHead);
        }
    }

    private float bodyYaw(float headYaw) {
        return headYaw + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(rotationYaw - headYaw), -75.0F, 75.0F);
    }

    /** Never moves; the position packets of the tracker are rounded and would let the player jitter. */
    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {}

    /** Not stored with the chunk, only together with a player who logs out on it. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }
}
