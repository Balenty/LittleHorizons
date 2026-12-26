package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.littlehorizons.mod.items.ItemBabyPowderTin;
import com.littlehorizons.mod.items.ItemCleaningTool;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperBooster;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.ItemRashCream;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * 2x2 drawer-like nursery shelf storing up to {@link #MAX_PER_SLOT} identical clean diapers or care supplies per
 * compartment (even non-stackable ones, as long as damage and NBT are the same). A locked compartment keeps its item
 * type when it runs empty, so automation can fill it up again. A Diaper Pack is unpacked when it goes in: it needs as
 * many
 * free places as it holds diapers.
 */
public class TileEntityDiaperShelf extends TileEntity implements IInventory {

    public static final int SLOTS = 4;
    public static final int MAX_PER_SLOT = 64;
    public static final int MAX_LABEL_LENGTH = 20;

    public int facing = 0;
    private final ItemStack[] templates = new ItemStack[SLOTS];
    private final int[] counts = new int[SLOTS];
    /** A compartment has a template if it holds items or is locked, never otherwise. */
    private final boolean[] locked = new boolean[SLOTS];
    private String label = "";

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

    /** Strips formatting codes and control characters and limits the length of a shelf label. */
    public static String sanitizeLabel(String raw) {
        if (raw == null) return "";
        String s = EnumChatFormatting.getTextWithoutFormattingCodes(raw);
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c != 127 && c != '\u00a7') sb.append(c);
        }
        String out = sb.toString()
            .trim();
        return out.length() > MAX_LABEL_LENGTH ? out.substring(0, MAX_LABEL_LENGTH)
            .trim() : out;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String newLabel) {
        label = sanitizeLabel(newLabel);
        sync();
    }

    /**
     * The only check for what may be stored; clicks, automation and Bogo Sorter all use it. Diapers, Underpads, Rag
     * and Mop have to be clean. Diaper Packs are allowed too, but never stored as packs, see {@link #isPack}.
     */
    public static boolean isItemAllowed(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        if (item instanceof ItemDiaperPack) return true;
        if (item instanceof ItemDiaper) {
            Undergarment u = Undergarment.of(stack);
            return u != null && u.getLiquids() == 0 && u.getSolids() == 0 && !u.isSoaked();
        }
        if (item == Item.getItemFromBlock(LHBlocks.UNDERPAD)) {
            return stack.getItemDamage() == 0;
        }
        if (item instanceof ItemCleaningTool) return ItemCleaningTool.isClean(stack);
        return item == LHItems.BABY_POWDER_TIN || item == LHItems.BABY_POWDER
            || item == LHItems.WET_WIPES
            || item instanceof ItemDiaperBooster
            || item == LHItems.RASH_CREAM
            || item == LHItems.BABY_BOTTLE
            || item == LHItems.BABY_BOWL
            || item == LHItems.BABY_FOOD
            || item == LHItems.PACIFIER
            || item == LHItems.PLASTIC_PANTS
            || item == LHItems.LOCKABLE_PANTS
            || item == LHItems.TODDLER_LEASH
            || item == Item.getItemFromBlock(LHBlocks.PLAYMAT);
    }

    public ItemStack getTemplate(int slot) {
        return slot >= 0 && slot < SLOTS ? templates[slot] : null;
    }

    public int getCount(int slot) {
        return slot >= 0 && slot < SLOTS ? counts[slot] : 0;
    }

    public boolean isLocked(int slot) {
        return slot >= 0 && slot < SLOTS && locked[slot];
    }

    /**
     * Locks or unlocks a compartment. An empty compartment without an item type can't be locked; unlocking an empty
     * one makes it free again. Returns false if nothing changed.
     */
    public boolean toggleLock(int slot) {
        if (slot < 0 || slot >= SLOTS) return false;
        reconcileViews();
        if (templates[slot] == null) return false;
        locked[slot] = !locked[slot];
        forgetIfEmpty(slot);
        sync();
        return true;
    }

    /** After items were taken out: an empty compartment forgets its item type unless it is locked. */
    private void forgetIfEmpty(int c) {
        if (counts[c] > 0) return;
        counts[c] = 0;
        if (!locked[c]) templates[c] = null;
    }

    /** True if the compartment can take any item. */
    private boolean isFree(int c) {
        return counts[c] <= 0 && !locked[c];
    }

    /** True if the compartment holds the same item or is empty and locked to it. */
    private boolean matches(int c, ItemStack stack) {
        return (counts[c] > 0 || locked[c]) && sameItem(templates[c], stack);
    }

    private static boolean sameItem(ItemStack a, ItemStack b) {
        return a != null && b != null && a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** Everything that stores items has to handle packs on their own: they are stored as diapers. */
    private static boolean isPack(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemDiaperPack;
    }

    /**
     * Unpacks as many packs as fit completely into compartments with the same diapers or locked to them. Returns the
     * number of packs and takes them from {@code packs}.
     */
    private int depositPacks(ItemStack packs) {
        int perPack = ItemDiaperPack.getLeft(packs);
        int n = Math.min(packs.stackSize, matchingSpace(ItemDiaperPack.diapers(packs, 1)) / perPack);
        if (n <= 0) return 0;
        depositMatching(ItemDiaperPack.diapers(packs, n * perPack));
        packs.stackSize -= n;
        return n;
    }

    /** Like {@link #insert} for Diaper Packs; returns the number of packs. */
    private int insertPacks(ItemStack packs, int preferredSlot) {
        int perPack = ItemDiaperPack.getLeft(packs);
        ItemStack diaper = ItemDiaperPack.diapers(packs, 1);
        int moved = 0;
        if (matchingSpace(diaper) < perPack) {
            int target = preferredSlot >= 0 && preferredSlot < SLOTS && isFree(preferredSlot) ? preferredSlot : -1;
            for (int i = 0; i < SLOTS && target < 0; i++) {
                if (isFree(i)) target = i;
            }
            if (target < 0) return 0;
            templates[target] = diaper;
            counts[target] = perPack;
            packs.stackSize--;
            moved = 1;
        }
        if (packs.stackSize > 0) moved += depositPacks(packs);
        if (moved > 0) sync();
        return moved;
    }

    /** Inserts as many items from {@code stack} as fit into {@code preferredSlot} (or matching/empty slot). */
    public int insert(ItemStack stack, int preferredSlot) {
        if (!isItemAllowed(stack) || stack.stackSize <= 0) return 0;
        reconcileViews();
        if (isPack(stack)) {
            return insertPacks(stack, preferredSlot);
        }
        int cap = MAX_PER_SLOT;
        int target = -1;
        // 1) Matching existing slot first
        for (int i = 0; i < SLOTS; i++) {
            if (matches(i, stack) && counts[i] < cap) {
                target = i;
                break;
            }
        }
        // 2) Preferred empty slot
        if (target < 0 && preferredSlot >= 0 && preferredSlot < SLOTS && isFree(preferredSlot)) {
            target = preferredSlot;
        }
        // 3) Any empty slot
        if (target < 0) {
            for (int i = 0; i < SLOTS; i++) {
                if (isFree(i)) {
                    target = i;
                    break;
                }
            }
        }
        if (target < 0) return 0;
        int space = cap - counts[target];
        int move = Math.min(space, stack.stackSize);
        if (move <= 0) return 0;
        if (isFree(target)) {
            ItemStack tmpl = stack.copy();
            tmpl.stackSize = 1;
            templates[target] = tmpl;
        }
        counts[target] += move;
        stack.stackSize -= move;
        sync();
        return move;
    }

    /** Extracts up to {@code amount} items strictly from {@code slot} (Storage Drawers 2x2 behavior). */
    public ItemStack extractFromSlot(int slot, int amount) {
        reconcileViews();
        if (slot < 0 || slot >= SLOTS || counts[slot] <= 0 || templates[slot] == null || amount <= 0) return null;
        int take = Math.min(amount, counts[slot]);
        ItemStack out = templates[slot].copy();
        out.stackSize = take;
        counts[slot] -= take;
        forgetIfEmpty(slot);
        sync();
        return out;
    }

    /**
     * Inserts all matching items from the player's inventory into compartments with the same item (double right-click).
     */
    public int insertAllMatching(EntityPlayer player) {
        reconcileViews();
        int total = 0;
        for (int invSlot = 0; invSlot < player.inventory.mainInventory.length; invSlot++) {
            ItemStack s = player.inventory.mainInventory[invSlot];
            if (s == null || s.stackSize <= 0 || !isItemAllowed(s)) continue;
            if (isPack(s)) {
                total += depositPacks(s) * ItemDiaperPack.getLeft(s);
                if (s.stackSize <= 0) player.inventory.mainInventory[invSlot] = null;
                continue;
            }
            for (int i = 0; i < SLOTS; i++) {
                if (matches(i, s)) {
                    int space = MAX_PER_SLOT - counts[i];
                    if (space > 0) {
                        int move = Math.min(space, s.stackSize);
                        counts[i] += move;
                        s.stackSize -= move;
                        total += move;
                        if (s.stackSize <= 0) {
                            player.inventory.mainInventory[invSlot] = null;
                            break;
                        }
                    }
                }
            }
        }
        if (total > 0) {
            sync();
            player.inventoryContainer.detectAndSendChanges();
        }
        return total;
    }

    /** Extracts 1 item from {@code slot}, or from the first non-empty slot if that slot is empty. */
    public ItemStack extractOne(int slot) {
        reconcileViews();
        int s = (slot >= 0 && slot < SLOTS && counts[slot] > 0) ? slot : -1;
        if (s < 0) {
            for (int i = 0; i < SLOTS; i++) {
                if (counts[i] > 0) {
                    s = i;
                    break;
                }
            }
        }
        if (s < 0 || templates[s] == null) return null;
        ItemStack out = templates[s].copy();
        out.stackSize = 1;
        counts[s]--;
        forgetIfEmpty(s);
        sync();
        return out;
    }

    public boolean hasItem(Item item) {
        reconcileViews();
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0 && templates[i] != null && templates[i].getItem() == item) return true;
        }
        return false;
    }

    /** Remaining uses of {@code stack} as Rash Cream ({@code cream}) or as Baby Powder Bottle; 0 for other items. */
    private static int usesOf(ItemStack stack, boolean cream) {
        return cream ? ItemRashCream.getUses(stack) : ItemBabyPowderTin.getCharges(stack);
    }

    /** True if a Rash Cream ({@code cream}) or a Baby Powder Bottle with at least one use is stored here. */
    public boolean hasCareUse(boolean cream) {
        reconcileViews();
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0 && usesOf(templates[i], cream) > 0) return true;
        }
        return false;
    }

    /**
     * Takes one use from a Rash Cream ({@code cream}) or a Baby Powder Bottle. A compartment holds a single template
     * for all of its items, so one item is taken out of the stack first and only that one is used. Items that are
     * already partly used go first. The used item moves to a compartment with identical ones or to a free one; if there
     * is none, {@code player} gets it. A Rash Cream is gone after its last use.
     */
    public boolean consumeCareUse(boolean cream, EntityPlayer player) {
        reconcileViews();
        int source = -1;
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] <= 0) continue;
            int uses = usesOf(templates[i], cream);
            if (uses > 0 && (source < 0 || uses < usesOf(templates[source], cream))) source = i;
        }
        if (source < 0) return false;

        ItemStack used = templates[source].copy();
        used.stackSize = 1;
        if (cream) {
            ItemRashCream.consumeUse(used);
        } else {
            ItemBabyPowderTin.consumeCharge(used);
        }
        counts[source]--;
        forgetIfEmpty(source);
        clearViews();

        if (used.stackSize > 0 && depositMatching(used) == 0) {
            // The source compartment is preferred if it just became free, so a single bottle stays where it is.
            int free = isFree(source) ? source : -1;
            for (int i = 0; i < SLOTS && free < 0; i++) {
                if (isFree(i)) free = i;
            }
            if (free >= 0) {
                templates[free] = used;
                counts[free] = 1;
            } else if (!player.inventory.addItemStackToInventory(used)) {
                player.entityDropItem(used, 0.5F);
            }
        }
        sync();
        return true;
    }

    public boolean consumeOne(Item item) {
        reconcileViews();
        for (int i = 0; i < SLOTS; i++) {
            if (counts[i] > 0 && templates[i] != null && templates[i].getItem() == item) {
                counts[i]--;
                forgetIfEmpty(i);
                sync();
                return true;
            }
        }
        return false;
    }

    // ---- IInventory (enables Inventory Bogo Sorter, hoppers, pipes, and storage buses) ------------------------
    // Slot 0 is a virtual, always-empty deposit slot that routes an inserted stack into the compartments that already
    // hold the same item (Storage Drawers 2x2 behavior). It must be the FIRST slot: Bogo Sorter's drop-off only
    // inserts into the first empty slot it finds, and only when a slot with the same item exists.
    // Slots 1..4 expose the 4 compartments as "windows" of at most maxStackSize items. The returned stacks are kept
    // as live views: callers that mutate them in place (Bogo Sorter, hoppers) are reconciled on the next access or on
    // markDirty(), so no items are lost or duplicated. A change through these methods keeps the other views: a caller
    // may
    // still hold them.

    public static final int DEPOSIT_SLOT = 0;

    private static final int UNKNOWN = -1;

    private final ItemStack[] views = new ItemStack[SLOTS];
    /** What the caller was last shown or has put into the slot, even without a view; {@link #UNKNOWN} at first. */
    private final int[] viewSizes = { UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN };

    private static int compartment(int slot) {
        int c = slot - 1;
        return c >= 0 && c < SLOTS ? c : -1;
    }

    private int windowSize(int c) {
        if (counts[c] <= 0 || templates[c] == null) return 0;
        return Math.min(counts[c], Math.min(templates[c].getMaxStackSize(), getInventoryStackLimit()));
    }

    /** Applies in-place stack size changes made by other mods to the stacks returned by getStackInSlot. */
    private boolean reconcileViews() {
        boolean changed = false;
        for (int c = 0; c < SLOTS; c++) {
            ItemStack view = views[c];
            if (view == null) continue;
            int delta = view.stackSize - viewSizes[c];
            if (delta == 0) continue;
            viewSizes[c] = view.stackSize;
            if (counts[c] <= 0 || templates[c] == null) continue;
            // Never trim a compartment that is already above the capacity (e.g. after the limit was lowered).
            int limit = Math.max(MAX_PER_SLOT, counts[c]);
            counts[c] = Math.max(0, Math.min(limit, counts[c] + delta));
            if (counts[c] == 0) {
                forgetIfEmpty(c);
                views[c] = null;
            }
            changed = true;
        }
        return changed;
    }

    private void clearViews() {
        for (int c = 0; c < SLOTS; c++) {
            views[c] = null;
            viewSizes[c] = UNKNOWN;
        }
    }

    /** Free space for {@code stack} in compartments that hold the same item or are locked to it. */
    private int matchingSpace(ItemStack stack) {
        int space = 0;
        for (int c = 0; c < SLOTS; c++) {
            if (matches(c, stack)) {
                space += Math.max(0, MAX_PER_SLOT - counts[c]);
            }
        }
        return space;
    }

    /** Moves as much of {@code stack} as fits into compartments that hold the same item or are locked to it. */
    private int depositMatching(ItemStack stack) {
        int moved = 0;
        for (int c = 0; c < SLOTS && stack.stackSize > 0; c++) {
            if (matches(c, stack)) {
                int move = Math.min(MAX_PER_SLOT - counts[c], stack.stackSize);
                if (move > 0) {
                    counts[c] += move;
                    stack.stackSize -= move;
                    moved += move;
                }
            }
        }
        return moved;
    }

    @Override
    public void markDirty() {
        if (reconcileViews() && worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        super.markDirty();
    }

    @Override
    public int getSizeInventory() {
        return SLOTS + 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (reconcileViews()) contentsChanged();
        int c = compartment(slot);
        if (c < 0) return null;
        int size = windowSize(c);
        if (size <= 0) {
            views[c] = null;
            viewSizes[c] = UNKNOWN;
            return null;
        }
        // The same stack as long as nothing changed, like a normal inventory. Otherwise a caller could change a stack
        // that is no longer watched.
        if (views[c] != null && viewSizes[c] == size && sameItem(views[c], templates[c])) return views[c];
        ItemStack view = templates[c].copy();
        view.stackSize = size;
        views[c] = view;
        viewSizes[c] = size;
        return view;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        reconcileViews();
        int c = compartment(slot);
        if (c < 0 || counts[c] <= 0 || templates[c] == null || amount <= 0) return null;
        // Never more than one regular stack, whatever the caller asks for.
        int take = Math.min(amount, windowSize(c));
        ItemStack out = templates[c].copy();
        out.stackSize = take;
        int window = viewSizes[c] != UNKNOWN ? viewSizes[c] : windowSize(c);
        counts[c] -= take;
        // Remember what is left of the shown window, not of the compartment: a hopper without free space puts the old
        // stack back afterwards, and only the difference may count then.
        viewSizes[c] = Math.max(0, window - take);
        if (views[c] != null) views[c].stackSize = viewSizes[c];
        forgetIfEmpty(c);
        contentsChanged();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        reconcileViews();
        if (slot == DEPOSIT_SLOT) {
            if (stack != null && stack.stackSize > 0) {
                ItemStack rest = stack.copy();
                if (isPack(rest)) {
                    depositPacks(rest);
                } else if (isItemAllowed(rest)) {
                    depositMatching(rest);
                }
                eject(rest);
                contentsChanged();
            }
            return;
        }
        int c = compartment(slot);
        if (c < 0) return;
        // The slot only exposes a window of the compartment: apply the difference to the real count.
        int window = viewSizes[c] != UNKNOWN ? viewSizes[c] : windowSize(c);
        views[c] = null;
        viewSizes[c] = 0;
        if (stack == null || stack.stackSize <= 0) {
            counts[c] = Math.max(0, counts[c] - window);
            forgetIfEmpty(c);
        } else if (matches(c, stack)) {
            int limit = Math.max(MAX_PER_SLOT, counts[c]);
            int wanted = Math.max(0, counts[c] - window + stack.stackSize);
            counts[c] = Math.min(limit, wanted);
            viewSizes[c] = Math.min(stack.stackSize, counts[c]);
            forgetIfEmpty(c);
            ejectSome(stack, wanted - limit);
        } else {
            // Another item: it replaces what the slot has shown, the caller has that now.
            counts[c] = Math.max(0, counts[c] - window);
            forgetIfEmpty(c);
            int stored = 0;
            if (isPack(stack)) {
                int perPack = ItemDiaperPack.getLeft(stack);
                ItemStack diaper = ItemDiaperPack.diapers(stack, 1);
                if (isFree(c) || matches(c, diaper)) {
                    stored = Math.max(0, Math.min(stack.stackSize, (MAX_PER_SLOT - counts[c]) / perPack));
                    if (stored > 0) templates[c] = diaper;
                    counts[c] += stored * perPack;
                }
            } else if (isFree(c) && isItemAllowed(stack)) {
                stored = Math.min(MAX_PER_SLOT, stack.stackSize);
                ItemStack tmpl = stack.copy();
                tmpl.stackSize = 1;
                templates[c] = tmpl;
                counts[c] = stored;
            }
            viewSizes[c] = Math.min(counts[c], windowSize(c));
            ejectSome(stack, stack.stackSize - stored);
        }
        contentsChanged();
    }

    private void ejectSome(ItemStack stack, int amount) {
        if (amount <= 0) return;
        ItemStack rest = stack.copy();
        rest.stackSize = amount;
        eject(rest);
    }

    /** Drops what other mods put into a slot although it does not fit, so that nothing disappears. */
    private void eject(ItemStack stack) {
        if (worldObj == null || worldObj.isRemote) return;
        while (stack.stackSize > 0) {
            ItemStack part = stack.splitStack(Math.min(stack.stackSize, Math.max(1, stack.getMaxStackSize())));
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.1D, zCoord + 0.5D, part));
        }
    }

    @Override
    public String getInventoryName() {
        // Contains "Drawer" so Inventory Bogo Sorter's default dropoffTargetNames matches automatically.
        return "Diaper Drawer";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (!isItemAllowed(stack)) return false;
        reconcileViews();
        if (isPack(stack)) {
            ItemStack diaper = ItemDiaperPack.diapers(stack, 1);
            int needed = ItemDiaperPack.getLeft(stack) * Math.max(1, stack.stackSize);
            if (slot == DEPOSIT_SLOT) return matchingSpace(diaper) >= needed;
            int window = compartment(slot);
            return window >= 0 && matches(window, diaper) && counts[window] + needed <= MAX_PER_SLOT;
        }
        if (slot == DEPOSIT_SLOT) {
            // Callers like Bogo Sorter assume the whole stack is accepted, so only allow it if everything fits.
            int size = Math.max(1, stack.stackSize);
            return matchingSpace(stack) >= size;
        }
        int c = compartment(slot);
        if (c < 0) return false;
        return matches(c, stack) && counts[c] < MAX_PER_SLOT;
    }

    /** Before the block is broken: counts what other mods have changed in place. */
    void settle() {
        reconcileViews();
    }

    private void sync() {
        contentsChanged();
        clearViews();
    }

    /** Saves and updates the clients, but keeps the views: the caller may still hold several of them. */
    private void contentsChanged() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        reconcileViews();
        tag.setByte("facing", (byte) (facing & 3));
        if (!label.isEmpty()) tag.setString("Label", label);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOTS; i++) {
            if (templates[i] == null || counts[i] <= 0 && !locked[i]) continue;
            NBTTagCompound entry = new NBTTagCompound();
            templates[i].writeToNBT(entry);
            entry.setByte("Slot", (byte) i);
            entry.setInteger("ShelfCount", counts[i]);
            if (locked[i]) entry.setBoolean("Locked", true);
            list.appendTag(entry);
        }
        tag.setTag("Items", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        facing = tag.getByte("facing") & 3;
        label = sanitizeLabel(tag.getString("Label"));
        clearViews();
        for (int i = 0; i < SLOTS; i++) {
            templates[i] = null;
            counts[i] = 0;
            locked[i] = false;
        }
        NBTTagList list = tag.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SLOTS) {
                templates[slot] = ItemStack.loadItemStackFromNBT(entry);
                counts[slot] = entry.hasKey("ShelfCount") ? entry.getInteger("ShelfCount") : entry.getInteger("Count");
                locked[slot] = entry.getBoolean("Locked");
                if (templates[slot] == null || counts[slot] <= 0 && !locked[slot]) {
                    // e.g. an item of a mod that was removed
                    templates[slot] = null;
                    counts[slot] = 0;
                    locked[slot] = false;
                } else {
                    counts[slot] = Math.max(0, counts[slot]);
                    templates[slot].stackSize = 1;
                }
            }
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }
}
