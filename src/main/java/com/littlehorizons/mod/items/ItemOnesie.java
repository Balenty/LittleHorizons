package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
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
 * Onesie worn over the diaper in a Baubles slot, so it takes no armor slot (soft dependency via
 * {@code @Optional.Interface}). It holds a full diaper up: the slowdown is halved, see DiaperEffects. The damage value
 * is the {@link OnesieDesign}; the worn model is client/model/ModelOnesie.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "baubles.api.IBauble", modid = "Baubles"),
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles|Expanded") })
public class ItemOnesie extends Item implements IBauble, IBaubleExpanded {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemOnesie() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".onesie");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return StatCollector.translateToLocal(getUnlocalizedName() + ".name") + " ("
            + StatCollector.translateToLocal("onesie.littlehorizons." + OnesieDesign.key(stack.getItemDamage()))
            + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < OnesieDesign.count(); i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[OnesieDesign.count()];
        for (int i = 0; i < icons.length; i++) {
            icons[i] = reg.registerIcon(LittleHorizonsMod.MODID + ":onesie/" + OnesieDesign.key(i));
        }
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[OnesieDesign.clamp(damage)];
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (!Loader.isModLoaded("Baubles")) {
            Chat.warn(player, "message.littlehorizons.pacifier.nobaubles");
            return stack;
        }
        int worn = BaublesIntegration.getWornOnesieMeta(player);
        if (worn >= 0 && worn == stack.getItemDamage()) {
            Chat.warn(player, "message.littlehorizons.onesie.already");
            return stack;
        }
        if (worn >= 0) {
            ItemStack old = BaublesIntegration.swapWorn(player, stack);
            if (old == null) return stack;
            world.playSoundAtEntity(player, "step.cloth", 0.7F, 1.2F);
            Chat.flavor(player, "message.littlehorizons.onesie.equip");
            if (stack.stackSize <= 1) return old;
            stack.stackSize--;
            if (!player.inventory.addItemStackToInventory(old)) player.entityDropItem(old, 0.5F);
            return stack;
        }
        if (BaublesIntegration.tryEquipPacifier(player, stack)) {
            world.playSoundAtEntity(player, "step.cloth", 0.7F, 1.2F);
            Chat.flavor(player, "message.littlehorizons.onesie.equip");
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return stack;
        }
        Chat.warn(player, "message.littlehorizons.onesie.noslot");
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(BaublesIntegration.slotTooltip("body", "charm"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.onesie.1"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.onesie.2"));
        if (Loader.isModLoaded("etfuturum") || Loader.isModLoaded("BiblioCraft")) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.onesie.3"));
        }
    }

    // ---- IBauble / IBaubleExpanded ---------------------------------------------------------------------------

    /** Only used by the original Baubles, which has no better slot. */
    @Override
    @Optional.Method(modid = "Baubles")
    public BaubleType getBaubleType(ItemStack itemstack) {
        return BaubleType.AMULET;
    }

    /** GTNH has no Body slot, but Charm slots, which also covers its Universal slot. */
    @Override
    @Optional.Method(modid = "Baubles|Expanded")
    public String[] getBaubleTypes(ItemStack itemstack) {
        return new String[] { BaubleExpandedSlots.bodyType, BaubleExpandedSlots.charmType };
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
        return !(player instanceof EntityPlayer) || BaublesIntegration.getWornOnesieMeta((EntityPlayer) player) < 0;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }
}
