package com.littlehorizons.mod.integration;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.items.ItemLockablePants;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.LHItems;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * Soft-dependency helper for Baubles / BaublesExpanded (reflection only, safe when Baubles is not installed).
 */
public final class BaublesIntegration {

    /** Set last: the client and the server thread of a single player game may both be the first to ask. */
    private static volatile boolean initialized;
    private static volatile Method getBaublesMethod;

    private BaublesIntegration() {}

    private static IInventory getBaubles(EntityPlayer player) {
        if (player == null || !Loader.isModLoaded("Baubles")) return null;
        if (!initialized) {
            try {
                Class<?> api = Class.forName("baubles.api.BaublesApi");
                getBaublesMethod = api.getMethod("getBaubles", EntityPlayer.class);
            } catch (Throwable ignored) {
                getBaublesMethod = null;
            }
            initialized = true;
        }
        if (getBaublesMethod == null) return null;
        try {
            return (IInventory) getBaublesMethod.invoke(null, player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Names of the slots in the running Baubles configuration that take one of these slot types, for example "Charm /
     * Universal". Empty if there is no such slot, null if that is unknown (original Baubles or none at all).
     *
     * @param universal also counts Universal slots that take the type
     */
    public static String slotNames(boolean universal, String... types) {
        if (!Loader.isModLoaded("Baubles")) return null;
        try {
            String[] assigned = (String[]) Class.forName("baubles.api.expanded.BaubleExpandedSlots")
                .getMethod("getCurrentSlotAssignments")
                .invoke(null);
            Method fits = null;
            try {
                fits = Class.forName("baubles.common.BaublesConfig")
                    .getMethod("canTypeFitSlot", String.class, String.class);
            } catch (Exception olderVersion) {
                // without Universal overrides: only the slot type itself counts
            }
            Set<String> found = new LinkedHashSet<String>();
            for (String type : types) {
                for (String slot : assigned) {
                    if (type.equals(slot)) found.add(slot);
                }
            }
            for (String slot : assigned) {
                for (String type : types) {
                    if (universal && fits != null && (Boolean) fits.invoke(null, type, slot)) found.add(slot);
                }
            }
            StringBuilder names = new StringBuilder();
            for (String slot : found) {
                if (names.length() > 0) names.append(" / ");
                names.append(slotName(slot));
            }
            return names.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** The name Baubles itself shows for a slot type, without its color. */
    private static String slotName(String type) {
        String key = "slot." + type;
        if (StatCollector.canTranslate(key)) {
            return EnumChatFormatting.getTextWithoutFormattingCodes(StatCollector.translateToLocal(key));
        }
        return type.isEmpty() ? type : Character.toUpperCase(type.charAt(0)) + type.substring(1);
    }

    /** Tooltip line: which Baubles slot the item goes into by right-click. */
    public static String slotTooltip(String... types) {
        String names = slotNames(true, types);
        if (names == null) return StatCollector.translateToLocal("tooltip.littlehorizons.baubles.any");
        if (names.isEmpty()) return StatCollector.translateToLocal("tooltip.littlehorizons.baubles.none");
        return StatCollector.translateToLocalFormatted("tooltip.littlehorizons.baubles.slot", names);
    }

    /** True if the player currently has a {@link ItemPacifier} equipped in any Baubles slot. */
    public static boolean isWearingPacifier(EntityPlayer player) {
        return getWornPacifierMeta(player) >= 0;
    }

    /** True if the player currently has {@link com.littlehorizons.mod.items.ItemPlasticPants} equipped in Baubles. */
    public static boolean isWearingPlasticPants(EntityPlayer player) {
        IInventory inv = getBaubles(player);
        if (inv == null) return false;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() instanceof com.littlehorizons.mod.items.ItemPlasticPants) return true;
        }
        return false;
    }

    /** Baubles slot holding the worn {@link ItemLockablePants}, or -1. Works on both sides. */
    public static int findLockablePants(EntityPlayer player) {
        IInventory inv = getBaubles(player);
        if (inv == null) return -1;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() instanceof ItemLockablePants) return i;
        }
        return -1;
    }

    /** The worn {@link ItemLockablePants} themselves, or null. */
    public static ItemStack getLockablePants(EntityPlayer player) {
        int slot = findLockablePants(player);
        return slot < 0 ? null : getBaubles(player).getStackInSlot(slot);
    }

    /** Puts one of {@code pants} into the first free Belt slot (it refuses to be equipped the normal way). */
    public static boolean putLockablePants(EntityPlayer player, ItemStack pants) {
        IInventory inv = getBaubles(player);
        if (inv == null || pants == null || !(pants.getItem() instanceof ItemLockablePants)) return false;
        if (isWearingPlasticPants(player)) return false;
        if (Loader.isModLoaded("Baubles|Expanded")) {
            try {
                Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
                Method slotType = slots.getMethod("getSlotType", int.class);
                Object belt = slots.getField("beltType")
                    .get(null);
                for (int i = 0; i < inv.getSizeInventory(); i++) {
                    if (inv.getStackInSlot(i) != null || !belt.equals(slotType.invoke(null, i))) continue;
                    ItemStack one = pants.copy();
                    one.stackSize = 1;
                    inv.setInventorySlotContents(i, one);
                    inv.markDirty();
                    return true;
                }
                return false;
            } catch (Exception e) {
                FMLLog.warning("[LittleHorizons] Could not look up the Baubles Belt slot: %s", e);
                return false;
            }
        }
        // Standard Baubles fallback: slot 3 is the Belt slot.
        if (inv.getSizeInventory() > 3 && inv.getStackInSlot(3) == null) {
            ItemStack one = pants.copy();
            one.stackSize = 1;
            inv.setInventorySlotContents(3, one);
            inv.markDirty();
            return true;
        }
        return false;
    }

    /** Takes the worn {@link ItemLockablePants} out of its slot, or returns null if none are worn. */
    public static ItemStack takeLockablePants(EntityPlayer player) {
        int slot = findLockablePants(player);
        if (slot < 0) return null;
        IInventory inv = getBaubles(player);
        ItemStack pants = inv.getStackInSlot(slot);
        inv.setInventorySlotContents(slot, null);
        inv.markDirty();
        return pants;
    }

    /** Returns the color metadata (0..15) of the equipped {@link ItemPacifier}, or -1 if none is worn. */
    public static int getWornPacifierMeta(EntityPlayer player) {
        IInventory inv = getBaubles(player);
        if (inv == null) return -1;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() instanceof ItemPacifier) return s.getItemDamage();
        }
        return -1;
    }

    /** Design of the worn onesie, or -1 if none is worn. */
    public static int getWornOnesieMeta(EntityPlayer player) {
        return getWornMeta(player, LHItems.ONESIE);
    }

    /** Damage value (design) of the worn {@code item}, or -1 if none is worn. Works on both sides. */
    public static int getWornMeta(EntityPlayer player, Item item) {
        IInventory inv = getBaubles(player);
        if (inv == null) return -1;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) return s.getItemDamage();
        }
        return -1;
    }

    /** Puts on {@code stack} in place of the worn item of the same kind and returns that, or null if none is worn. */
    public static ItemStack swapWorn(EntityPlayer player, ItemStack stack) {
        IInventory inv = getBaubles(player);
        if (inv == null) return null;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack worn = inv.getStackInSlot(i);
            if (worn == null || worn.getItem() != stack.getItem()) continue;
            ItemStack one = stack.copy();
            one.stackSize = 1;
            inv.setInventorySlotContents(i, one);
            inv.markDirty();
            return worn;
        }
        return null;
    }

    /** Tries to equip {@code stack} into the first empty compatible Baubles slot. Returns true on success. */
    public static boolean tryEquipPacifier(EntityPlayer player, ItemStack stack) {
        IInventory inv = getBaubles(player);
        if (inv == null || stack == null) return false;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            if (inv.getStackInSlot(i) == null && inv.isItemValidForSlot(i, stack)) {
                ItemStack copy = stack.copy();
                copy.stackSize = 1;
                inv.setInventorySlotContents(i, copy);
                inv.markDirty();
                return true;
            }
        }
        return false;
    }
}
