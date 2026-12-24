package com.littlehorizons.mod.undergarment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.network.MessageLeash;
import com.littlehorizons.mod.network.MessageLeashPull;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.common.network.NetworkRegistry;

/**
 * Rules of the Toddler Leash (server side). A caretaker clips it on another player whose diaper is full, to bring them
 * to a Changing Table. The leash comes off when the player lies down on a table, when the caretaker lets go, when it
 * snaps, or at once when the player no longer allows it; the item always goes back to the caretaker. While in use it is
 * stored in the caretaker's player data, so a
 * crash or a server stop cannot lose it.
 */
public final class ToddlerLeash {

    /** Beyond this distance the leash is taut and pulls. */
    public static final double LENGTH = 6.0D;
    private static final double BREAK_DISTANCE = 12.0D;
    private static final double MAX_PULL = 0.6D;
    private static final double RANGE = 64.0D;
    private static final long CLICK_COOLDOWN = 20L;
    private static final int SYNC_TICKS = 10;

    private static final String NBT_ALLOW = "allowToddlerLeash";
    private static final String NBT_ITEMS = "leashItems";

    /** Leashed player -> caretaker. */
    private static final Map<UUID, UUID> HOLDERS = new HashMap<UUID, UUID>();
    /** World time of a player's last click with the leash. */
    private static final Map<EntityPlayer, Long> LAST_CLICK = new WeakHashMap<EntityPlayer, Long>();

    private static int syncTimer;

    private ToddlerLeash() {}

    public static boolean isLeashed(EntityPlayer player) {
        return HOLDERS.containsKey(player.getUniqueID());
    }

    public static boolean isHeldBy(EntityPlayer leashed, EntityPlayer caretaker) {
        return caretaker.getUniqueID()
            .equals(HOLDERS.get(leashed.getUniqueID()));
    }

    // ---- consent -----------------------------------------------------------------------------------------------

    public static boolean isAllowed(EntityPlayer player) {
        NBTTagCompound data = LockedPants.data(player, false);
        return data != null && data.getBoolean(NBT_ALLOW);
    }

    public static void setAllowed(EntityPlayer player, boolean allowed) {
        LockedPants.data(player, true)
            .setBoolean(NBT_ALLOW, allowed);
        if (!allowed) releaseWithoutConsent(player);
    }

    /** The leashed player no longer allows the leash: it comes off at once, the caretaker gets it back. */
    private static void releaseWithoutConsent(EntityPlayer player) {
        EntityPlayer holder = holderOf(player);
        if (!release(player)) return;
        Chat.flavor(player, "message.littlehorizons.leash.withdrawn");
        if (holder != null) {
            Chat.warn(holder, "message.littlehorizons.leash.withdrawn.helper", player.getCommandSenderName());
        }
    }

    // ---- clicks ------------------------------------------------------------------------------------------------

    public static boolean clickedRecently(EntityPlayer player) {
        Long last = LAST_CLICK.get(player);
        return last != null && Math.abs(player.worldObj.getTotalWorldTime() - last) < CLICK_COOLDOWN;
    }

    /** Remembers a click. False if it only repeats the previous one (right mouse button held down). */
    private static boolean newClick(EntityPlayer player) {
        boolean repeated = clickedRecently(player);
        LAST_CLICK.put(player, player.worldObj.getTotalWorldTime());
        return !repeated;
    }

    /** Right-click on another player with the leash in the hand. */
    public static void tryAttach(EntityPlayer target, EntityPlayer caretaker) {
        if (target == caretaker || caretaker instanceof FakePlayer || !newClick(caretaker)) return;
        String targetName = target.getCommandSenderName();
        String caretakerName = caretaker.getCommandSenderName();
        if (isLeashed(target)) {
            Chat.warn(
                caretaker,
                isHeldBy(target, caretaker) ? "message.littlehorizons.leash.holding"
                    : "message.littlehorizons.leash.already",
                targetName);
            return;
        }
        if (!isAllowed(target)) {
            Chat.warn(caretaker, "message.littlehorizons.leash.notallowed", targetName);
            Chat.warn(target, "message.littlehorizons.leash.asked", caretakerName);
            return;
        }
        Undergarment u = Undergarment.worn(target);
        if (u == null) {
            Chat.warn(caretaker, "message.littlehorizons.leash.nodiaper", targetName);
            Chat.warn(target, "message.littlehorizons.leash.tried", caretakerName);
            return;
        }
        if (!u.isWetFull() && !u.isMessyFull()) {
            Chat.warn(
                caretaker,
                u.isUnlimited() ? "message.littlehorizons.leash.void" : "message.littlehorizons.leash.notfull",
                targetName);
            Chat.warn(target, "message.littlehorizons.leash.tried", caretakerName);
            return;
        }
        ItemStack held = caretaker.getHeldItem();
        if (held == null) return;
        // Taken in Creative, too: the caretaker gets the same leash back afterwards.
        ItemStack leash = held.splitStack(1);
        if (held.stackSize <= 0) {
            caretaker.inventory.setInventorySlotContents(caretaker.inventory.currentItem, null);
        }
        caretaker.inventoryContainer.detectAndSendChanges();
        storedItems(caretaker, true).setTag(
            target.getUniqueID()
                .toString(),
            leash.writeToNBT(new NBTTagCompound()));
        HOLDERS.put(target.getUniqueID(), caretaker.getUniqueID());
        broadcast(target, caretaker);
        target.worldObj.playSoundAtEntity(target, "mob.horse.leather", 0.7F, 1.3F);
        Chat.flavor(target, "message.littlehorizons.leash.on", caretakerName);
        Progress.grant(target, LHAchievement.FOLLOW_ME);
        Chat.flavor(caretaker, "message.littlehorizons.leash.on.helper", targetName);
    }

