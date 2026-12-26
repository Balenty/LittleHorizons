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

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Refillable Baby Bowl with its spoon (8 spoons), the solid counterpart of the Baby Bottle: refill it with one of the
 * sorts in {@link BabyFoodSort}. A spoon does exactly what a sip of the matching drink does.
 */
public class ItemBabyBowl extends RefillableMeal {

    /** Visible fill levels, one texture each (scripts/GenerateBabyBowl.java). */
    private static final int LEVELS = 4;

    /** The food by level, index 0 = lowest; tinted with the color of the sort. */
    @SideOnly(Side.CLIENT)
    private IIcon[] foodIcons;

    public ItemBabyBowl() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".baby_bowl");
        setTextureName(LittleHorizonsMod.MODID + ":baby_bowl");
    }

    /** For quests: a filled bowl whose name says that every sort will do. */
    public static ItemStack anyFilled() {
        ItemStack stack = BabyFoodSort.STRAWBERRY.createFull();
        stack.setStackDisplayName(StatCollector.translateToLocal("quest.littlehorizons.filled_bowl"));
        return stack;
    }

    @Override
    public BabyFoodSort contentOf(ItemStack stack) {
        return BabyFoodSort.inBowl(stack);
    }

    @Override
    public BottleFill effectOf(ItemStack stack) {
        BabyFoodSort sort = BabyFoodSort.inBowl(stack);
        return sort == null ? null : sort.drink;
    }

    @Override
    String contentName(ItemStack stack) {
        BabyFoodSort sort = BabyFoodSort.inBowl(stack);
        return sort == null ? null : "baby_food.littlehorizons." + sort.key;
    }

    @Override
    String emptyMessage() {
        return "message.littlehorizons.baby_bowl.empty";
    }

    @Override
    void onServed(ItemStack stack, EntityPlayer player, EntityPlayer feeder) {
        if (com.littlehorizons.mod.table.HighChair.isSeated(player)) {
            com.littlehorizons.mod.progress.Progress
                .grant(player, com.littlehorizons.mod.progress.LHAchievement.BEST_SEAT);
        }
        player.worldObj.playSoundAtEntity(player, "random.eat", 0.6F, 1.1F);
        if (feeder == null) Chat.flavor(player, "message.littlehorizons.baby_bowl.spoon");
    }

    /** No bar in quest windows, like the Baby Powder Bottle: the icon shows whether it is empty. */
    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return !ItemBabyPowderTin.hideDurabilityBar && super.showDurabilityBar(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, MAX_SIPS));
        for (BabyFoodSort sort : BabyFoodSort.values()) {
            if (sort.isCraftable()) list.add(sort.createFull());
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_bowl");
        foodIcons = new IIcon[LEVELS];
        for (int i = 0; i < LEVELS; i++) {
            foodIcons[i] = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_bowl_food_" + (i + 1));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    /** An empty bowl is simply drawn twice. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 && damage < MAX_SIPS ? foodIcons[level(damage) - 1] : itemIcon;
    }

    /** Visible level 1..LEVELS, two spoons each. */
    private static int level(int damage) {
        return Math.max(1, Math.min(LEVELS, (MAX_SIPS - damage + 1) / 2));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        BabyFoodSort sort = pass == 1 ? BabyFoodSort.inBowl(stack) : null;
        return sort == null ? 0xFFFFFF : sort.color;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.eat;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector
                .translateToLocalFormatted("tooltip.littlehorizons.baby_bowl.spoons", sipsLeft(stack), MAX_SIPS));
        BottleFill fill = effectOf(stack);
        if (fill != null) addEffectInformation(fill, tooltip, "tooltip.littlehorizons.per_spoon");
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.baby_bowl.refill"));
    }
}
