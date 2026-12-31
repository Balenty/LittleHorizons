package com.littlehorizons.mod.effects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.network.MessageSize;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.undergarment.LockedPants;

/**
 * Potion of Shrinking and Potion of Growth: the player model is drawn smaller or bigger for a while. Only the looks
 * change (in first person the camera moves a little, see {@code SizeCamera}); hitbox, reach and speed stay.
 * Deliberately no {@code Potion}, their ids are scarce in GTNH; the inventory shows it through {@code SizeBuff}.
 */
public final class SizeEffect {

    public static final int SMALL = -1;
    public static final int NORMAL = 0;
    public static final int BIG = 1;

    private static final String NBT_SIZE = "size";
    private static final String NBT_SECONDS = "sizeSeconds";

    private SizeEffect() {}

    public static int sizeOf(EntityPlayer player) {
        NBTTagCompound data = LockedPants.data(player, false);
        return data == null ? NORMAL : Integer.signum(data.getInteger(NBT_SIZE));
    }

    /** Server side. The same potion again restarts the time, the opposite one brings back the normal size. */
    public static void drink(EntityPlayer player, int size) {
        if (!LHConfig.sizePotions) {
            Chat.warn(player, "message.littlehorizons.size.disabled");
            return;
        }
        if (sizeOf(player) == -size) {
            end(player, true);
            return;
        }
        NBTTagCompound data = LockedPants.data(player, true);
        data.setInteger(NBT_SIZE, size);
        data.setInteger(NBT_SECONDS, LHConfig.sizePotionHours * 3600);
        send(player);
        Chat.flavor(
            player,
            "message.littlehorizons.size." + (size == SMALL ? "small" : "big"),
            LHConfig.sizePotionHours);
    }

    /** Server side: back to normal (time is up, milk, death, opposite potion). */
    public static void end(EntityPlayer player, boolean message) {
        if (sizeOf(player) == NORMAL) return;
        NBTTagCompound data = LockedPants.data(player, true);
        data.removeTag(NBT_SIZE);
        data.removeTag(NBT_SECONDS);
        send(player);
        if (message) Chat.flavor(player, "message.littlehorizons.size.normal");
    }

    /** Server side, once per second. Sends the size again each time, so no client can miss it for long. */
    public static void update(EntityPlayer player) {
        if (sizeOf(player) == NORMAL) return;
        NBTTagCompound data = LockedPants.data(player, true);
        int left = data.getInteger(NBT_SECONDS) - 1;
        if (left <= 0 || !LHConfig.sizePotions) {
            end(player, true);
            return;
        }
        data.setInteger(NBT_SECONDS, left);
        send(player);
    }

    /** To the player and everybody who sees them. */
    private static void send(EntityPlayer player) {
        if (!(player.worldObj instanceof WorldServer)) return;
        ((WorldServer) player.worldObj).getEntityTracker()
            .func_151248_b(player, NetworkHandler.CHANNEL.getPacketFrom(message(player)));
    }

    /**
     * Server side: {@code watcher} starts to see {@code player}. Also sent for the normal size, to replace old data.
     */
    public static void sendTo(EntityPlayer player, EntityPlayerMP watcher) {
        NetworkHandler.CHANNEL.sendTo(message(player), watcher);
    }

    private static MessageSize message(EntityPlayer player) {
        NBTTagCompound data = LockedPants.data(player, false);
        return new MessageSize(player.getEntityId(), sizeOf(player), data == null ? 0 : data.getInteger(NBT_SECONDS));
    }
}
