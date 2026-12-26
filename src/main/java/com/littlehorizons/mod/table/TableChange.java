package com.littlehorizons.mod.table;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.BlockChangingTable;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityDiaperPail;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.items.ItemBabyPowderTin;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperBag;
import com.littlehorizons.mod.items.ItemRashCream;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * The diaper change on the changing table.
 * <ul>
 * <li>With a helper: a second player holding a fresh diaper swaps it with the one worn by the player lying on the
 * table. The lying player ends up with the fresh diaper on, the helper with the used one in the hand. Both get
 * Regeneration I and Haste I (durations in the config).
 * <li>Alone: lie down with a fresh diaper in the hand, after the self-change time the same swap happens with the
 * player's own hand, with only a fraction of the buff time (config selfChangeBuffPercent).
 * </ul>
 * Every change uses up Diaper Rash Cream or, without any, Baby Powder, and the changed player gets its rash protection.
 */
public final class TableChange {

    /** How far from the middle of the table a Diaper Pail takes the used diaper: sideways, and up or down. */
    private static final int PAIL_RANGE = 4;
    private static final int PAIL_RANGE_Y = 2;

    private TableChange() {}

    // ---- checks ----------------------------------------------------------------------------------------------

    private static boolean needsChange(Undergarment u) {
        // A Void Diaper is never full, so it can be changed as soon as it has been used.
        if (LHConfig.changeRequiresFull && !u.isUnlimited()) {
            return u.isWetFull() || u.isMessyFull();
        }
        return u.getLiquids() > 0 || u.getSolids() > 0;
    }

    private static boolean isAcceptable(ItemStack held) {
        Undergarment u = Undergarment.of(held);
        return u != null && !u.isSoaked()
            && (!LHConfig.changeNeedsFreshDiaper || (u.getLiquids() == 0 && u.getSolids() == 0));
    }

    /** What protects the skin at this change: Rash Cream or Baby Powder, and whose supplies it comes from. */
    private static final class Care {

        final EntityPlayer owner;
        final boolean cream;

        Care(EntityPlayer owner, boolean cream) {
            this.owner = owner;
            this.cream = cream;
        }
    }

    /** Rash Cream of any of the players goes before Baby Powder. Null if there is neither. */
    private static Care findCare(EntityPlayer... players) {
        for (EntityPlayer player : players) {
            if (hasCare(player, true)) return new Care(player, true);
        }
        for (EntityPlayer player : players) {
            // Creative players need no supplies, that counts as Baby Powder.
            if (player.capabilities.isCreativeMode || hasCare(player, false)) return new Care(player, false);
        }
        return null;
    }

