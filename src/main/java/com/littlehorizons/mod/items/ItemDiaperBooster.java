package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.undergarment.BoosterType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Absorbent booster pad that can be crafted with any diaper or right-clicked while wearing one. Stores the boosted
 * flag directly in the diaper's NBT, increasing its Wet and Messy capacity and protecting the wearer, see
 * {@link BoosterType}.
 */
public class ItemDiaperBooster extends Item {

    public final BoosterType type;

    public ItemDiaperBooster(BoosterType type) {
        this.type = type;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + type.itemKey);
        setTextureName(LittleHorizonsMod.MODID + ":" + type.itemKey);
        setMaxStackSize(64);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        Undergarment worn = Undergarment.worn(player);
        if (worn == null) {
            Chat.warn(player, "message.littlehorizons.booster.nodiaper");
            return stack;
        }
        if (worn.isUnlimited()) {
            Chat.warn(player, "message.littlehorizons.booster.void");
            return stack;
        }
        if (worn.isBoosted()) {
            Chat.warn(player, "message.littlehorizons.booster.already");
            return stack;
        }
        worn.setBoosterType(type.id);
        player.inventoryContainer.detectAndSendChanges();
        world.playSoundAtEntity(player, LHSounds.CRINKLE, 0.7F, 1.1F);
        Chat.flavor(
            player,
            "message.littlehorizons.booster.used",
            stack.getDisplayName(),
            type.wetBonus(),
            type.messBonus());
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector
                .translateToLocalFormatted("tooltip.littlehorizons.booster", type.wetBonus(), type.messBonus()));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.booster.effects"));
        tooltip.addAll(type.effectLines());
    }
}
