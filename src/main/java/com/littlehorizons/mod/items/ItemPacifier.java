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
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import baubles.api.expanded.BaubleExpandedSlots;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Comforting Pacifier in all 16 Minecraft dye colors (meta 0..15), wearable in a Baubles Head or Amulet slot (soft
 * dependency via {@code @Optional.Interface}). While worn, it soothes the wearer: slows diaper rash and shortens every
 * accident freeze (both in {@code DiaperEffects}), and it renders a 3D pacifier on the player's mouth in the matching
 * color.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "baubles.api.IBauble", modid = "Baubles"),
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles|Expanded") })
public class ItemPacifier extends Item implements IBauble, IBaubleExpanded {

    /** 16 standard Minecraft color keys (matching wool/dye meta order: 0 = White .. 15 = Black). */
    public static final String[] COLOR_KEYS = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
        "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };

    /** OreDict dye names matching {@link #COLOR_KEYS}. */
    public static final String[] DYE_ORES = { "dyeWhite", "dyeOrange", "dyeMagenta", "dyeLightBlue", "dyeYellow",
        "dyeLime", "dyePink", "dyeGray", "dyeLightGray", "dyeCyan", "dyePurple", "dyeBlue", "dyeBrown", "dyeGreen",
        "dyeRed", "dyeBlack" };

    /** Vibrant pastel-friendly RGB colors for each meta 0..15. */
    public static final int[] COLOR_RGB = { 0xF5F5F5, // 0 White
        0xF2993F, // 1 Orange
        0xD866D8, // 2 Magenta
        0x66B8F2, // 3 Light Blue
        0xF5DF4D, // 4 Yellow
        0x8AE04A, // 5 Lime
        0xF599B8, // 6 Pink
        0x6E737A, // 7 Gray
        0xBCC2C9, // 8 Light Gray
        0x4AC2C9, // 9 Cyan
        0xA166DE, // 10 Purple
        0x4B75D9, // 11 Blue
        0x9C6B43, // 12 Brown
        0x59A84D, // 13 Green
        0xE05252, // 14 Red
        0x36393F // 15 Black
    };

    @SideOnly(Side.CLIENT)
    private IIcon overlayIcon;

    public ItemPacifier() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".pacifier");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    public static int colorOf(int meta) {
        return COLOR_RGB[Math.max(0, Math.min(COLOR_RGB.length - 1, meta))];
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int meta = Math.max(0, Math.min(COLOR_KEYS.length - 1, stack.getItemDamage()));
        String base = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        String color = StatCollector.translateToLocal("color.littlehorizons." + COLOR_KEYS[meta]);
        return base + " (" + color + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < COLOR_KEYS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":pacifier_base");
        overlayIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":pacifier_overlay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 && overlayIcon != null ? overlayIcon : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? colorOf(stack.getItemDamage()) : 0xFFFFFF;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (!Loader.isModLoaded("Baubles")) {
            Chat.warn(player, "message.littlehorizons.pacifier.nobaubles");
            return stack;
        }
        if (BaublesIntegration.isWearingPacifier(player)) {
            int worn = BaublesIntegration.getWornPacifierMeta(player);
            if (worn == stack.getItemDamage()) {
                Chat.warn(player, "message.littlehorizons.pacifier.noslot");
                return stack;
            }
            ItemStack old = BaublesIntegration.swapWorn(player, stack);
            if (old == null) return stack;
            Chat.flavor(player, "message.littlehorizons.pacifier.equip");
            if (stack.stackSize <= 1) return old;
            stack.stackSize--;
            if (!player.inventory.addItemStackToInventory(old)) player.entityDropItem(old, 0.5F);
            return stack;
        }
        if (BaublesIntegration.tryEquipPacifier(player, stack)) {
            Chat.flavor(player, "message.littlehorizons.pacifier.equip");
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        } else {
            Chat.warn(player, "message.littlehorizons.pacifier.noslot");
        }
        return stack;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public BaubleType getBaubleType(ItemStack itemstack) {
        return BaubleType.AMULET;
    }

    @Override
    @Optional.Method(modid = "Baubles|Expanded")
    public String[] getBaubleTypes(ItemStack itemstack) {
        return new String[] { BaubleExpandedSlots.headType, BaubleExpandedSlots.amuletType };
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onWornTick(ItemStack itemstack, EntityLivingBase entity) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public void onEquipped(ItemStack itemstack, EntityLivingBase entity) {
        if (!entity.worldObj.isRemote) {
            entity.worldObj.playSoundAtEntity(entity, "random.pop", 0.5F, 1.3F);
            if (entity instanceof EntityPlayer) {
                Progress.grant((EntityPlayer) entity, LHAchievement.MUTE_BUTTON);
            }
        }
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onUnequipped(ItemStack itemstack, EntityLivingBase entity) {
        if (!entity.worldObj.isRemote) {
            entity.worldObj.playSoundAtEntity(entity, "random.pop", 0.4F, 0.9F);
        }
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canEquip(ItemStack itemstack, EntityLivingBase entity) {
        return !(entity instanceof EntityPlayer) || !BaublesIntegration.isWearingPacifier((EntityPlayer) entity);
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase entity) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(BaublesIntegration.slotTooltip("head", "amulet"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.pacifier.2"));
    }
}
