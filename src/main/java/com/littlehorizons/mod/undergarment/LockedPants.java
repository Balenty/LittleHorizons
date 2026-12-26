package com.littlehorizons.mod.undergarment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.common.Loader;

/**
 * Rules of the Lockable Plastic Pants: put on by another player only (and only if the wearer allows it), released by a
 * caretaker's change on the Changing Table, by an operator, or at once when the wearer no longer allows them. While
 * worn, the diaper is locked as well:
 * MixinSlot refuses to take it out of the armor slot, and {@link #tick} puts it back if another mod moved it anyway.
 * Both items carry a mark meanwhile, so that only these two are ever taken back and not identical ones next to them.
 */
public final class LockedPants {

    private static final int LEGGINGS = 1;
    private static final String ROOT = "littlehorizons";
    private static final String NBT_ALLOW = "allowLockablePants";
    private static final String NBT_KEEP = "lockedKeep";
    /** Mark of the worn pants and the diaper underneath, unique per item. */
    private static final String NBT_MARK = "littlehorizons.locked";
    private static final long CLICK_COOLDOWN = 20L;

    /** Server side: the diaper each locked player wore on the last tick. */
    private static final Map<UUID, ItemStack> LAST_DIAPER = new HashMap<UUID, ItemStack>();
    /** Server side: the Lockable Plastic Pants each locked player wore on the last tick. */
    private static final Map<UUID, ItemStack> LAST_PANTS = new HashMap<UUID, ItemStack>();
    /** Server side: world time of a player's last click on another player with the pants. */
    private static final Map<EntityPlayer, Long> LAST_CLICK = new WeakHashMap<EntityPlayer, Long>();

    private LockedPants() {}

    public static boolean isLocked(EntityPlayer player) {
        return BaublesIntegration.findLockablePants(player) >= 0;
    }

    // ---- consent -----------------------------------------------------------------------------------------------

    /** The mod's part of the persisted player data (survives death), or null if absent and not to be created. */
    public static NBTTagCompound data(EntityPlayer player, boolean create) {
        NBTTagCompound entity = player.getEntityData();
        if (!entity.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            if (!create) return null;
            entity.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = entity.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(ROOT, 10)) {
            if (!create) return null;
            persisted.setTag(ROOT, new NBTTagCompound());
        }
        return persisted.getCompoundTag(ROOT);
    }

    public static boolean isAllowed(EntityPlayer player) {
        NBTTagCompound data = data(player, false);
        return data != null && data.getBoolean(NBT_ALLOW);
    }

    public static void setAllowed(EntityPlayer player, boolean allowed) {
        data(player, true).setBoolean(NBT_ALLOW, allowed);
        if (!allowed) releaseWithoutConsent(player);
    }

    /** The wearer no longer allows the pants: they open at once, and the wearer gets them. */
    private static void releaseWithoutConsent(EntityPlayer wearer) {
        if (release(wearer, wearer)) Chat.flavor(wearer, "message.littlehorizons.lockable_pants.withdrawn");
    }

    // ---- putting on and taking off -----------------------------------------------------------------------------

    public static boolean clickedRecently(EntityPlayer player) {
        Long last = LAST_CLICK.get(player);
        return last != null && Math.abs(player.worldObj.getTotalWorldTime() - last) < CLICK_COOLDOWN;
    }

