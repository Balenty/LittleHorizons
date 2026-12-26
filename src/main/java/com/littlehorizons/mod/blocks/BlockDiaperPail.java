package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.gui.LHGuiHandler;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperBag;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 18-slot Diaper Pail. Right-clicking with a used diaper, stained Underpad, or Feces tosses it straight into the pail;
 * right-clicking with a Diaper Bag transfers all used diapers from the bag into the pail. Otherwise opens its 18-slot
 * inventory. Supports hoppers and GregTech pipes.
 */
public class BlockDiaperPail extends BlockContainer {

    /** Set by the client proxy. */
    public static int renderId = -1;

    /** Free space around the pail, and its height. */
    public static final float EDGE = 0.1875F;
    public static final float HEIGHT = 0.875F;

    @SideOnly(Side.CLIENT)
    private IIcon topIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomIcon;

    public BlockDiaperPail() {
        super(Material.iron);
        setBlockName(LittleHorizonsMod.MODID + ".diaper_pail");
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(soundTypeMetal);
        setBlockBounds(EDGE, 0.0F, EDGE, 1.0F - EDGE, HEIGHT, 1.0F - EDGE);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityDiaperPail();
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    /** The Playmat or Underpad underneath stays. */
    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        int mat = MatDecor.takeMat(world, x, y, z);
        boolean removed = super.removedByPlayer(world, player, x, y, z, willHarvest);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        int mat = MatDecor.takeMat(world, x, y, z);
        super.onBlockExploded(world, x, y, z, explosion);
        MatDecor.restore(world, x, y, z, mat);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        MatDecor.checkMatSupport(world, x, y, z);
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
        blockIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":diaper_pail_side");
        topIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":diaper_pail_top");
        bottomIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":diaper_pail_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return topIcon != null ? topIcon : blockIcon;
        if (side == 0) return bottomIcon != null ? bottomIcon : blockIcon;
        return blockIcon;
    }

    private static boolean isQuickTossItem(ItemStack stack) {
        if (stack == null) return false;
        Undergarment u = Undergarment.of(stack);
        if (u != null) return !u.isUnlimited() && (u.getLiquids() > 0 || u.getSolids() > 0);
        if (stack.getItem() == Item.getItemFromBlock(LHBlocks.UNDERPAD)) return stack.getItemDamage() > 0;
        return stack.getItem() == LHItems.FECES;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityDiaperPail)) return true;
        TileEntityDiaperPail pail = (TileEntityDiaperPail) te;

        ItemStack held = player.getHeldItem();
        if (!player.isSneaking() && held != null && held.getItem() instanceof ItemDiaperBag) {
            ItemStack[] bagItems = ItemDiaperBag.readContents(held);
            int foundUsed = 0;
            int moved = 0;
            for (int i = 0; i < bagItems.length; i++) {
                ItemStack s = bagItems[i];
                Undergarment u = Undergarment.of(s);
                if (u == null || u.isUnlimited() || (u.getLiquids() <= 0 && u.getSolids() <= 0)) continue;
                foundUsed++;
                if (pail.tryInsert(s)) {
                    if (s.stackSize <= 0) bagItems[i] = null;
                    moved++;
                }
            }
            if (moved > 0) {
                ItemDiaperBag.writeContents(held, bagItems);
                player.inventoryContainer.detectAndSendChanges();
                world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.click", 0.5F, 1.2F);
                Chat.flavor(player, "message.littlehorizons.pail.bag_tossed", moved);
                Progress.grant(player, LHAchievement.STRAIGHT_TO_THE_PAIL);
                return true;
            }
            if (foundUsed > 0) {
                Chat.warn(player, "message.littlehorizons.pail.full");
                return true;
            }
        }
        if (!player.isSneaking() && isQuickTossItem(held)) {
            String name = held.getDisplayName();
            if (pail.tryInsert(held)) {
                if (held.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }
                player.inventoryContainer.detectAndSendChanges();
                world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.click", 0.5F, 1.2F);
                Chat.flavor(player, "message.littlehorizons.pail.tossed", name);
                Progress.grant(player, LHAchievement.STRAIGHT_TO_THE_PAIL);
            } else {
                Chat.warn(player, "message.littlehorizons.pail.full");
            }
            return true;
        }

        player.openGui(LittleHorizonsMod.instance, LHGuiHandler.GUI_DIAPER_PAIL, world, x, y, z);
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityDiaperPail && !world.isRemote) {
            TileEntityDiaperPail pail = (TileEntityDiaperPail) te;
            for (int i = 0; i < pail.getSizeInventory(); i++) {
                ItemStack s = pail.getStackInSlot(i);
                if (s == null) continue;
                world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, s.copy()));
            }
        }
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }
}
