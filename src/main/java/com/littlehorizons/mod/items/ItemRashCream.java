package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Soothing Diaper Rash Cream (32 uses). Right-click while wearing a diaper to heal 2 hearts, grant brief Regeneration,
 * and protect against diaper rash for much longer than Baby Powder.
 */
public class ItemRashCream extends Item {

    public static final int MAX_USES = 32;

    public ItemRashCream() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".rash_cream");
        setTextureName(LittleHorizonsMod.MODID + ":rash_cream");
        setMaxStackSize(1);
        setMaxDamage(MAX_USES);
        setNoRepair();
        setCreativeTab(ItemDiaper.TAB);
    }

    public static int getUses(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemRashCream)) return 0;
        return Math.max(0, MAX_USES - stack.getItemDamage());
    }

    /** Takes one use. The last one empties the stack (size 0), the caller has to clear the slot then. */
    public static boolean consumeUse(ItemStack stack) {
        if (getUses(stack) <= 0) return false;
        // damageItem() would allow one use more than MAX_USES, so the last use is handled here.
        if (getUses(stack) == 1) {
            stack.stackSize--;
        } else {
            stack.setItemDamage(stack.getItemDamage() + 1);
        }
        return true;
    }

    /** Server side: rash protection, 2 hearts and brief Regeneration. Returns the minutes of protection. */
    public static int applyTo(EntityPlayer player) {
        int minutes = Math.max(1, LHConfig.rashCreamMinutes);
        DiaperEffects.applyRashProtection(player, minutes, DiaperEffects.PROTECT_CREAM);
        player.heal(4.0F);
        Progress.grant(player, LHAchievement.SWEET_RELIEF);
        player.addPotionEffect(new PotionEffect(Potion.regeneration.id, 100, 0));
        return minutes;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (Undergarment.worn(player) == null) {
            Chat.warn(player, "message.littlehorizons.cream.nodiaper");
            return stack;
        }
        int minutes = applyTo(player);
        world.playSoundAtEntity(player, "mob.slime.small", 0.5F, 1.3F);
        Chat.flavor(player, "message.littlehorizons.cream.used", minutes);
        if (!player.capabilities.isCreativeMode) {
            consumeUse(stack);
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.littlehorizons.tin.uses",
                Math.max(0, MAX_USES - stack.getItemDamage()),
                MAX_USES));
        tooltip.add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons.cream", LHConfig.rashCreamMinutes));
    }
}
