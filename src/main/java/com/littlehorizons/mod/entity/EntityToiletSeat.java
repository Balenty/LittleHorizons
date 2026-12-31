package com.littlehorizons.mod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.table.TableLying;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * Seat on a Potty or Dunny. Whoever stays on it long enough has used it, once per sitting. Until then the worn diaper
 * is not drawn. That is only for the eyes: the item stays where it is. The clients see it from the ridden seat and its
 * flag, so it ends by itself when the player gets up, dies or logs out, or when the block is gone.
 */
public abstract class EntityToiletSeat extends EntitySeat {

    /** How long a player has to stay seated. */
    public static final int USE_SECONDS = 5;

    private static final int BUSY = 20;

    /** Language key part of the block: message.littlehorizons.(key).sit and .occupied. */
    private final String key;
    private int sittingTicks;
    /** Whose diaper is off at the moment, or null. */
    private EntityPlayer undressed;

    protected EntityToiletSeat(World world, double seatBack, String key) {
        super(world, seatBack);
        this.key = key;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(BUSY, (byte) 0);
    }

    private void setBusy(boolean busy) {
        dataWatcher.updateObject(BUSY, (byte) (busy ? 1 : 0));
    }

    /** Both sides: true while this entity sits on a Potty or Dunny and is not done yet. */
    public static boolean hidesDiaper(Entity entity) {
        return entity != null && entity.ridingEntity instanceof EntityToiletSeat
            && entity.ridingEntity.getDataWatcher()
                .getWatchableObjectByte(BUSY) != 0;
    }

    /** Server side: the player has stayed long enough. */
    protected abstract void use(EntityPlayer player);

    // ---- sitting down ----------------------------------------------------------------------------------------

    /** Server side: true if the player may not or cannot sit down here; says why where that helps. */
    public static boolean refuses(World world, int x, int y, int z, EntityPlayer player, String key) {
        if (player instanceof FakePlayer || player.isRiding() || player.isSneaking() || TableLying.isLying(player))
            return true;
        if (LockedPants.isLocked(player)) {
            Chat.warn(player, "message.littlehorizons.toilet.locked");
            return true;
        }
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
        for (Object o : world.getEntitiesWithinAABB(EntityToiletSeat.class, box)) {
            EntityToiletSeat seat = (EntityToiletSeat) o;
            if (!seat.isDead && seat.riddenByEntity != null) {
                Chat.warn(player, "message.littlehorizons." + key + ".occupied");
                return true;
            }
        }
        return false;
    }

    /** Server side: puts the player on this new seat. */
    public void seat(EntityPlayer player, int facing) {
        if (!worldObj.spawnEntityInWorld(this)) return;
        player.rotationYaw = BlockHighChair.yawOf(facing); // sent to the client by mountEntity
        player.mountEntity(this);
        Chat.flavor(player, "message.littlehorizons." + key + ".sit", USE_SECONDS);
    }

    // ---- while sitting ---------------------------------------------------------------------------------------

    @Override
    protected void onSitting(Entity rider) {
        if (sittingTicks >= USE_SECONDS * 20 || !(rider instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) rider;
        if (LockedPants.isLocked(player)) {
            Chat.warn(player, "message.littlehorizons.toilet.locked");
            player.mountEntity(null); // the empty seat vanishes on the next tick
            return;
        }
        if (sittingTicks == 0) undress(player);
        if (++sittingTicks < USE_SECONDS * 20) return;
        use(player);
        dress();
    }

    private void undress(EntityPlayer player) {
        setBusy(true);
        if (Undergarment.worn(player) == null) return;
        undressed = player;
        worldObj.playSoundAtEntity(player, LHSounds.CRINKLE, 0.35F, 1.1F);
        Chat.flavor(player, "message.littlehorizons.toilet.diaper_off");
    }

    private void dress() {
        setBusy(false);
        EntityPlayer player = undressed;
        undressed = null;
        if (player == null || !player.isEntityAlive() || Undergarment.worn(player) == null) return;
        worldObj.playSoundAtEntity(player, LHSounds.CRINKLE, 0.35F, 0.95F);
        Chat.flavor(player, "message.littlehorizons.toilet.diaper_on");
    }

    /** Also reached when the player gets up early or the block is gone. */
    @Override
    public void setDead() {
        if (!worldObj.isRemote && !isDead) dress();
        super.setDead();
    }
}
