package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Diaper Shelf item; keeps the shelf's label in its NBT when the shelf is broken and placed again. */
public class ItemDiaperShelf extends ItemBlock {

    public static final String TAG_LABEL = "ShelfLabel";

    public ItemDiaperShelf(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return damage & 15;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int meta = stack.getItemDamage() & 15;
        String color = meta == 0 ? "shelf.littlehorizons.wood"
            : "color.littlehorizons." + ItemPacifier.COLOR_KEYS[BlockDiaperShelf.dyeIndex(meta)];
        return StatCollector.translateToLocal(getUnlocalizedName() + ".name") + " ("
            + StatCollector.translateToLocal(color)
            + ")";
    }

    public static String getLabel(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return "";
        return TileEntityDiaperShelf.sanitizeLabel(
            stack.getTagCompound()
                .getString(TAG_LABEL));
    }

    public static void setLabel(ItemStack stack, String label) {
        String clean = TileEntityDiaperShelf.sanitizeLabel(label);
        if (clean.isEmpty()) return;
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setString(TAG_LABEL, clean);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        String label = getLabel(stack);
        if (!label.isEmpty()) {
            tooltip.add(
                EnumChatFormatting.GRAY
                    + StatCollector.translateToLocalFormatted("tooltip.littlehorizons.shelf_label", label));
        }
    }
}
