package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.gui.LHGuiHandler;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Portable 18-slot Diaper Bag for diapers and care items, see {@link #isItemAllowed}. The Changing Table automatically
 * draws clean diapers, Rash Cream and Baby Powder from any Diaper Bag in the player's or helper's
 * inventory.
 */
public class ItemDiaperBag extends Item {

    public static final int SLOTS = 18;
    private static final String NBT_ITEMS = "littlehorizons.bag";

    public ItemDiaperBag() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".diaper_bag");
        setTextureName(LittleHorizonsMod.MODID + ":diaper_bag");
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    public static boolean isItemAllowed(ItemStack stack) {
        if (stack == null) return true;
        Item item = stack.getItem();
        if (item instanceof ItemDiaperBag) return false;
        return item instanceof ItemDiaper || item == LHItems.BABY_POWDER_TIN
            || item == LHItems.BABY_POWDER
            || item instanceof ItemDiaperBooster
            || item == LHItems.WET_WIPES
            || item == LHItems.RASH_CREAM
            || item == LHItems.BABY_BOTTLE
            || item == LHItems.BABY_BOWL
            || item == LHItems.BABY_FOOD
            || item == LHItems.PACIFIER
            || item == LHItems.PLASTIC_PANTS
            || item == LHItems.LOCKABLE_PANTS
            || item == LHItems.TODDLER_LEASH
            || item instanceof ItemCleaningTool
            || item == Item.getItemFromBlock(LHBlocks.UNDERPAD);
    }

    public static ItemStack[] readContents(ItemStack bag) {
        ItemStack[] items = new ItemStack[SLOTS];
        if (bag == null || !bag.hasTagCompound()
            || !bag.getTagCompound()
                .hasKey(NBT_ITEMS, 9)) {
            return items;
        }
        NBTTagList list = bag.getTagCompound()
            .getTagList(NBT_ITEMS, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SLOTS) items[slot] = ItemStack.loadItemStackFromNBT(entry);
        }
        return items;
    }

    /** The NBT list with the contents, or null. Every {@link #writeContents} makes a new one. */
    public static NBTBase contentsTag(ItemStack bag) {
        return bag == null || !bag.hasTagCompound() ? null
            : bag.getTagCompound()
                .getTag(NBT_ITEMS);
    }

    public static void writeContents(ItemStack bag, ItemStack[] items) {
        if (bag == null) return;
        if (!bag.hasTagCompound()) bag.setTagCompound(new NBTTagCompound());
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOTS && i < items.length; i++) {
            if (items[i] == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            items[i].writeToNBT(entry);
            list.appendTag(entry);
        }
        bag.getTagCompound()
            .setTag(NBT_ITEMS, list);
    }

    /** Returns the slot index of an acceptable diaper inside the bag, or -1 if none. */
    public static int findDiaperSlot(ItemStack bag, boolean requireClean) {
        ItemStack[] items = readContents(bag);
        for (int i = 0; i < items.length; i++) {
            Undergarment u = Undergarment.of(items[i]);
            if (u == null || u.isSoaked()) continue; // soaked ones cannot be worn, see TableChange
            if (!requireClean || (u.getLiquids() == 0 && u.getSolids() == 0)) return i;
        }
        return -1;
    }

    /**
     * Takes 1 diaper from {@code slot} and puts {@code usedDiaper} back into that slot (or into another free slot /
     * {@code overflowReceiver} if the slot held an oversized stack).
     */
    public static ItemStack swapDiaper(ItemStack bag, int slot, ItemStack usedDiaper, EntityPlayer overflowReceiver) {
        ItemStack[] items = readContents(bag);
        if (slot < 0 || slot >= items.length || items[slot] == null) return null;
        ItemStack fresh = items[slot].copy();
        fresh.stackSize = 1;
        if (items[slot].stackSize <= 1) {
            items[slot] = usedDiaper;
        } else {
            items[slot].stackSize--;
            if (usedDiaper != null) {
                boolean placed = false;
                for (int i = 0; i < items.length; i++) {
                    if (items[i] == null) {
                        items[i] = usedDiaper;
                        placed = true;
                        break;
                    }
                }
                if (!placed && overflowReceiver != null) {
                    if (overflowReceiver.inventory.getFirstEmptyStack() < 0
                        || !overflowReceiver.inventory.addItemStackToInventory(usedDiaper)) {
                        overflowReceiver.entityDropItem(usedDiaper, 0.5F);
                    }
                }
            }
        }
        writeContents(bag, items);
        return fresh;
    }

    /** Stores an allowed item into the first empty slot of the bag. Returns true on success. */
    public static boolean tryStore(ItemStack bag, ItemStack item) {
        if (bag == null || item == null || !isItemAllowed(item)) return false;
        ItemStack[] items = readContents(bag);
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) {
                items[i] = item.copy();
                writeContents(bag, items);
                return true;
            }
        }
        return false;
    }

    public static boolean hasPowder(ItemStack bag) {
        ItemStack[] items = readContents(bag);
        for (ItemStack s : items) {
            if (ItemBabyPowderTin.getCharges(s) > 0) return true;
        }
        return false;
    }

    public static boolean consumePowder(ItemStack bag) {
        ItemStack[] items = readContents(bag);
        for (int i = 0; i < items.length; i++) {
            if (ItemBabyPowderTin.consumeCharge(items[i])) {
                writeContents(bag, items);
                return true;
            }
        }
        return false;
    }

    public static boolean hasCream(ItemStack bag) {
        for (ItemStack s : readContents(bag)) {
            if (ItemRashCream.getUses(s) > 0) return true;
        }
        return false;
    }

    public static boolean consumeCream(ItemStack bag) {
        ItemStack[] items = readContents(bag);
        for (int i = 0; i < items.length; i++) {
            if (ItemRashCream.consumeUse(items[i])) {
                if (items[i].stackSize <= 0) items[i] = null;
                writeContents(bag, items);
                return true;
            }
        }
        return false;
    }

    public static boolean hasWipes(ItemStack bag) {
        ItemStack[] items = readContents(bag);
        for (ItemStack s : items) {
            if (s != null && s.getItem() == LHItems.WET_WIPES && s.stackSize > 0) return true;
        }
        return false;
    }

    public static boolean consumeWipes(ItemStack bag) {
        return consumeItem(bag, LHItems.WET_WIPES);
    }

    private static boolean consumeItem(ItemStack bag, Item target) {
        ItemStack[] items = readContents(bag);
        for (int i = 0; i < items.length; i++) {
            ItemStack s = items[i];
            if (s != null && s.getItem() == target && s.stackSize > 0) {
                if (--s.stackSize <= 0) items[i] = null;
                writeContents(bag, items);
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            player.openGui(LittleHorizonsMod.instance, LHGuiHandler.GUI_DIAPER_BAG, world, 0, 0, 0);
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        ItemStack[] items = readContents(stack);
        int clean = 0;
        int used = 0;
        int powder = 0;
        int occupied = 0;
        for (ItemStack s : items) {
            if (s == null) continue;
            occupied++;
            Undergarment u = Undergarment.of(s);
            if (u != null) {
                if (u.getLiquids() == 0 && u.getSolids() == 0 && !u.isSoaked()) {
                    clean++;
                } else {
                    used++;
                }
            } else if (s.getItem() instanceof ItemBabyPowderTin) {
                powder += ItemBabyPowderTin.getCharges(s);
            }
        }
        tooltip.add(
            StatCollector
                .translateToLocalFormatted("tooltip.littlehorizons.bag.summary", clean, used, powder, occupied, SLOTS));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.bag.hint"));
    }
}