    /** Server side: moves the pants from the caretaker's hand into the free Belt slot of the other player. */
    public static void tryPutOn(EntityPlayer wearer, EntityPlayer caretaker) {
        if (wearer == caretaker || caretaker instanceof FakePlayer || clickedRecently(caretaker)) return;
        LAST_CLICK.put(caretaker, caretaker.worldObj.getTotalWorldTime());
        String wearerName = wearer.getCommandSenderName();
        String caretakerName = caretaker.getCommandSenderName();

        if (!Loader.isModLoaded("Baubles")) {
            Chat.warn(caretaker, "message.littlehorizons.pacifier.nobaubles");
            return;
        }
        if (isLocked(wearer)) {
            Chat.warn(caretaker, "message.littlehorizons.lockable_pants.already", wearerName);
            return;
        }
        if (!isAllowed(wearer)) {
            Chat.warn(caretaker, "message.littlehorizons.lockable_pants.notallowed", wearerName);
            Chat.warn(wearer, "message.littlehorizons.lockable_pants.asked", caretakerName);
            return;
        }
        // The pants go over a diaper; without one there would be nothing to change on the Changing Table.
        if (Undergarment.worn(wearer) == null) {
            Chat.warn(caretaker, "message.littlehorizons.lockable_pants.nodiaper", wearerName);
            return;
        }
        ItemStack held = caretaker.getHeldItem();
        if (held == null || !BaublesIntegration.putLockablePants(wearer, held)) {
            Chat.warn(caretaker, "message.littlehorizons.lockable_pants.noslot", wearerName);
            return;
        }
        // Moved in Creative, too: the caretaker gets the same pair back after the change.
        held.stackSize--;
        if (held.stackSize <= 0) {
            caretaker.inventory.setInventorySlotContents(caretaker.inventory.currentItem, null);
        }
        caretaker.inventoryContainer.detectAndSendChanges();
        rememberPants(wearer);
        ItemStack diaper = wearer.inventory.armorInventory[LEGGINGS];
        mark(diaper);
        LAST_DIAPER.put(wearer.getUniqueID(), diaper);
        wearer.worldObj.playSoundAtEntity(wearer, LHSounds.CRINKLE, 1.0F, 1.2F);
        wearer.worldObj.playSoundAtEntity(wearer, "random.click", 0.6F, 1.4F);
        Chat.flavor(wearer, "message.littlehorizons.lockable_pants.locked", caretakerName);
        Chat.flavor(caretaker, "message.littlehorizons.lockable_pants.locked.helper", wearerName);
        Progress.grant(wearer, LHAchievement.THROWN_AWAY_THE_KEY);
    }

    /** Server side: unlocks the pants and hands them to {@code receiver}. Returns false if none were worn. */
    public static boolean release(EntityPlayer wearer, EntityPlayer receiver) {
        LAST_PANTS.remove(wearer.getUniqueID());
        LAST_DIAPER.remove(wearer.getUniqueID());
        unmark(wearer.inventory.armorInventory[LEGGINGS]);
        ItemStack pants = BaublesIntegration.takeLockablePants(wearer);
        if (pants == null) return false;
        unmark(pants);
        give(receiver, pants);
        wearer.worldObj.playSoundAtEntity(wearer, "random.click", 0.6F, 1.0F);
        return true;
    }

    static void give(EntityPlayer player, ItemStack stack) {
        // In Creative a full inventory would swallow the item, so check for a free slot first.
        if (player.inventory.getFirstEmptyStack() < 0 || !player.inventory.addItemStackToInventory(stack)) {
            player.entityDropItem(stack, 0.5F);
        }
        player.inventoryContainer.detectAndSendChanges();
    }

    // ---- marks ---------------------------------------------------------------------------------------------------

    private static void mark(ItemStack stack) {
        if (stack == null || stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(NBT_MARK)) return;
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setString(
                NBT_MARK,
                UUID.randomUUID()
                    .toString());
    }

    /** Takes the mark off again. Machines compare NBT exactly, so a diaper must not leave with it. */
    public static void unmark(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (!tag.hasKey(NBT_MARK)) return;
        tag.removeTag(NBT_MARK);
        if (tag.hasNoTags()) stack.setTagCompound(null);
    }

    /** For items in an inventory: takes the mark off unless {@link #tick} may still have to find the item. */
    public static void unmarkCarried(ItemStack stack, World world, Entity carrier) {
        if (world.isRemote || !stack.hasTagCompound() || LAST_PANTS.containsKey(carrier.getUniqueID())) return;
        unmark(stack);
    }

