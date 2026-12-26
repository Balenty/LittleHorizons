package com.littlehorizons.mod.entity;

import java.lang.reflect.Field;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Ride-On Car: a toddler's plastic push car in 16 colors that is ridden like a horse. W drives towards the look
 * direction, A/D curve to the side, S rolls back slowly, jump honks, sneak gets off. Climbs full blocks and floats.
 * Like horses and boats it is simulated on the server; clients only interpolate.
 */
public class EntityRideOnCar extends Entity {

    public static final int DEFAULT_COLOR = 14; // red

    private static final int DW_COLOR = 17;
    private static final double SEAT_BACK = 0.12D;
    private static final double SEAT_HEIGHT = 0.33D;
    private static final float TURN_PER_TICK = 14.0F;

    /** EntityLivingBase.isJumping is protected; looked up once. */
    private static Field jumpingField;

    /** Signed driving speed in blocks per tick (server). */
    private double speed;
    private int hornCooldown;
    /** Blocks driven that are not yet added to the player's counter (server). */
    private double driven;

    // Client: position interpolation and animation.
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYaw;
    /** Yaw of the last tick, see {@link #onUpdate()}. */
    public float prevCarYaw;
    public float wheelAngle;
    public float prevWheelAngle;
    public float steer;
    public float prevSteer;

    public EntityRideOnCar(World world) {
        super(world);
        setSize(0.8F, 0.6F);
        stepHeight = 1.0F;
        preventEntitySpawning = true;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(DW_COLOR, Byte.valueOf((byte) DEFAULT_COLOR));
    }

    public int getColor() {
        return dataWatcher.getWatchableObjectByte(DW_COLOR) & 15;
    }

    public void setColor(int color) {
        dataWatcher.updateObject(DW_COLOR, Byte.valueOf((byte) (color & 15)));
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        if (tag.hasKey("Color")) setColor(tag.getByte("Color"));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setByte("Color", (byte) getColor());
    }