    /**
     * Sneak-right-click on a player: lets go if the actor holds that player's leash. True if the click was used up
     * (also for repeated clicks right after letting go, which would otherwise count as a diaper check).
     */
    public static boolean trySneakRelease(EntityPlayer target, EntityPlayer actor) {
        if (!isHeldBy(target, actor)) {
            if (!clickedRecently(actor)) return false;
            newClick(actor);
            return true;
        }
        if (newClick(actor)) {
            release(target);
            Chat.flavor(target, "message.littlehorizons.leash.off", actor.getCommandSenderName());
            Chat.flavor(actor, "message.littlehorizons.leash.off.helper", target.getCommandSenderName());
        }
        return true;
    }

    // ---- taking off --------------------------------------------------------------------------------------------

    /** Takes the leash off and gives the item back to the caretaker. Returns false if the player was not leashed. */
    public static boolean release(EntityPlayer leashed) {
        UUID holderId = HOLDERS.remove(leashed.getUniqueID());
        if (holderId == null) return false;
        broadcast(leashed, null);
        EntityPlayer holder = findPlayer(holderId);
        // The caretaker may be in another dimension, out of reach of the broadcast.
        if (holder instanceof EntityPlayerMP && holder.dimension != leashed.dimension) {
            NetworkHandler.CHANNEL.sendTo(new MessageLeash(leashed.getEntityId(), -1), (EntityPlayerMP) holder);
        }
        leashed.worldObj.playSoundAtEntity(leashed, "random.click", 0.5F, 1.3F);
        // Not online: the item is still in the caretaker's data and comes back at the next login.
        if (holder != null) returnItem(
            holder,
            leashed.getUniqueID()
                .toString());
        return true;
    }

    /** The goal is reached: the leashed player lies on a Changing Table. */
    public static void onLyingDown(EntityPlayer player) {
        EntityPlayer holder = holderOf(player);
        if (!release(player)) return;
        Chat.flavor(player, "message.littlehorizons.leash.table");
        Progress.grant(player, LHAchievement.SPECIAL_DELIVERY);
        if (holder != null) {
            Chat.flavor(holder, "message.littlehorizons.leash.table.helper", player.getCommandSenderName());
        }
    }

    /** The server has stopped. The items are safe in the caretakers' player data. */
    public static void clear() {
        HOLDERS.clear();
    }

    /** Death or logout of either side. */
    public static void releaseAll(EntityPlayer player) {
        release(player);
        for (EntityPlayer leashed : leashedBy(player)) {
            release(leashed);
            Chat.flavor(leashed, "message.littlehorizons.leash.off", player.getCommandSenderName());
        }
    }

    /** Hands back leashes that were in use when the server stopped or crashed. */
    public static void onLogin(EntityPlayer player) {
        HOLDERS.remove(player.getUniqueID());
        HOLDERS.values()
            .removeAll(Collections.singleton(player.getUniqueID()));
        NBTTagCompound items = storedItems(player, false);
        if (items == null) return;
        for (Object key : new ArrayList<Object>(items.func_150296_c())) {
            returnItem(player, (String) key);
        }
    }

    // ---- pulling -----------------------------------------------------------------------------------------------

    /**
     * Server side, every server tick: refreshes the pairs on the clients, which drop them after a while. This must not
     * hang on the player tick: that one runs once per movement packet of the client, not once per server tick. With
     * bundled packets (e.g. a window in the background) a check like ticksExisted % 20 can miss for many seconds, and
     * the leash became invisible while it still pulled.
     */
    public static void syncAll() {
        if (++syncTimer < SYNC_TICKS) return;
        syncTimer = 0;
        for (Map.Entry<UUID, UUID> entry : HOLDERS.entrySet()) {
            EntityPlayer leashed = findPlayer(entry.getKey());
            EntityPlayer holder = findPlayer(entry.getValue());
            if (leashed != null && holder != null) broadcast(leashed, holder);
        }
    }

