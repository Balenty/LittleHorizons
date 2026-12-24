package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.DiaperEffects;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Wooden Baby Powder Tin (32 charges). Crafted empty from Wood Planks, Light Blue Dye, a Saw and a Paint Brush,
 * and filled with 32
 * {@link LHItems#BABY_POWDER} (via LV Canning Machine, Crafting Table, or right-clicking while empty / sneaking).
 * Never breaks at 0/32 charges so it can be refilled repeatedly.
 */
public class ItemBabyPowderTin extends Item {

    public static final int MAX_USES = 32;

    /** Set by {@code MixinRenderUtils} while Better Questing draws an item (render thread only), also for the bowl. */
    public static boolean hideDurabilityBar;

    @SideOnly(Side.CLIENT)
    private IIcon fullIcon;
    @SideOnly(Side.CLIENT)
    private IIcon emptyIcon;

    public ItemBabyPowderTin() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".baby_powder_tin");
        setTextureName(LittleHorizonsMod.MODID + ":baby_powder_tin");
        setMaxStackSize(1);
        setMaxDamage(MAX_USES);
        setNoRepair();
        setCreativeTab(ItemDiaper.TAB);
    }

    public static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getItemDamage() >= MAX_USES;
    }

    public static int getCharges(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBabyPowderTin)) return 0;
        return Math.max(0, MAX_USES - stack.getItemDamage());
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return !hideDurabilityBar && super.showDurabilityBar(stack);
    }

    public static boolean consumeCharge(ItemStack stack) {
        if (getCharges(stack) <= 0) return false;
        stack.setItemDamage(Math.min(MAX_USES, stack.getItemDamage() + 1));
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;

        // Refill from loose Baby Powder in inventory when empty, or when sneaking while partially used.
        if (isEmpty(stack) || (player.isSneaking() && stack.getItemDamage() > 0)) {
            int needed = Math.min(MAX_USES, stack.getItemDamage());
            int taken = takeLoosePowder(player, needed);
            if (taken > 0) {
                stack.setItemDamage(Math.max(0, stack.getItemDamage() - taken));
                world.playSoundAtEntity(player, "step.cloth", 0.8F, 1.1F);
                Chat.flavor(player, "message.littlehorizons.tin.refilled", getCharges(stack), MAX_USES);
            } else if (isEmpty(stack)) {
                Chat.warn(player, "message.littlehorizons.tin.empty");
            }
            return stack;
        }

        if (!DiaperEffects.applyPowder(player)) {
            Chat.warn(player, "message.littlehorizons.powder.nodiaper");
            return stack;
        }
        world.playSoundAtEntity(player, "step.cloth", 0.8F, 1.4F);
        Chat.flavor(player, "message.littlehorizons.powder.used", LHConfig.powderMinutes);
        if (!player.capabilities.isCreativeMode) {
            consumeCharge(stack);
        }
        return stack;
    }

    private static int takeLoosePowder(EntityPlayer player, int maxTake) {
        if (maxTake <= 0) return 0;
        int taken = 0;
        ItemStack[] inv = player.inventory.mainInventory;
        for (int i = 0; i < inv.length && taken < maxTake; i++) {
            ItemStack s = inv[i];
            if (s != null && s.getItem() == LHItems.BABY_POWDER && s.stackSize > 0) {
                int move = Math.min(maxTake - taken, s.stackSize);
                s.stackSize -= move;
                if (s.stackSize <= 0) inv[i] = null;
                taken += move;
            }
        }
        if (taken > 0) player.inventoryContainer.detectAndSendChanges();
        return taken;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, MAX_USES));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        fullIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_powder_tin");
        emptyIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_powder_tin_empty");
        itemIcon = fullIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return damage >= MAX_USES ? emptyIcon : fullIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector.translateToLocalFormatted("tooltip.littlehorizons.tin.uses", getCharges(stack), MAX_USES));
        tooltip
            .add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons.tin.effect", LHConfig.powderMinutes));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.tin.refill"));
    }
}
