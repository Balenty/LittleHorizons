package com.littlehorizons.mod.items;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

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
 * and protect against diaper rash for much longer than Baby Powder. Using it by hand has a cooldown, so that it is no
 * instant healing in a fight.
 */
public class ItemRashCream extends Item {

    public static final int MAX_USES = 32;
    public static final int COOLDOWN_SECONDS = 10;

    /** Server side: world time of a player's last use by hand. */
    private static final Map<EntityPlayer, Long> LAST_USE = new WeakHashMap<EntityPlayer, Long>();
    /** Server side: world time of a player's last cooldown message; a held mouse button would repeat it. */
    private static final Map<EntityPlayer, Long> LAST_HINT = new WeakHashMap<EntityPlayer, Long>();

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
        long now = world.getTotalWorldTime();
        long left = ticksLeft(LAST_USE, player, now, COOLDOWN_SECONDS * 20);
        if (left > 0) {
            // Not right after the use itself, and at most every 2 seconds.
            if (left <= COOLDOWN_SECONDS * 20 - 20 && ticksLeft(LAST_HINT, player, now, 40) <= 0) {
                LAST_HINT.put(player, now);
                Chat.warn(player, "message.littlehorizons.cream.cooldown", (int) ((left + 19) / 20));
            }
            return stack;
        }
        // Pay first: a jar without uses (only possible by command) does nothing.
        if (!player.capabilities.isCreativeMode && !consumeUse(stack)) return stack;
        LAST_USE.put(player, now);
        int minutes = applyTo(player);
        world.playSoundAtEntity(player, "mob.slime.small", 0.5F, 1.3F);
        Chat.flavor(player, "message.littlehorizons.cream.used", minutes);
        return stack;
    }

    private static long ticksLeft(Map<EntityPlayer, Long> times, EntityPlayer player, long now, int duration) {
        Long last = times.get(player);
        return last == null || now < last ? 0L : last + duration - now;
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
