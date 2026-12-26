package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Preserves the Underpad's stain metadata (0..3) when broken and re-placed, and shows stain status in the tooltip.
 * Sneak +
 * right-click with a clean pad on something that stands on a stained one swaps the two.
 */
public class ItemUnderpad extends ItemBlock {

    public ItemUnderpad(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return Math.max(0, Math.min(BlockUnderpad.MAX_STAIN, damage));
    }

    /** Position of the Underpad under the clicked furniture or decoration, the more stained one of two, or null. */
    private static int[] padUnder(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == LHBlocks.UNDERPAD) return null;
        if (block == LHBlocks.HIGH_CHAIR_TOP) y--;
        int stain = MatDecor.stainAt(world, x, y, z);
        if (block instanceof MatFurniture.TwoHalves) {
            int[] other = MatFurniture.otherHalf(world, block, x, y, z);
            if (other != null && MatDecor.stainAt(world, other[0], y, other[1]) > stain) {
                return new int[] { other[0], y, other[1] };
            }
        }
        return stain >= 0 ? new int[] { x, y, z } : null;
    }

    /**
     * Sneaking, because most of these blocks already have a function for the plain right-click. On something with an
     * Underpad this never places the pad next to it, otherwise a held mouse button would do so after the swap.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        int[] pad = player.isSneaking() ? padUnder(world, x, y, z) : null;
        if (pad == null) return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        int stain = MatDecor.stainAt(world, pad[0], pad[1], pad[2]);
        if (stain <= 0 || stack.stackSize <= 0
            || getMetadata(stack.getItemDamage()) != 0
            || !player.canPlayerEdit(x, y, z, side, stack)
            || !player.canPlayerEdit(pad[0], pad[1], pad[2], side, stack)) return false;
        if (world.isRemote) return true; // the server swaps and syncs
        MatDecor.setStain(world, pad[0], pad[1], pad[2], 0);
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "step.cloth", 0.8F, 1.0F);
        if (player.capabilities.isCreativeMode) return true; // like breaking it: no item
        if (stack.stackSize == 1) {
            stack.setItemDamage(stain); // the stained pad takes the place in the hand
            return true;
        }
        stack.stackSize--;
        ItemStack used = new ItemStack(this, 1, stain);
        if (!player.inventory.addItemStackToInventory(used)) player.entityDropItem(used, 0.5F);
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    /** Client check before the click is sent. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return player.isSneaking() && padUnder(world, x, y, z) != null
            || super.func_150936_a(world, x, y, z, side, player, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        int stain = getMetadata(stack.getItemDamage());
        if (stain <= 0) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.underpad.clean"));
        } else {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.underpad.stained",
                    stain,
                    BlockUnderpad.MAX_STAIN));
        }
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.underpad.swap"));
    }
}
