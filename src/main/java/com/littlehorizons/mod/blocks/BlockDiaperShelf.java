package com.littlehorizons.mod.blocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperPack;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2x2 drawer-like Diaper Shelf. Right-click with a clean diaper or care supply to store up to 64 per compartment;
 * left-click a quadrant to grab 1 fresh item (sneak-left-click for a stack). Sneak-right-click with an empty hand opens
 * a text box to name the shelf (shown on the top bar, kept on the item when broken). Right-click a compartment with a
 * Drawer Key (Storage Drawers) to lock it to its item. Nearby Changing Tables also pull
 * Baby Powder and Wet Wipes automatically from the shelf. Block metadata and item damage are the color, see
 * {@link #dyeIndex}.
 */
public class BlockDiaperShelf extends BlockContainer {

    public static final int COLORS = 16;
    private static final int BROWN = 12;

    /**
     * Wool/dye index of a shelf color, and the other way round. It is the usual wool order, only White and Brown are
     * swapped: 0 has to stay natural wood (dyed with Brown Dye) because all shelves were 0 before there were colors.
     */
    public static int dyeIndex(int meta) {
        int m = meta & 15;
        return m == 0 ? BROWN : m == BROWN ? 0 : m;
    }

    public BlockDiaperShelf() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".diaper_shelf");
        setHardness(1.5F);
        setResistance(5.0F);
        setStepSound(soundTypeWood);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityDiaperShelf();
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 15;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < COLORS; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("planks_oak");
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 2.5D) & 3;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityDiaperShelf) {
            ((TileEntityDiaperShelf) te).facing = facing;
            String label = ItemDiaperShelf.getLabel(stack);
            if (!label.isEmpty()) ((TileEntityDiaperShelf) te).setLabel(label);
            te.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    private static final class ClickState {

        final String posKey;
        final long timeMs;

        ClickState(String posKey, long timeMs) {
            this.posKey = posKey;
            this.timeMs = timeMs;
        }
    }

    private static final Map<EntityPlayer, ClickState> LAST_CLICK = new WeakHashMap<EntityPlayer, ClickState>();
    private static final long DOUBLE_CLICK_WINDOW_MS = 350L;

    /** Server side: the shelf (see {@link #posKey}) whose label box a player has opened. */
    private static final Map<EntityPlayer, String> LABEL_OPEN = new WeakHashMap<EntityPlayer, String>();

    /** The server has stopped. */
    public static void clear() {
        LAST_CLICK.clear();
        LABEL_OPEN.clear();
        PENDING_LABELS.clear();
    }

    /**
     * True once per opened label box. The server only gets to know of the box if the click on the shelf was allowed, so
     * a claim protection also covers the label.
     */
    public static boolean finishLabel(EntityPlayer player, int x, int y, int z) {
        return posKey(player.worldObj, x, y, z).equals(LABEL_OPEN.remove(player));
    }

    public static void cancelLabel(EntityPlayer player, int x, int y, int z) {
        String key = posKey(player.worldObj, x, y, z);
        if (key.equals(LABEL_OPEN.get(player))) LABEL_OPEN.remove(player);
    }

    /** Returns true if {@code side} is the open front face of the shelf for the given {@code facing}. */
    public static boolean isFrontSide(int facing, int side) {
        switch (facing & 3) {
            case 0:
                return side == 3; // south (+Z)
            case 1:
                return side == 4; // west (-X)
            case 2:
                return side == 2; // north (-Z)
            default:
                return side == 5; // east (+X)
        }
    }

    /** True if the block is a Diaper Shelf and {@code side} is its front face. */
    public static boolean isShelfFront(World world, int x, int y, int z, int side) {
        if (world == null || !(world.getBlock(x, y, z) instanceof BlockDiaperShelf)) return false;
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityDiaperShelf && isFrontSide(((TileEntityDiaperShelf) te).facing, side);
    }

    /** Maps click coordinates on the shelf face to compartment 0 (TL), 1 (TR), 2 (BL), 3 (BR). */
    private static int hitToSlot(int facing, float hitX, float hitY, float hitZ) {
        float horiz;
        switch (facing & 3) {
            case 0: // facing south (+Z)
                horiz = hitX;
                break;
            case 1: // facing west (-X)
                horiz = hitZ;
                break;
            case 2: // facing north (-Z)
                horiz = 1.0F - hitX;
                break;
            default: // facing east (+X)
                horiz = 1.0F - hitZ;
                break;
        }
        int col = horiz < 0.5F ? 0 : 1;
        int row = hitY >= 0.5F ? 0 : 1;
        return row * 2 + col;
    }

    /**
     * Storage Drawers 2x2 right-click: insert held item into clicked compartment, or double-right-click to insert all
     * matching items from inventory.
     */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityDiaperShelf)) return false;
        TileEntityDiaperShelf shelf = (TileEntityDiaperShelf) te;
        // Sneak + right-click (empty hand, any face): open the label text box
        if (player.isSneaking() && player.getHeldItem() == null) {
            if (world.isRemote) LittleHorizonsMod.proxy.openShelfLabelGui(x, y, z, shelf.getLabel());
            else LABEL_OPEN.put(player, posKey(world, x, y, z));
            return true;
        }
        if (!isFrontSide(shelf.facing, side)) return false;
        if (world.isRemote) return true;

        if (isDrawerKey(player.getHeldItem())) {
            toggleLock(shelf, hitToSlot(shelf.facing, hitX, hitY, hitZ), player);
            return true;
        }

        long now = System.currentTimeMillis();
        String key = posKey(world, x, y, z);
        ClickState prev = LAST_CLICK.put(player, new ClickState(key, now));
        boolean doubleClick = prev != null && key.equals(prev.posKey) && (now - prev.timeMs) <= DOUBLE_CLICK_WINDOW_MS;

        if (doubleClick) {
            int moved = shelf.insertAllMatching(player);
            if (moved > 0) {
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.pop", 0.5F, 1.25F);
                Chat.flavor(player, "message.littlehorizons.shelf.stored_all", moved);
            }
            return true;
        }

        ItemStack held = player.getHeldItem();
        if (held != null && TileEntityDiaperShelf.isItemAllowed(held)) {
            int slot = hitToSlot(shelf.facing, hitX, hitY, hitZ);
            String name = held.getDisplayName();
            int moved = shelf.insert(held, slot);
            if (moved > 0) {
                if (held.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }
                player.inventoryContainer.detectAndSendChanges();
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.pop", 0.5F, 1.2F);
                Chat.flavor(player, "message.littlehorizons.shelf.stored", moved, name);
            } else {
                if (held.getItem() instanceof ItemDiaperPack) {
                    Chat.warn(player, "message.littlehorizons.shelf.pack_full", ItemDiaperPack.getLeft(held));
                } else {
                    Chat.warn(player, "message.littlehorizons.shelf.full");
                }
            }
            return true;
        }
        if (held != null) Chat.warn(player, "message.littlehorizons.shelf.not_allowed", held.getDisplayName());
        return true;
    }

    /** True for the Drawer Key of Storage Drawers (soft dependency), not for its other keys. */
    private static boolean isDrawerKey(ItemStack stack) {
        if (stack == null) return false;
        Item key = GameRegistry.findItem("StorageDrawers", "upgradeLock");
        return key != null && stack.getItem() == key;
    }

    /** Drawer Key: the compartment keeps its item type when it runs empty, or no longer does. */
    private static void toggleLock(TileEntityDiaperShelf shelf, int slot, EntityPlayer player) {
        ItemStack tmpl = shelf.getTemplate(slot);
        if (tmpl == null || !shelf.toggleLock(slot)) {
            Chat.warn(player, "message.littlehorizons.shelf.lock_empty");
            return;
        }
        boolean locked = shelf.isLocked(slot);
        shelf.getWorldObj()
            .playSoundEffect(
                shelf.xCoord + 0.5,
                shelf.yCoord + 0.5,
                shelf.zCoord + 0.5,
                "random.click",
                0.3F,
                locked ? 0.6F : 0.5F);
        Chat.flavor(
            player,
            locked ? "message.littlehorizons.shelf.locked" : "message.littlehorizons.shelf.unlocked",
            tmpl.getDisplayName());
    }

    /** Storage Drawers 2x2 left-click: take 1 item (or 1 full stack while sneaking) from the clicked compartment. */
    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityDiaperShelf)) return;
        TileEntityDiaperShelf shelf = (TileEntityDiaperShelf) te;

        // Raytrace player look vector against this block to determine exact face and quadrant
        Vec3 start = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 end = start.addVector(look.xCoord * 6.0D, look.yCoord * 6.0D, look.zCoord * 6.0D);
        MovingObjectPosition mop = collisionRayTrace(world, x, y, z, start, end);
        if (mop == null || !isFrontSide(shelf.facing, mop.sideHit)) return;

        float hitX = (float) (mop.hitVec.xCoord - x);
        float hitY = (float) (mop.hitVec.yCoord - y);
        float hitZ = (float) (mop.hitVec.zCoord - z);
        int slot = hitToSlot(shelf.facing, hitX, hitY, hitZ);
        ItemStack tmpl = shelf.getTemplate(slot);
        if (tmpl == null) return;

        int want = player.isSneaking() ? Math.max(1, tmpl.getMaxStackSize()) : 1;
        ItemStack out = shelf.extractFromSlot(slot, want);
        if (out != null) {
            // Prefer the currently selected hotbar slot if it is empty, otherwise the first free slot.
            int cur = player.inventory.currentItem;
            if (player.inventory.mainInventory[cur] == null) {
                player.inventory.mainInventory[cur] = out;
            } else if (!player.inventory.addItemStackToInventory(out)) {
                player.entityDropItem(out, 0.5F);
            }
            player.inventoryContainer.detectAndSendChanges();
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.pop", 0.5F, 0.95F);
            Chat.flavor(player, "message.littlehorizons.shelf.took", out.getDisplayName());
        }
    }

    /** Labels of shelves broken by a player, kept until getDrops runs (the tile entity is already gone by then). */
    private static final Map<String, String> PENDING_LABELS = new HashMap<String, String>();
    /** The tick that {@link #PENDING_LABELS} belong to; a later shelf at the same place must not get an old label. */
    private static long pendingTick;

    private static String posKey(World world, int x, int y, int z) {
        return world.provider.dimensionId + ":" + x + ":" + y + ":" + z;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = super.getDrops(world, x, y, z, meta, fortune);
        String label = PENDING_LABELS.remove(posKey(world, x, y, z));
        if (world.getTotalWorldTime() != pendingTick) label = null;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityDiaperShelf) label = ((TileEntityDiaperShelf) te).getLabel();
        if (label != null && !label.isEmpty()) {
            Item self = Item.getItemFromBlock(this);
            for (ItemStack drop : drops) {
                if (drop != null && drop.getItem() == self) ItemDiaperShelf.setLabel(drop, label);
            }
        }
        return drops;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityDiaperShelf && !world.isRemote) {
            TileEntityDiaperShelf shelf = (TileEntityDiaperShelf) te;
            shelf.settle();
            if (world.getTotalWorldTime() != pendingTick) {
                PENDING_LABELS.clear();
                pendingTick = world.getTotalWorldTime();
            }
            String key = posKey(world, x, y, z);
            if (shelf.getLabel()
                .isEmpty()) PENDING_LABELS.remove(key);
            else PENDING_LABELS.put(key, shelf.getLabel());
            for (int i = 0; i < TileEntityDiaperShelf.SLOTS; i++) {
                ItemStack tmpl = shelf.getTemplate(i);
                int remaining = shelf.getCount(i);
                if (tmpl == null || remaining <= 0) continue;
                int maxStack = Math.max(1, tmpl.getMaxStackSize());
                while (remaining > 0) {
                    int drop = Math.min(maxStack, remaining);
                    ItemStack s = tmpl.copy();
                    s.stackSize = drop;
                    world.spawnEntityInWorld(new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, s));
                    remaining -= drop;
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
