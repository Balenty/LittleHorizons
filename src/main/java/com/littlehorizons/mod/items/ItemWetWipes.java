package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Disposable Wet Wipes: right-click to clean up the soiled-pants slowdown after an unprotected accident, right-click a
 * Urine Puddle to wipe it up in an emergency, or keep in inventory / Diaper Bag so the Changing Table automatically
 * uses one for longer Regeneration &amp; Haste buffs.
 */
public class ItemWetWipes extends Item {

    public ItemWetWipes() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".wet_wipes");
        setTextureName(LittleHorizonsMod.MODID + ":wet_wipes");
        setMaxStackSize(64);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.getBlock(x, y, z) == LHBlocks.URINE_PUDDLE) {
            if (!world.isRemote) {
                world.setBlockToAir(x, y, z);
                Progress.grant(player, LHAchievement.SQUEAKY_CLEAN);
                world.playSoundEffect(x + 0.5D, y + 0.1D, z + 0.5D, "step.cloth", 0.7F, 1.15F);
                if (!player.capabilities.isCreativeMode) stack.stackSize--;
            }
            return true;
        }
        return false;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (DiaperEffects.clearSoiledPants(player)) {
            world.playSoundAtEntity(player, "step.cloth", 0.7F, 1.1F);
            Chat.flavor(player, "message.littlehorizons.wipes.cleaned");
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        } else {
            Chat.warn(player, "message.littlehorizons.wipes.nothing");
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.wipes.1"));
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.littlehorizons.wipes.2",
                LHConfig.wipesSelfChangeSeconds,
                LHConfig.wipesBuffBonus));
    }
}
