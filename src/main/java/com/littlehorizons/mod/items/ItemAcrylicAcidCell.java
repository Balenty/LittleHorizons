package com.littlehorizons.mod.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.littlehorizons.mod.LittleHorizonsMod;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Cell with 1000 L Acrylic Acid. The fluid is no GregTech material, so GregTech makes no cell for it. Registered as a
 * fluid container like GregTech's own cells, see {@link com.littlehorizons.mod.integration.GregTechIntegration}. Drawn
 * like
 * them, too: the tinted content (pass 0) and the cell around it (pass 1), both GregTech textures.
 */
public class ItemAcrylicAcidCell extends Item {

    /** Average color of the Acrylic Acid fluid texture. */
    private static final int FLUID_COLOR = 0xECE6B1;

    @SideOnly(Side.CLIENT)
    private IIcon overlay;

    public ItemAcrylicAcidCell() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".acrylic_acid_cell");
        // Only useful (and only has a texture) with GregTech.
        if (Loader.isModLoaded("gregtech")) setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(ItemFormula.format(ItemFormula.ACRYLIC_ACID));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon("gregtech:materialicons/FLUID/cell");
        overlay = register.registerIcon("gregtech:materialicons/FLUID/cell_OVERLAY");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 0 ? itemIcon : overlay;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? FLUID_COLOR : 0xFFFFFF;
    }
}
