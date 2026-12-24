package com.littlehorizons.mod.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.TileEntityDiaperPail;
import com.littlehorizons.mod.client.gui.GuiNineSlot;

import cpw.mods.fml.common.network.IGuiHandler;

public class LHGuiHandler implements IGuiHandler {

    public static final int GUI_DIAPER_BAG = 0;
    public static final int GUI_DIAPER_PAIL = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_DIAPER_BAG) return new ContainerDiaperBag(player.inventory);
        if (id == GUI_DIAPER_PAIL) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityDiaperPail) {
                return new ContainerDiaperPail(player.inventory, (TileEntityDiaperPail) te);
            }
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_DIAPER_BAG) {
            return new GuiNineSlot(new ContainerDiaperBag(player.inventory), "container.littlehorizons.diaper_bag");
        }
        if (id == GUI_DIAPER_PAIL) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityDiaperPail) {
                return new GuiNineSlot(
                    new ContainerDiaperPail(player.inventory, (TileEntityDiaperPail) te),
                    "container.littlehorizons.diaper_pail");
            }
        }
        return null;
    }
}
