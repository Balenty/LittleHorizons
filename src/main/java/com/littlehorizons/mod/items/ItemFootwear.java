package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.ISpecialArmor;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.client.model.ModelClothes;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Booties (faster on Playmats, see DiaperEffects) and Grippy Socks (no slipping on ice and Urine Puddles, see
 * MixinEntityLivingBase and LHEvents). Real boots, so that Cosmetic Armor Reworked accepts them; they never wear out.
 */
public class ItemFootwear extends ItemArmor implements ISpecialArmor {

    private final String key;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemFootwear(String key, ArmorMaterial material) {
        super(material, 0, 3); // armorType 3 = boots
        this.key = key;
        setUnlocalizedName(LittleHorizonsMod.MODID + "." + key);
        setMaxDamage(0);
        setHasSubtypes(true);
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    /** True if the entity has this footwear in its boots slot. Works on both sides. */
    public static boolean isWearing(EntityLivingBase entity, ItemFootwear footwear) {
        ItemStack boots = entity.getEquipmentInSlot(1);
        return boots != null && boots.getItem() == footwear;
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
        if (!Loader.isModLoaded("chromatictooltips")) {
            tooltip.add(
                StatCollector.translateToLocalFormatted("tooltip.littlehorizons.diaper.armor", damageReduceAmount));
        }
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

    // ---- ISpecialArmor (armor points without durability) -----------------------------------------------------

    @Override
    public ArmorProperties getProperties(EntityLivingBase player, ItemStack armor, DamageSource source, double damage,
        int slot) {
        if (source.isUnblockable()) return new ArmorProperties(0, 0.0D, 0);
        return new ArmorProperties(0, damageReduceAmount / 25.0D, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack armor, int slot) {
        return damageReduceAmount;
    }

    @Override
    public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {
        // No durability.
    }

    // ---- worn model ------------------------------------------------------------------------------------------

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return LittleHorizonsMod.MODID + ":textures/models/onesie/"
            + OnesieDesign.key(ClothesDesign.clamp(stack.getItemDamage()))
            + ".png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int armorSlot) {
        return ModelClothes.footwear(this == LHItems.GRIPPY_SOCKS, entity);
    }
}