    private static void rememberPants(EntityPlayer player) {
        ItemStack pants = BaublesIntegration.getLockablePants(player);
        if (pants == null) return;
        mark(pants);
        LAST_PANTS.put(player.getUniqueID(), pants.copy());
    }

    // ---- keeping the diaper on ---------------------------------------------------------------------------------

    /** Server side, every tick for every player. */
    public static void tick(EntityPlayer player) {
        if (!player.isEntityAlive()) return;
        restoreAfterDeath(player);
        UUID id = player.getUniqueID();
        if (!isLocked(player)) {
            ItemStack lastPants = LAST_PANTS.get(id);
            if (lastPants != null && isAllowed(player)) {
                ItemStack pantsBack = takeBack(player, lastPants);
                if (pantsBack == null && player.capabilities.isCreativeMode) pantsBack = lastPants.copy();
                if (pantsBack != null && BaublesIntegration.putLockablePants(player, pantsBack)) {
                    player.inventoryContainer.detectAndSendChanges();
                    Chat.warn(player, "message.littlehorizons.lockable_pants.stuck");
                }
            }
            if (!isLocked(player)) {
                LAST_PANTS.remove(id);
                LAST_DIAPER.remove(id);
                unmark(player.inventory.armorInventory[LEGGINGS]);
                return;
            }
        }
        if (!isAllowed(player)) {
            releaseWithoutConsent(player);
            return;
        }
        if (!LAST_PANTS.containsKey(id)) {
            rememberPants(player);
        }
        ItemStack worn = player.inventory.armorInventory[LEGGINGS];
        ItemStack last = LAST_DIAPER.get(id);
        if (worn == last && last != null) return;
        if (last != null && !ItemStack.areItemStacksEqual(worn, last)) {
            ItemStack back = takeBack(player, last);
            // Creative clients can delete items via C10PacketCreativeInventoryAction without placing them anywhere.
            if (back == null && player.capabilities.isCreativeMode) back = last.copy();
            // Not found anywhere: do not make a second one out of nothing.
            if (back != null) {
                player.inventory.armorInventory[LEGGINGS] = back;
                if (worn != null) give(player, worn);
                player.inventoryContainer.detectAndSendChanges();
                Chat.warn(player, "message.littlehorizons.lockable_pants.stuck");
                worn = back;
            }
        }
        if (worn != null && worn.getItem() instanceof ItemDiaper) {
            mark(worn);
            LAST_DIAPER.put(id, worn);
        } else {
            LAST_DIAPER.remove(id);
        }
    }

    private static boolean sameSingleItem(ItemStack candidate, ItemStack target) {
        return candidate != null && target != null
            && candidate.stackSize > 0
            && candidate.isItemEqual(target)
            && ItemStack.areItemStackTagsEqual(candidate, target);
    }

