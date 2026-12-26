package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.integration.BaublesIntegration;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import baubles.api.expanded.BaubleExpandedSlots;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Waterproof Plastic Pants wearable in the Baubles Belt slot (soft dependency via {@code @Optional.Interface}).
 * Prevents all accident leakage (no Urine Puddles and no Feces drops) whether wearing a diaper or not.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "baubles.api.IBauble", modid = "Baubles"),
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles|Expanded") })
public class ItemPlasticPants extends Item implements IBauble, IBaubleExpanded {

    public ItemPlasticPants() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".plastic_pants");
        setTextureName(LittleHorizonsMod.MODID + ":plastic_pants");
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (!Loader.isModLoaded("Baubles")) {
            Chat.warn(player, "message.littlehorizons.pacifier.nobaubles");
            return stack;
        }
        if (!BaublesIntegration.isWearingPlasticPants(player) && BaublesIntegration.tryEquipPacifier(player, stack)) {
            world.playSoundAtEntity(player, "littlehorizons:crinkle", 0.5F, 1.25F);
            Chat.flavor(player, "message.littlehorizons.plastic_pants.equip");
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return stack;
        }
        Chat.warn(player, "message.littlehorizons.plastic_pants.noslot");
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(BaublesIntegration.slotTooltip("belt"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.plastic_pants.2"));
    }

    // ---- IBauble / IBaubleExpanded (Belt slot) ---------------------------------------------------------------

    @Override
    @Optional.Method(modid = "Baubles")
    public BaubleType getBaubleType(ItemStack itemstack) {
        return BaubleType.BELT;
    }

    @Override
    @Optional.Method(modid = "Baubles|Expanded")
    public String[] getBaubleTypes(ItemStack itemstack) {
        return new String[] { BaubleExpandedSlots.beltType };
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canEquip(ItemStack itemstack, EntityLivingBase player) {
        return !(player instanceof EntityPlayer) || !BaublesIntegration.isWearingPlasticPants((EntityPlayer) player);
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }
}
