package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.undergarment.LockedPants;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Plastic Pants with a lock. Only another player can put them on (see {@link LockedPants}), and neither they nor the
 * diaper underneath come off until another player changes the wearer on the Changing Table.
 */
public class ItemLockablePants extends ItemPlasticPants {

    public ItemLockablePants() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".lockable_plastic_pants");
        setTextureName(LittleHorizonsMod.MODID + ":lockable_plastic_pants");
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        LockedPants.unmarkCarried(stack, world, entity);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        // The client also sends a normal item use after a click on a player; do not add a second message then.
        if (!world.isRemote && !LockedPants.clickedRecently(player)) {
            Chat.warn(player, "message.littlehorizons.lockable_pants.notself");
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        for (int i = 1; i <= 4; i++) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.lockable_pants." + i));
            if (i == 2) tooltip.add(slotLine());
        }
    }

    /** Only a real Belt slot counts, see {@link BaublesIntegration#putLockablePants}. */
    @SideOnly(Side.CLIENT)
    private static String slotLine() {
        String names = BaublesIntegration.slotNames(false, "belt");
        if (names == null) return StatCollector.translateToLocal("tooltip.littlehorizons.lockable_pants.slot.any");
        if (names.isEmpty()) return StatCollector.translateToLocal("tooltip.littlehorizons.baubles.none");
        return StatCollector.translateToLocalFormatted("tooltip.littlehorizons.lockable_pants.slot", names);
    }

    /** Never through a slot; {@link LockedPants#tryPutOn} writes the Belt slot directly. */
    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canEquip(ItemStack itemstack, EntityLivingBase player) {
        return false;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return false;
    }
}