    /**
     * Removes 1 matching item from wherever it was moved to: cursor, inventory, open container, ground items or nearby
     * TileEntity inventories (such as Armor Stands or Player Interfaces).
     */
    private static ItemStack takeBack(EntityPlayer player, ItemStack target) {
        ItemStack cursor = player.inventory.getItemStack();
        if (sameSingleItem(cursor, target)) {
            ItemStack out = cursor.splitStack(1);
            if (cursor.stackSize <= 0) player.inventory.setItemStack(null);
            return out;
        }
        ItemStack[] main = player.inventory.mainInventory;
        for (int i = 0; i < main.length; i++) {
            if (sameSingleItem(main[i], target)) {
                ItemStack out = main[i].splitStack(1);
                if (main[i].stackSize <= 0) main[i] = null;
                return out;
            }
        }
        if (player.openContainer != null) {
            for (Object o : player.openContainer.inventorySlots) {
                Slot slot = (Slot) o;
                if (slot instanceof SlotCrafting || !sameSingleItem(slot.getStack(), target)) continue;
                ItemStack out = slot.decrStackSize(1);
                slot.onSlotChanged();
                if (out != null && out.stackSize > 0) return out;
            }
        }
        List<?> items = player.worldObj
            .getEntitiesWithinAABB(EntityItem.class, player.boundingBox.expand(8.0D, 8.0D, 8.0D));
        for (Object o : items) {
            EntityItem entity = (EntityItem) o;
            ItemStack ground = entity.getEntityItem();
            if (entity.isDead || !sameSingleItem(ground, target)) continue;
            ItemStack out = ground.splitStack(1);
            if (ground.stackSize <= 0) entity.setDead();
            else entity.setEntityItemStack(ground);
            return out;
        }
        World world = player.worldObj;
        int px = MathHelper.floor_double(player.posX);
        int py = MathHelper.floor_double(player.posY);
        int pz = MathHelper.floor_double(player.posZ);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    int x = px + dx;
                    int y = py + dy;
                    int z = pz + dz;
                    if (y < 0 || y >= world.getHeight() || !world.blockExists(x, y, z)) continue;
                    TileEntity te = world.getTileEntity(x, y, z);
                    if (!(te instanceof IInventory)) continue;
                    IInventory inv = (IInventory) te;
                    int size = inv.getSizeInventory();
                    for (int s = 0; s < size; s++) {
                        ItemStack inSlot = inv.getStackInSlot(s);
                        if (!sameSingleItem(inSlot, target)) continue;
                        ItemStack out = inv.decrStackSize(s, 1);
                        inv.markDirty();
                        world.markBlockForUpdate(x, y, z);
                        if (out != null && out.stackSize > 0) return out;
                    }
                }
            }
        }
        return null;
    }

    /** The server has stopped. */
    public static void clear() {
        LAST_DIAPER.clear();
        LAST_PANTS.clear();
    }

    public static void forget(EntityPlayer player) {
        LAST_DIAPER.remove(player.getUniqueID());
        LAST_PANTS.remove(player.getUniqueID());
    }

    // ---- death -------------------------------------------------------------------------------------------------

    /** Before the drops: puts the pants and the diaper aside, they are worn again after the respawn. */
    public static void onDeath(EntityPlayer player) {
        LAST_PANTS.remove(player.getUniqueID());
        ItemStack pants = BaublesIntegration.takeLockablePants(player);
        if (pants == null) return;
        LAST_DIAPER.remove(player.getUniqueID());
        NBTTagCompound keep = new NBTTagCompound();
        keep.setTag("pants", pants.writeToNBT(new NBTTagCompound()));
        ItemStack diaper = player.inventory.armorInventory[LEGGINGS];
        if (diaper != null && diaper.getItem() instanceof ItemDiaper) {
            keep.setTag("diaper", diaper.writeToNBT(new NBTTagCompound()));
            player.inventory.armorInventory[LEGGINGS] = null;
        }
        data(player, true).setTag(NBT_KEEP, keep);
    }

    private static void restoreAfterDeath(EntityPlayer player) {
        NBTTagCompound data = data(player, false);
        if (data == null || !data.hasKey(NBT_KEEP, 10)) return;
        NBTTagCompound keep = data.getCompoundTag(NBT_KEEP);
        data.removeTag(NBT_KEEP);
        ItemStack diaper = ItemStack.loadItemStackFromNBT(keep.getCompoundTag("diaper"));
        if (diaper != null) {
            ItemStack other = player.inventory.armorInventory[LEGGINGS];
            player.inventory.armorInventory[LEGGINGS] = diaper;
            if (other != null) give(player, other);
        }
        ItemStack pants = ItemStack.loadItemStackFromNBT(keep.getCompoundTag("pants"));
        if (pants != null && (!isAllowed(player) || !BaublesIntegration.putLockablePants(player, pants))) {
            unmark(pants);
            give(player, pants);
        }
        player.inventoryContainer.detectAndSendChanges();
    }
}
