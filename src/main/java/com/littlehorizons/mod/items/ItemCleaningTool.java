package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.blocks.BlockUrinePuddle;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A reusable wiping tool (Rag or Mop) that cleans up {@link LHBlocks#URINE_PUDDLE}. The number of wiped puddles
 * is stored directly in the item damage value (0 = 100% clean, maxDamage = 0% left / completely soaked). At 0% the
 * tool is NOT destroyed; it simply cannot wipe more puddles until washed in a cauldron, Ore Washer, Simple Washer, or
 * spun clean in a Centrifuge (which also recovers Ammonia).
 */
public class ItemCleaningTool extends Item {

    public ItemCleaningTool(String key, int capacity) {
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setTextureName(LittleHorizonsMod.MODID + ":" + key);
        setMaxStackSize(1);
        setMaxDamage(Math.max(1, capacity));
        setHarvestLevel(BlockUrinePuddle.HARVEST_TOOL, 0);
        setNoRepair();
        setCreativeTab(ItemDiaper.TAB);
    }

    /** Only counts as able to harvest Urine Puddles while it is not completely soaked (0%). */
    @Override
    public int getHarvestLevel(ItemStack stack, String toolClass) {
        if (BlockUrinePuddle.HARVEST_TOOL.equals(toolClass)) {
            return isFull(stack) ? -1 : 0;
        }
        return super.getHarvestLevel(stack, toolClass);
    }

    /** Number of puddles currently soaked into this tool (0..maxDamage). */
    public static int soaked(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemCleaningTool)) return 0;
        return Math.max(0, Math.min(stack.getMaxDamage(), stack.getItemDamage()));
    }

    public static boolean isFull(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemCleaningTool && soaked(stack) >= stack.getMaxDamage();
    }

    public static boolean isClean(ItemStack stack) {
        return soaked(stack) <= 0;
    }

    /** Resets the tool back to 100% clean. Returns false if it was already clean. */
    public static boolean clean(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemCleaningTool)) return false;
        if (soaked(stack) <= 0) return false;
        stack.setItemDamage(0);
        return true;
    }

    /**
     * Wipes the urine puddle at (x, y, z) if one is there. Called on both right-click (onItemUse) and left-click
     * (LHEvents#onInteract). Returns true if the target was a urine puddle.
     */
    public static boolean tryWipe(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        if (world.getBlock(x, y, z) != LHBlocks.URINE_PUDDLE) return false;
        if (world.isRemote) return true;
        if (isFull(stack)) {
            Chat.warn(player, "message.littlehorizons.cleaning.full", stack.getDisplayName());
            return true;
        }
        world.setBlockToAir(x, y, z);
        Progress.grant(player, LHAchievement.SQUEAKY_CLEAN);
        world.playSoundAtEntity(player, "game.player.swim.splash", 0.35F, 1.3F + world.rand.nextFloat() * 0.2F);
        int next = soaked(stack) + 1;
        stack.setItemDamage(next); // never breaks at maxDamage
        if (next >= stack.getMaxDamage()) {
            Chat.warn(player, "message.littlehorizons.cleaning.now_full", stack.getDisplayName());
        }
        return true;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return tryWipe(stack, player, world, x, y, z);
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        int max = stack.getMaxDamage();
        int used = soaked(stack);
        int remaining = Math.max(0, max - used);
        int percent = max > 0 ? Math.round(remaining * 100.0F / max) : 0;
        if (used >= max) {
            tooltip.add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons.cleaning.full", used, max));
        } else {
            tooltip.add(
                StatCollector.translateToLocalFormatted("tooltip.littlehorizons.cleaning.status", percent, used, max));
        }
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.cleaning.wash"));
    }
}
