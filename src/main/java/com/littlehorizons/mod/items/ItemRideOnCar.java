package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.entity.EntityRideOnCar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Places a {@link EntityRideOnCar}; the item damage is the color (0..15, wool order). */
public class ItemRideOnCar extends Item {

    public ItemRideOnCar() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".ride_on_car");
        setTextureName(LittleHorizonsMod.MODID + ":ride_on_car");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String color = ItemPacifier.COLOR_KEYS[stack.getItemDamage() & 15];
        return StatCollector.translateToLocal(getUnlocalizedName() + ".name") + " ("
            + StatCollector.translateToLocal("color.littlehorizons." + color)
            + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < ItemPacifier.COLOR_KEYS.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.ride_on_car.1"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.ride_on_car.2"));
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side != 1 || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (world.isRemote) return true;
        EntityRideOnCar car = new EntityRideOnCar(world);
        car.setColor(stack.getItemDamage());
        car.setLocationAndAngles(x + hitX, y + hitY + 0.01D, z + hitZ, player.rotationYaw, 0.0F);
        if (!world.getCollidingBoundingBoxes(car, car.boundingBox)
            .isEmpty()) {
            // Too close to a wall: try the middle of the block.
            car.setPosition(x + 0.5D, y + hitY + 0.01D, z + 0.5D);
            if (!world.getCollidingBoundingBoxes(car, car.boundingBox)
                .isEmpty()) return false;
        }
        if (!world.spawnEntityInWorld(car)) return false;
        world.playSoundAtEntity(car, "step.wood", 0.7F, 1.3F);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }
}
