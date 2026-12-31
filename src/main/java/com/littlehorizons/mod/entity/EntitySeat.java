package com.littlehorizons.mod.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Invisible seat on a block (High Chair, Potty, Dunny). It exists only while somebody sits on it. */
public abstract class EntitySeat extends Entity {

    /** How far behind the middle of the block the player sits. */
    private final double seatBack;

    protected EntitySeat(World world, double seatBack) {
        super(world);
        setSize(0.1F, 0.1F);
        noClip = true;
        this.seatBack = seatBack;
    }

    protected final void place(int x, int y, int z, float yaw) {
        setLocationAndAngles(x + 0.5D, y, z + 0.5D, yaw, 0.0F);
    }

    /** The block this seat belongs to; without it the seat vanishes. */
    protected abstract Block seatBlock();

    /** Mounted offset that puts the bottom of a sitting player onto the seat. */
    @Override
    public abstract double getMountedYOffset();

    /** Server side, every tick while somebody sits here. */
    protected void onSitting(Entity rider) {}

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
        boolean present = worldObj.getBlock(blockX(), blockY(), blockZ()) == seatBlock();
        // A little patience for a player who logs in on the seat and is put on it afterwards.
        if (present && (riddenByEntity != null || ticksExisted < 20)) {
            if (riddenByEntity != null) onSitting(riddenByEntity);
            return;
        }
        if (riddenByEntity != null) riddenByEntity.mountEntity(null);
        setDead();
    }

    protected final int blockX() {
        return MathHelper.floor_double(posX);
    }

    protected final int blockY() {
        return MathHelper.floor_double(posY + 0.1D);
    }

    protected final int blockZ() {
        return MathHelper.floor_double(posZ);
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double yaw = Math.toRadians(rotationYaw);
        riddenByEntity.setPosition(
            posX + Math.sin(yaw) * seatBack,
            posY + getMountedYOffset() + riddenByEntity.getYOffset(),
            posZ - Math.cos(yaw) * seatBack);
        if (worldObj.isRemote && riddenByEntity instanceof EntityLivingBase) {
            // The body always faces forward, only the head turns.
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
