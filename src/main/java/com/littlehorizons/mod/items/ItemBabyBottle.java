package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.table.HighChair;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Refillable Baby Bottle (8 sips), see {@link RefillableMeal}: refill it with one of the drinks in {@link BottleFill}
 * in any crafting grid. Each sip restores hunger, grants the effect of the drink, and adds Wet metabolism pressure.
 */
public class ItemBabyBottle extends RefillableMeal {

    /** Tint of the drink layer while the bottle is empty: the color of the glass in the bottle texture. */
    private static final int EMPTY_COLOR = 0xB9CBD6;
    /** Pixel rows of the drink in a full bottle, one texture per row (scripts/GenerateBottleLevels.java). */
    private static final int LEVELS = 7;

    /** Drink layer by level, index 0 = lowest. */
    @SideOnly(Side.CLIENT)
    private IIcon[] drinkIcons;

    public ItemBabyBottle() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".baby_bottle");
        setTextureName(LittleHorizonsMod.MODID + ":baby_bottle");
    }

    @Override
    public BottleFill contentOf(ItemStack stack) {
        return BottleFill.of(stack);
    }

    @Override
    public BottleFill effectOf(ItemStack stack) {
        return BottleFill.of(stack);
    }

    @Override
    String contentName(ItemStack stack) {
        BottleFill fill = BottleFill.of(stack);
        return fill == null ? null : "fill.littlehorizons." + fill.key;
    }

    @Override
    String emptyMessage() {
        return "message.littlehorizons.bottle.empty";
    }

    @Override
    void onServed(ItemStack stack, EntityPlayer player, EntityPlayer feeder) {
        Progress.sip(player, BottleFill.of(stack), HighChair.isSeated(player));
        player.worldObj.playSoundAtEntity(player, "random.drink", 0.7F, 1.15F);
        if (feeder == null) Chat.flavor(player, "message.littlehorizons.bottle.sip");
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, MAX_SIPS));
        for (BottleFill fill : BottleFill.values()) {
            if (fill.craftable) list.add(fill.createFull());
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_bottle");
        drinkIcons = new IIcon[LEVELS];
        for (int i = 0; i < LEVELS; i++) {
            String suffix = i == LEVELS - 1 ? "" : "_" + (i + 1);
            drinkIcons[i] = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_bottle_drink" + suffix);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 && drinkIcons != null ? drinkIcons[level(damage) - 1] : itemIcon;
    }

    /** Visible level 1..LEVELS: only a full bottle looks full, and the lowest row stays until the last sip. */
    private static int level(int damage) {
        int left = Math.max(0, MAX_SIPS - damage);
        return Math.max(1, Math.min(LEVELS, Math.round(left * LEVELS / (float) MAX_SIPS)));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        if (pass == 0) return 0xFFFFFF;
        BottleFill fill = BottleFill.of(stack);
        return fill == null ? EMPTY_COLOR : fill.color;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.drink;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector.translateToLocalFormatted("tooltip.littlehorizons.bottle.sips", sipsLeft(stack), MAX_SIPS));
        BottleFill fill = BottleFill.of(stack);
        if (fill != null) addEffectInformation(fill, tooltip, "tooltip.littlehorizons.per_sip");
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.bottle.refill"));
    }
}
