package com.littlehorizons.mod.mixin.late;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.ItemOnesie;

/**
 * Right-clicking Et Futurum's Armor Stand with a onesie puts it into the chest slot, like a chestplate. The stand
 * itself
 * only knows armor. Taking it off with an empty hand already works.
 */
@Pseudo
@Mixin(targets = "ganymedes01.etfuturum.entities.EntityArmourStand", remap = false)
public abstract class MixinEntityArmourStand {

    private static final int CHEST = 3;

    @Inject(
        method = "interact(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/Vec3;)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void littlehorizons$putOnOnesie(EntityPlayer player, Vec3 hit, CallbackInfoReturnable<Boolean> cir) {
        EntityLiving stand = (EntityLiving) (Object) this;
        ItemStack held = player.getCurrentEquippedItem();
        if (stand.worldObj.isRemote || held == null || !(held.getItem() instanceof ItemOnesie)) return;
        ItemStack before = stand.getEquipmentInSlot(CHEST);
        stand.setCurrentItemOrArmor(CHEST, held.copy());
        // As with armor: in Creative mode the item in the hand stays, unless it is swapped.
        if (before != null || !player.capabilities.isCreativeMode) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, before);
        }
        cir.setReturnValue(true);
    }
}
