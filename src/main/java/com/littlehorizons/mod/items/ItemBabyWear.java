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
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Mittens (rash stings less often, see DiaperEffects) and Bonnet (longer Plushie bonus, see PlushieBonus), worn in a
 * Baubles slot like the {@link ItemOnesie}. The worn models are in client/model/ModelClothes.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "baubles.api.IBauble", modid = "Baubles"),
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles|Expanded") })
public class ItemBabyWear extends Item implements IBauble, IBaubleExpanded {

    private final String key;
    private final String slotType;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    /** @param slotType slot type of Baubles Expanded, see BaubleExpandedSlots */
    public ItemBabyWear(String key, String slotType) {
        this.key = key;
        this.slotType = slotType;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return ClothesDesign.displayName(this, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        ClothesDesign.addSubItems(item, list);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(BaublesIntegration.slotTooltip(slotType));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons." + key));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = ClothesDesign.registerIcons(reg, key);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[ClothesDesign.clamp(damage)];
    }

    /** Puts the item on, or swaps it for the worn one of the same kind. */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (!Loader.isModLoaded("Baubles")) {
            Chat.warn(player, "message.littlehorizons.pacifier.nobaubles");
            return stack;
        }
        int worn = BaublesIntegration.getWornMeta(player, this);
        if (worn >= 0 && worn == stack.getItemDamage()) {
            Chat.warn(player, "message.littlehorizons.clothes.already");
            return stack;
        }
        ItemStack result = stack;
        if (worn >= 0) {
            ItemStack old = BaublesIntegration.swapWorn(player, stack);
            if (old == null) return stack;
            if (stack.stackSize <= 1) {
                result = old;
            } else {
                stack.stackSize--;
                if (!player.inventory.addItemStackToInventory(old)) player.entityDropItem(old, 0.5F);
            }
        } else if (BaublesIntegration.tryEquipPacifier(player, stack)) {
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        } else {
            Chat.warn(player, "message.littlehorizons.onesie.noslot");
            return stack;
        }
        world.playSoundAtEntity(player, "step.cloth", 0.7F, 1.2F);
        Chat.flavor(player, "message.littlehorizons." + key + ".equip");
        return result;
    }

    // ---- IBauble / IBaubleExpanded ---------------------------------------------------------------------------

    /** Only used by the original Baubles, which has no better slots. */
    @Override
    @Optional.Method(modid = "Baubles")
    public BaubleType getBaubleType(ItemStack itemstack) {
        return this == LHItems.MITTENS ? BaubleType.RING : BaubleType.AMULET;
    }

    @Override
    @Optional.Method(modid = "Baubles|Expanded")
    public String[] getBaubleTypes(ItemStack itemstack) {
        return new String[] { slotType };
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
        return !(player instanceof EntityPlayer) || BaublesIntegration.getWornMeta((EntityPlayer) player, this) < 0;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }
}