    /** Server side, every tick for every player. */
    public static void tick(EntityPlayer player) {
        if (!isLeashed(player)) return;
        if (!isAllowed(player)) {
            releaseWithoutConsent(player);
            return;
        }
        EntityPlayer holder = holderOf(player);
        if (holder == null) {
            release(player);
            return;
        }
        // A dead caretaker is handled by the death event; until the respawn there is nobody to be pulled to.
        if (!player.isEntityAlive() || !holder.isEntityAlive()) return;
        double distance = holder.dimension == player.dimension ? holder.getDistanceToEntity(player) : Double.MAX_VALUE;
        if (distance > BREAK_DISTANCE) {
            release(player);
            player.worldObj.playSoundAtEntity(player, "random.break", 0.6F, 1.2F);
            Chat.warn(player, "message.littlehorizons.leash.snapped", holder.getCommandSenderName());
            Chat.warn(holder, "message.littlehorizons.leash.snapped.helper", player.getCommandSenderName());
            return;
        }
        if (distance > LENGTH) pull(player, holder, distance);
    }

    /**
     * The movement of a player belongs to their client, so the server only sends the pull. A vanilla velocity packet
     * would also overwrite the vertical speed and break jumping and falling.
     */
    private static void pull(EntityPlayer player, EntityPlayer holder, double distance) {
        if (!(player instanceof EntityPlayerMP)) return;
        if (player.isRiding()) player.mountEntity((Entity) null);
        double dx = holder.posX - player.posX;
        double dz = holder.posZ - player.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 0.5D) return; // straight above or below
        double speed = Math.min(MAX_PULL, 0.1D + (distance - LENGTH) * 0.15D);
        speed = Math.min(speed, horizontal * 0.5D);
        double nx = dx / horizontal;
        double nz = dz / horizontal;
        NetworkHandler.CHANNEL.sendTo(
            new MessageLeashPull((float) (nx * speed), (float) (nz * speed), stepAhead(player, nx, nz)),
            (EntityPlayerMP) player);
    }

    /** A one block high step in pulling direction that the player could hop onto. */
    private static boolean stepAhead(EntityPlayer player, double nx, double nz) {
        AxisAlignedBB ahead = player.boundingBox.getOffsetBoundingBox(nx * 0.4D, 0.0D, nz * 0.4D);
        return blocked(player, ahead.getOffsetBoundingBox(0.0D, 0.55D, 0.0D))
            && !blocked(player, ahead.getOffsetBoundingBox(0.0D, 1.05D, 0.0D));
    }

    private static boolean blocked(EntityPlayer player, AxisAlignedBB box) {
        return !player.worldObj.func_147461_a(box)
            .isEmpty();
    }

    // ---- helpers -----------------------------------------------------------------------------------------------

    private static EntityPlayer holderOf(EntityPlayer leashed) {
        UUID id = HOLDERS.get(leashed.getUniqueID());
        return id == null ? null : findPlayer(id);
    }

    private static List<EntityPlayer> leashedBy(EntityPlayer holder) {
        List<EntityPlayer> result = new ArrayList<EntityPlayer>();
        for (Map.Entry<UUID, UUID> entry : HOLDERS.entrySet()) {
            if (!entry.getValue()
                .equals(holder.getUniqueID())) continue;
            EntityPlayer leashed = findPlayer(entry.getKey());
            if (leashed != null) result.add(leashed);
        }
        return result;
    }

    /** Online player in any dimension, or null. */
    private static EntityPlayer findPlayer(UUID id) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return null;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayer player = (EntityPlayer) o;
            if (id.equals(player.getUniqueID())) return player;
        }
        return null;
    }

    /** Leashes in use, stored with the caretaker: leashed player's UUID -> item. */
    private static NBTTagCompound storedItems(EntityPlayer holder, boolean create) {
        NBTTagCompound data = LockedPants.data(holder, create);
        if (data == null) return null;
        if (!data.hasKey(NBT_ITEMS, 10)) {
            if (!create) return null;
            data.setTag(NBT_ITEMS, new NBTTagCompound());
        }
        return data.getCompoundTag(NBT_ITEMS);
    }

    private static void returnItem(EntityPlayer holder, String key) {
        NBTTagCompound items = storedItems(holder, false);
        if (items == null || !items.hasKey(key, 10)) return;
        ItemStack leash = ItemStack.loadItemStackFromNBT(items.getCompoundTag(key));
        items.removeTag(key);
        if (leash == null) return;
        if (holder.getHeldItem() == null) {
            holder.inventory.setInventorySlotContents(holder.inventory.currentItem, leash);
            holder.inventoryContainer.detectAndSendChanges();
        } else {
            LockedPants.give(holder, leash);
        }
    }

    private static void broadcast(EntityPlayer leashed, EntityPlayer holder) {
        NetworkHandler.CHANNEL.sendToAllAround(
            new MessageLeash(leashed.getEntityId(), holder == null ? -1 : holder.getEntityId()),
            new NetworkRegistry.TargetPoint(
                leashed.worldObj.provider.dimensionId,
                leashed.posX,
                leashed.posY,
                leashed.posZ,
                RANGE));
    }
}
