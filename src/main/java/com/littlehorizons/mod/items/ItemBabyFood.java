package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.integration.AppleCoreIntegration;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import squeek.applecore.api.food.FoodValues;
import squeek.applecore.api.food.IEdible;

/**
 * Baby Food in a wooden Bowl, one serving per item. It can no longer be made or found in NEI, see {@link ItemBabyBowl};
 * servings from older worlds can still be eaten and leave the Bowl.
 */
@Optional.Interface(iface = "squeek.applecore.api.food.IEdible", modid = AppleCoreIntegration.MODID)
public class ItemBabyFood extends BabyMeal implements IEdible {

    /** The food in the bowl, tinted with the color of the sort. */
    @SideOnly(Side.CLIENT)
    private IIcon foodIcon;

    public ItemBabyFood() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".baby_food");
        setTextureName(LittleHorizonsMod.MODID + ":baby_food");
        setMaxStackSize(16);
        setHasSubtypes(true);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return StatCollector.translateToLocal(getUnlocalizedName() + ".name") + " ("
            + StatCollector.translateToLocal("baby_food.littlehorizons." + BabyFoodSort.of(stack).key)
            + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("rawtypes")
    public void getSubItems(Item item, CreativeTabs tab, List list) {}

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_food");
        foodIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":baby_food_puree");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 ? foodIcon : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 1 ? BabyFoodSort.of(stack).color : 0xFFFFFF;
    }

    /** AppleCore: the same values as for the drink. */
    @Override
    @Optional.Method(modid = AppleCoreIntegration.MODID)
    public FoodValues getFoodValues(ItemStack stack) {
        BottleFill fill = effectOf(stack);
        return fill.hunger <= 0 ? null : new FoodValues(fill.hunger, fill.saturationModifier());
    }

    @Override
    public BottleFill effectOf(ItemStack stack) {
        return BabyFoodSort.of(stack).drink;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.eat;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        return world.isRemote ? stack : serve(stack, player, null);
    }

    /** The empty Bowl takes the place of the last serving, otherwise whoever held the stack gets it. */
    @Override
    public ItemStack serve(ItemStack stack, EntityPlayer player, EntityPlayer feeder) {
        nourish(stack, player, feeder);
        player.worldObj.playSoundAtEntity(player, "random.eat", 0.6F, 1.1F);
        if (feeder == null) Chat.flavor(player, "message.littlehorizons.baby_food.eaten");
        EntityPlayer holder = feeder != null ? feeder : player;
        if (holder.capabilities.isCreativeMode) return stack;
        ItemStack bowl = new ItemStack(Items.bowl);
        if (--stack.stackSize <= 0) return bowl;
        if (!holder.inventory.addItemStackToInventory(bowl)) holder.entityDropItem(bowl, 0.5F);
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        addEffectInformation(effectOf(stack), tooltip, "tooltip.littlehorizons.per_serving");
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.baby_food.bowl"));
    }
}