    /** True if there is a use left in the player's main inventory, a Diaper Bag, or a nearby Diaper Shelf. */
    private static boolean hasCare(EntityPlayer player, boolean cream) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack == null) continue;
            if ((cream ? ItemRashCream.getUses(stack) : ItemBabyPowderTin.getCharges(stack)) > 0) return true;
            if (stack.getItem() instanceof ItemDiaperBag
                && (cream ? ItemDiaperBag.hasCream(stack) : ItemDiaperBag.hasPowder(stack))) return true;
        }
        return findNearbyCareShelf(player, cream) != null;
    }

    /** Takes one use from the main inventory, a Diaper Bag, or a nearby Diaper Shelf (in this order). */
    private static void consumeCare(Care care) {
        EntityPlayer player = care.owner;
        if (player.capabilities.isCreativeMode) return;
        ItemStack[] inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.length; i++) {
            ItemStack stack = inventory[i];
            if (care.cream ? ItemRashCream.consumeUse(stack) : ItemBabyPowderTin.consumeCharge(stack)) {
                if (stack.stackSize <= 0) inventory[i] = null;
                player.inventoryContainer.detectAndSendChanges();
                return;
            }
        }
        for (ItemStack stack : inventory) {
            if (stack != null && stack.getItem() instanceof ItemDiaperBag
                && (care.cream ? ItemDiaperBag.consumeCream(stack) : ItemDiaperBag.consumePowder(stack))) {
                player.inventoryContainer.detectAndSendChanges();
                return;
            }
        }
        com.littlehorizons.mod.blocks.TileEntityDiaperShelf shelf = findNearbyCareShelf(player, care.cream);
        if (shelf != null) shelf.consumeCareUse(care.cream, player);
    }

    /** Uses the cream or powder on the changed player, with the same effect as using the item by hand. */
    private static void applyCare(Care care, EntityPlayer changed) {
        consumeCare(care);
        if (care.cream) {
            Chat.flavor(changed, "message.littlehorizons.table.care.cream", ItemRashCream.applyTo(changed));
        } else if (DiaperEffects.applyPowder(changed)) {
            Chat.flavor(changed, "message.littlehorizons.table.care.powder", LHConfig.powderMinutes);
        }
    }

    /** True if the player has Wet Wipes in main inventory, a Diaper Bag, or a nearby Diaper Shelf. */
    public static boolean hasWipes(EntityPlayer player) {
        if (player == null) return false;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack == null) continue;
            if (stack.getItem() == LHItems.WET_WIPES && stack.stackSize > 0) return true;
            if (stack.getItem() instanceof ItemDiaperBag && ItemDiaperBag.hasWipes(stack)) return true;
        }
        return findNearbyShelf(player, LHItems.WET_WIPES) != null;
    }

    /** Consumes one Wet Wipe from main inventory, a Diaper Bag, or a nearby Diaper Shelf. */
    private static boolean consumeWipes(EntityPlayer player) {
        if (player == null) return false;
        ItemStack[] inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.length; i++) {
            ItemStack stack = inventory[i];
            if (stack != null && stack.getItem() == LHItems.WET_WIPES && stack.stackSize > 0) {
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0) inventory[i] = null;
                player.inventoryContainer.detectAndSendChanges();
                return true;
            }
        }
        for (ItemStack stack : inventory) {
            if (stack != null && stack.getItem() instanceof ItemDiaperBag && ItemDiaperBag.consumeWipes(stack)) {
                player.inventoryContainer.detectAndSendChanges();
                return true;
            }
        }
        com.littlehorizons.mod.blocks.TileEntityDiaperShelf shelf = findNearbyShelf(player, LHItems.WET_WIPES);
        return shelf != null && shelf.consumeOne(LHItems.WET_WIPES);
    }

    private static com.littlehorizons.mod.blocks.TileEntityDiaperShelf findNearbyCareShelf(EntityPlayer player,
        boolean cream) {
        int px = net.minecraft.util.MathHelper.floor_double(player.posX);
        int py = net.minecraft.util.MathHelper.floor_double(player.posY);
        int pz = net.minecraft.util.MathHelper.floor_double(player.posZ);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    net.minecraft.tileentity.TileEntity te = player.worldObj.getTileEntity(px + dx, py + dy, pz + dz);
                    if (te instanceof com.littlehorizons.mod.blocks.TileEntityDiaperShelf
                        && ((com.littlehorizons.mod.blocks.TileEntityDiaperShelf) te).hasCareUse(cream)) {
                        return (com.littlehorizons.mod.blocks.TileEntityDiaperShelf) te;
                    }
                }
            }
        }
        return null;
    }

    private static com.littlehorizons.mod.blocks.TileEntityDiaperShelf findNearbyShelf(EntityPlayer player,
        net.minecraft.item.Item item) {
        int px = net.minecraft.util.MathHelper.floor_double(player.posX);
        int py = net.minecraft.util.MathHelper.floor_double(player.posY);
        int pz = net.minecraft.util.MathHelper.floor_double(player.posZ);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    net.minecraft.tileentity.TileEntity te = player.worldObj.getTileEntity(px + dx, py + dy, pz + dz);
                    if (te instanceof com.littlehorizons.mod.blocks.TileEntityDiaperShelf
                        && ((com.littlehorizons.mod.blocks.TileEntityDiaperShelf) te).hasItem(item)) {
                        return (com.littlehorizons.mod.blocks.TileEntityDiaperShelf) te;
                    }
                }
            }
        }
        return null;
    }

    /** Finds a Diaper Bag in the player's inventory containing an acceptable diaper, returning {invSlot, bagSlot}. */
    private static int[] findBagDiaper(EntityPlayer player) {
        ItemStack[] inv = player.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) {
            ItemStack stack = inv[i];
            if (stack != null && stack.getItem() instanceof ItemDiaperBag) {
                int slot = ItemDiaperBag.findDiaperSlot(stack, LHConfig.changeNeedsFreshDiaper);
                if (slot >= 0) return new int[] { i, slot };
            }
        }
        return null;
    }

    /** True if the player holds a diaper or holds a Diaper Bag containing a usable diaper. */
    public static boolean hasFreshDiaperSource(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null) return false;
        if (held.getItem() instanceof ItemDiaper) return true;
        return held.getItem() instanceof ItemDiaperBag
            && ItemDiaperBag.findDiaperSlot(held, LHConfig.changeNeedsFreshDiaper) >= 0;
    }

    /**
     * Why the player cannot change themselves right now (lang key of the message), or null if it works: a fresh
     * diaper in the hand (or a Diaper Bag held in the hand with a fresh diaper inside) and a used one on.
     */
    public static String selfChangeProblem(EntityPlayer player) {
        if (LockedPants.isLocked(player)) return "message.littlehorizons.table.self.locked";
        ItemStack held = player.getHeldItem();
        boolean heldDiaper = held != null && held.getItem() instanceof ItemDiaper;
        boolean acceptableHeld = heldDiaper && isAcceptable(held);
        boolean heldBagReady = !acceptableHeld && held != null
            && held.getItem() instanceof ItemDiaperBag
            && ItemDiaperBag.findDiaperSlot(held, LHConfig.changeNeedsFreshDiaper) >= 0;
        if (!acceptableHeld && !heldBagReady) {
            return heldDiaper ? "message.littlehorizons.table.self.notfresh"
                : "message.littlehorizons.table.self.cancel";
        }
        Undergarment worn = Undergarment.worn(player);
        if (worn == null || !needsChange(worn)) return "message.littlehorizons.table.self.notneeded";
        if (findCare(player) == null) return "message.littlehorizons.table.self.needpowder";
        return null;
    }

    public static boolean canSelfChange(EntityPlayer player) {
        return selfChangeProblem(player) == null;
    }

    // ---- change by a helper ------------------------------------------------------------------------------------

    /** Server side: validates and starts a timed caretaker change (2x faster than self-change). */
    public static void tryChange(EntityPlayer lying, EntityPlayer helper) {
        if (TableLying.isHelperChanging(lying)) return;
        if (!TableLying.isHelperInRange(lying, helper)) {
            Chat.warn(helper, "message.littlehorizons.table.helper.toofar", lying.getCommandSenderName());
            return;
        }
        if (!validateHelperChange(lying, helper)) return;

        int selfSec = LHConfig.selfChangeSeconds > 0 ? LHConfig.selfChangeSeconds : 30;
        if (LHConfig.wipesSelfChangeSeconds > 0 && LHConfig.wipesSelfChangeSeconds < selfSec
            && (hasWipes(helper) || hasWipes(lying))) {
            selfSec = LHConfig.wipesSelfChangeSeconds;
        }
        int helperSec = Math.max(1, selfSec / 2);
        TableLying.startHelperChange(lying, helper, helperSec);
        lying.worldObj.playSoundAtEntity(lying, LHSounds.CRINKLE, 1.2F, 1.0F);
        Chat.flavor(lying, "message.littlehorizons.table.lying.start", helper.getCommandSenderName());
        Chat.flavor(helper, "message.littlehorizons.table.helper.start", lying.getCommandSenderName());
    }

    /** Server side: completes the timed caretaker change after the timer expires. */
    public static void finishHelperChange(EntityPlayer lying, EntityPlayer helper) {
        if (!validateHelperChange(lying, helper)) return;
        String lyingName = lying.getCommandSenderName();
        Care care = findCare(helper, lying);

        swapDiapers(lying, helper);
        boolean unlocked = LockedPants.release(lying, helper);
        applyCare(care, lying);
        boolean usedWipes = consumeWipes(helper) || consumeWipes(lying);
        int buffPct = usedWipes ? 100 + LHConfig.wipesBuffBonus : 100;
        giveBuffs(lying, buffPct);
        giveBuffs(helper, buffPct);
        Progress.helperChange(lying, helper);
        applyMobileBonus(lying);
        lying.worldObj.playSoundAtEntity(lying, LHSounds.CRINKLE, 1.0F, 1.0F);

        int variant = 1 + lying.getRNG()
            .nextInt(2);
        Chat.flavor(lying, "message.littlehorizons.table.changed." + variant, helper.getCommandSenderName());
        Chat.flavor(helper, "message.littlehorizons.table.helper." + variant, lyingName);
        if (unlocked) {
            Chat.flavor(lying, "message.littlehorizons.lockable_pants.unlocked", helper.getCommandSenderName());
            Chat.flavor(helper, "message.littlehorizons.lockable_pants.unlocked.helper", lyingName);
        }
        TableLying.stop(lying, true);
    }

    private static boolean validateHelperChange(EntityPlayer lying, EntityPlayer helper) {
        String lyingName = lying.getCommandSenderName();
        boolean locked = LockedPants.isLocked(lying);
        if (locked && (lying == helper || helper instanceof FakePlayer)) return false;
        ItemStack held = helper.getHeldItem();
        boolean heldDiaper = held != null && held.getItem() instanceof ItemDiaper;
        boolean acceptableHeld = heldDiaper && isAcceptable(held);
        int[] bagSource = acceptableHeld ? null : findBagDiaper(helper);
        if (!acceptableHeld && bagSource == null) {
            Chat.warn(
                helper,
                heldDiaper ? "message.littlehorizons.table.notfresh" : "message.littlehorizons.table.needdiaper",
                lyingName);
            return false;
        }
        // Locked pants always open with a change, even over a clean diaper: there is no other way out of them.
        Undergarment worn = Undergarment.worn(lying);
        if (worn == null && !locked) {
            Chat.warn(helper, "message.littlehorizons.table.notwearing", lyingName);
            return false;
        }
        if (!locked && !needsChange(worn)) {
            Chat.warn(helper, "message.littlehorizons.table.stillfresh", lyingName);
            return false;
        }
        if (findCare(helper, lying) == null) {
            Chat.warn(helper, "message.littlehorizons.table.needpowder", lyingName);
            return false;
        }
        return true;
    }

    // ---- change alone ------------------------------------------------------------------------------------------

    /** Server side: the self-change time is up. Checks everything again, the player may have moved things around. */
    public static void selfChange(EntityPlayer player) {
        String problem = selfChangeProblem(player);
        if (problem != null) {
            Chat.warn(player, problem);
            return; // keeps lying, a helper can still come
        }
        Care care = findCare(player);
        swapDiapers(player, player);
        applyCare(care, player);
        boolean usedWipes = consumeWipes(player);
        int buffPct = LHConfig.selfChangeBuffPercent;
        if (usedWipes) buffPct = buffPct * (100 + LHConfig.wipesBuffBonus) / 100;
        giveBuffs(player, buffPct);
        Progress.grant(player, LHAchievement.FRESH_START);
        applyMobileBonus(player);
        player.worldObj.playSoundAtEntity(player, LHSounds.CRINKLE, 1.0F, 1.0F);
        int variant = 1 + player.getRNG()
            .nextInt(2);
        Chat.flavor(player, "message.littlehorizons.table.self.done." + variant);
        TableLying.stop(player, true);
    }

    // ---- shared ------------------------------------------------------------------------------------------------

    /**
     * The fresh diaper from the giver's hand (or Diaper Bag) goes onto the lying player, the used one into a nearby
     * Diaper Pail, else back into the giver's hand or that same Diaper Bag slot. For a self-change both are the same
     * player.
     */
    private static void swapDiapers(EntityPlayer lying, EntityPlayer giver) {
        ItemStack worn = lying.inventory.armorInventory[1];
        LockedPants.unmark(worn);
        // A used diaper goes into a Diaper Pail near the table, everything else back to the giver as "used".
        TileEntityDiaperPail pail = findNearbyPail(lying, worn);
        ItemStack used = pail == null ? worn : null;
        ItemStack held = giver.getHeldItem();
        if (held != null && held.getItem() instanceof ItemDiaper && isAcceptable(held)) {
            ItemStack fresh = held.copy();
            fresh.stackSize = 1;
            lying.inventory.armorInventory[1] = fresh;
            boolean storedInBag = lying == giver && storeInAnyBag(giver, used);
            if (held.stackSize <= 1) {
                giver.inventory.setInventorySlotContents(giver.inventory.currentItem, storedInBag ? null : used);
            } else {
                held.stackSize--;
                if (!storedInBag && used != null) {
                    if (giver.inventory.getFirstEmptyStack() < 0 || !giver.inventory.addItemStackToInventory(used)) {
                        giver.entityDropItem(used, 0.5F);
                    }
                }
            }
        } else if (held != null && held.getItem() instanceof ItemDiaperBag
            && ItemDiaperBag.findDiaperSlot(held, LHConfig.changeNeedsFreshDiaper) >= 0) {
                int bagSlot = ItemDiaperBag.findDiaperSlot(held, LHConfig.changeNeedsFreshDiaper);
                ItemStack fresh = ItemDiaperBag.swapDiaper(held, bagSlot, used, giver);
                if (fresh == null) return;
                lying.inventory.armorInventory[1] = fresh;
            } else {
                int[] bagSource = findBagDiaper(giver);
                if (bagSource == null) return;
                ItemStack bag = giver.inventory.mainInventory[bagSource[0]];
                ItemStack fresh = ItemDiaperBag.swapDiaper(bag, bagSource[1], used, giver);
                if (fresh == null) return;
                lying.inventory.armorInventory[1] = fresh;
            }
        if (pail != null) {
            tossIntoPail(pail, worn, giver);
            Progress.grant(lying, LHAchievement.NOTHING_BUT_NET);
        }
        lying.inventoryContainer.detectAndSendChanges();
        giver.inventoryContainer.detectAndSendChanges();
        Metabolism.calmAfterChange(lying); // accident / relief end with the change
    }

    /**
     * The nearest Diaper Pail with a free slot at most 4 blocks beside and 2 blocks above or below the table, or null.
     * Only for used diapers, and never for a Void Diaper (the pail does not take it).
     */
    private static TileEntityDiaperPail findNearbyPail(EntityPlayer lying, ItemStack worn) {
        Undergarment u = Undergarment.of(worn);
        if (u == null || u.isUnlimited() || (u.getLiquids() <= 0 && u.getSolids() <= 0)) return null;
        TableLying.State table = TableLying.getState(lying);
        if (table == null) return null;
        World world = lying.worldObj;
        TileEntityDiaperPail nearest = null;
        double best = Double.MAX_VALUE;
        int x0 = MathHelper.floor_double(table.centerX - PAIL_RANGE);
        int x1 = MathHelper.floor_double(table.centerX + PAIL_RANGE);
        int z0 = MathHelper.floor_double(table.centerZ - PAIL_RANGE);
        int z1 = MathHelper.floor_double(table.centerZ + PAIL_RANGE);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = table.y - PAIL_RANGE_Y; y <= table.y + PAIL_RANGE_Y; y++) {
                    if (!world.blockExists(x, y, z) || world.getBlock(x, y, z) != LHBlocks.DIAPER_PAIL) continue;
                    TileEntity te = world.getTileEntity(x, y, z);
                    if (!(te instanceof TileEntityDiaperPail) || !((TileEntityDiaperPail) te).hasFreeSlot()) continue;
                    double dx = x + 0.5 - table.centerX;
                    double dy = y - table.y;
                    double dz = z + 0.5 - table.centerZ;
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance < best) {
                        best = distance;
                        nearest = (TileEntityDiaperPail) te;
                    }
                }
            }
        }
        return nearest;
    }

    private static void tossIntoPail(TileEntityDiaperPail pail, ItemStack worn, EntityPlayer giver) {
        String name = worn.getDisplayName();
        pail.tryInsert(worn.copy());
        giver.worldObj
            .playSoundEffect(pail.xCoord + 0.5D, pail.yCoord + 0.5D, pail.zCoord + 0.5D, "random.click", 0.5F, 1.2F);
        Chat.flavor(giver, "message.littlehorizons.pail.auto", name);
    }

    private static boolean storeInAnyBag(EntityPlayer player, ItemStack used) {
        if (used == null) return false;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack.getItem() instanceof ItemDiaperBag && ItemDiaperBag.tryStore(stack, used)) {
                return true;
            }
        }
        return false;
    }

    private static void giveBuffs(EntityPlayer player, int percent) {
        int regen = LHConfig.changeRegenMinutes * 60 * 20 * percent / 100;
        int haste = LHConfig.changeHasteMinutes * 60 * 20 * percent / 100;
        if (regen > 0) player.addPotionEffect(new PotionEffect(Potion.regeneration.id, regen, 0));
        if (haste > 0) player.addPotionEffect(new PotionEffect(Potion.digSpeed.id, haste, 0));
    }

    /** If a Baby Mobile hangs above the Changing Table, grants Speed I for 15 minutes ("nimble pup") + chime. */
    private static void applyMobileBonus(EntityPlayer player) {
        TableLying.State table = TableLying.getState(player);
        if (table == null) return;
        // Measured from both halves of the table. The player lies exactly on the border between them, so the player's
        // own block position would be the head or the foot part depending on the facing.
        int footX = table.x - BlockChangingTable.DX[table.facing & 3];
        int footZ = table.z - BlockChangingTable.DZ[table.facing & 3];
        if (!hasMobileAbove(player.worldObj, table.x, table.y, table.z)
            && !hasMobileAbove(player.worldObj, footX, table.y, footZ)) return;
        player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 15 * 60 * 20, 0));
        player.worldObj.playSoundAtEntity(player, "note.harp", 0.7F, 1.25F);
        Chat.flavor(player, "message.littlehorizons.mobile.buff");
        Progress.grant(player, LHAchievement.UNDER_THE_STARS);
    }

    /** True if a Baby Mobile hangs 1 to 4 blocks above this block, at most 2 blocks to the side. */
    private static boolean hasMobileAbove(World world, int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 4; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (world.getBlock(x + dx, y + dy, z + dz) == LHBlocks.BABY_MOBILE) return true;
                }
            }
        }
        return false;
    }
}