    // ---- movement ----------------------------------------------------------------------------------------------

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        prevCarYaw = rotationYaw;
        if (worldObj.isRemote) {
            interpolate();
            animate();
        } else {
            drive();
        }
        // Entity.updateRidden turns the rider's view by (rotationYaw - prevRotationYaw). The car follows the view, so
        // that would make it spin forever. Rendering uses prevCarYaw instead.
        prevRotationYaw = rotationYaw;
    }

    private void drive() {
        float forward = 0.0F;
        if (riddenByEntity instanceof EntityLivingBase) {
            EntityLivingBase rider = (EntityLivingBase) riddenByEntity;
            forward = rider.moveForward;
            if (Math.abs(speed) > 0.01D || forward != 0.0F) {
                float strafe = MathHelper.clamp_float(rider.moveStrafing, -1.0F, 1.0F);
                float target = rider.rotationYaw - strafe * 40.0F;
                float turn = MathHelper.wrapAngleTo180_float(target - rotationYaw);
                rotationYaw += MathHelper.clamp_float(turn, -TURN_PER_TICK, TURN_PER_TICK);
            }
            honk(rider);
        }

        double max = LHConfig.rideOnCarSpeed / 20.0D;
        if (isInWater()) max *= 0.35D;
        double target = forward > 0.01F ? max : forward < -0.01F ? -max * 0.35D : 0.0D;
        speed += MathHelper.clamp_double(target - speed, -0.03D, 0.02D);

        if (riddenByEntity != null || Math.abs(speed) > 0.01D) {
            double yaw = Math.toRadians(rotationYaw);
            motionX = -Math.sin(yaw) * speed;
            motionZ = Math.cos(yaw) * speed;
        } else {
            // Empty car: only pushed around, stops quickly.
            speed = 0.0D;
            motionX *= 0.7D;
            motionZ *= 0.7D;
        }
        if (isInWater()) {
            motionY = Math.min(motionY + 0.04D, 0.12D);
        } else {
            motionY = (motionY - 0.08D) * 0.98D;
        }
        double fromX = posX;
        double fromZ = posZ;
        moveEntity(motionX, motionY, motionZ);
        if (riddenByEntity instanceof EntityPlayer) {
            driven += Math.hypot(posX - fromX, posZ - fromZ);
            if (driven >= 10.0D) {
                driven -= 10.0D;
                Progress.drove((EntityPlayer) riddenByEntity, 10);
            }
        }
        if (isCollidedHorizontally) speed *= 0.4D;
        setRotation(rotationYaw, 0.0F);
    }

    private void honk(EntityLivingBase rider) {
        if (hornCooldown > 0) {
            hornCooldown--;
            if (hornCooldown == 12) playHorn(1.25F);
            return;
        }
        if (isJumping(rider)) {
            hornCooldown = 16;
            playHorn(1.0F);
            if (rider instanceof EntityPlayer) Progress.grant((EntityPlayer) rider, LHAchievement.BEEP_BEEP);
        }
    }

    private static boolean isJumping(EntityLivingBase rider) {
        try {
            if (jumpingField == null) {
                jumpingField = ReflectionHelper.findField(EntityLivingBase.class, "isJumping", "field_70703_bu");
            }
            return jumpingField.getBoolean(rider);
        } catch (Exception e) {
            return false;
        }
    }

    private void playHorn(float pitch) {
        worldObj.playSoundAtEntity(this, "note.pling", 1.0F, pitch);
    }

    private void interpolate() {
        if (lerpSteps <= 0) return;
        double x = posX + (lerpX - posX) / lerpSteps;
        double y = posY + (lerpY - posY) / lerpSteps;
        double z = posZ + (lerpZ - posZ) / lerpSteps;
        rotationYaw += (float) (MathHelper.wrapAngleTo180_double(lerpYaw - rotationYaw) / lerpSteps);
        lerpSteps--;
        setPosition(x, y, z);
    }

    private void animate() {
        double yaw = Math.toRadians(rotationYaw);
        double rolled = -Math.sin(yaw) * (posX - prevPosX) + Math.cos(yaw) * (posZ - prevPosZ);
        prevWheelAngle = wheelAngle;
        wheelAngle += (float) Math.toDegrees(rolled / 0.13D);
        prevSteer = steer;
        float wanted = MathHelper.wrapAngleTo180_float(rotationYaw - prevCarYaw) * 6.0F;
        steer += (MathHelper.clamp_float(wanted, -35.0F, 35.0F) - steer) * 0.35F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = steps;
    }

    // ---- rider -------------------------------------------------------------------------------------------------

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
            // Sit straight on the car; the head may only turn as far as a neck allows.
            EntityLivingBase rider = (EntityLivingBase) riddenByEntity;
            rider.prevRenderYawOffset = bodyYaw(prevCarYaw, rider.prevRotationYawHead);
            rider.renderYawOffset = bodyYaw(rotationYaw, rider.rotationYawHead);
        }
    }

    private static float bodyYaw(float carYaw, float headYaw) {
        return headYaw + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(carYaw - headYaw), -75.0F, 75.0F);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        if (player instanceof FakePlayer || com.littlehorizons.mod.table.TableLying.isLying(player)) return false;
        if (riddenByEntity != null) return true;
        if (worldObj.isRemote) return true;
        if (player.isSneaking()) {
            pickUp(player);
        } else {
            player.mountEntity(this);
            playHorn(1.0F);
            hornCooldown = 16;
            Progress.grant(player, LHAchievement.BEEP_BEEP);
            Undergarment worn = Undergarment.worn(player);
            if (worn != null) worldObj.playSoundAtEntity(player, LHSounds.CRINKLE, 0.6F, 1.0F);
        }
        return true;
    }

    // ---- picking up --------------------------------------------------------------------------------------------

    public ItemStack toStack() {
        return new ItemStack(LHItems.RIDE_ON_CAR, 1, getColor());
    }

    private void pickUp(EntityPlayer player) {
        if (isDead) return;
        ItemStack stack = toStack();
        setDead();
        worldObj.playSoundAtEntity(player, "random.pop", 0.4F, 1.2F);
        // In Creative a full inventory would swallow the item, so check for a free slot first.
        if (player.inventory.getFirstEmptyStack() < 0 || !player.inventory.addItemStackToInventory(stack)) {
            player.dropPlayerItemWithRandomChoice(stack, false);
        }
        player.inventoryContainer.detectAndSendChanges();
    }

    /** One hit by a player packs the car up again. Everything else does not hurt it. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || isDead || !(source.getSourceOfDamage() instanceof EntityPlayer)) return false;
        if (riddenByEntity != null) return false;
        EntityPlayer player = (EntityPlayer) source.getSourceOfDamage();
        if (!player.capabilities.isCreativeMode) entityDropItem(toStack(), 0.1F);
        setDead();
        return true;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return toStack();
    }

    // ---- collision ---------------------------------------------------------------------------------------------

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public boolean canBePushed() {
        return riddenByEntity == null;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return null;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }
}
