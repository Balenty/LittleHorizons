package com.littlehorizons.mod.integration;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.BlockPotty;
import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;
import com.littlehorizons.mod.blocks.TileEntityPotty;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * Waila soft integration: lists the 4 compartments of a Diaper Shelf like the tooltip of Storage Drawers and
 * shows how full a Potty is. Waila loads this class itself through the "register" IMC message, so it is never touched
 * without Waila.
 */
public final class WailaIntegration implements IWailaDataProvider {

    private static final String KEY = "littlehorizons.shelf";

    /** Called by Waila (see the IMC message in {@code LittleHorizonsMod.init}). */
    public static void register(IWailaRegistrar registrar) {
        WailaIntegration provider = new WailaIntegration();
        registrar.registerBodyProvider(provider, BlockDiaperShelf.class);
        registrar.registerBodyProvider(provider, BlockPotty.class);
        registrar.registerNBTProvider(provider, BlockDiaperShelf.class);
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (accessor.getTileEntity() instanceof TileEntityPotty) {
            tip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.potty.uses",
                    ((TileEntityPotty) accessor.getTileEntity()).uses,
                    TileEntityPotty.CAPACITY));
            return tip;
        }
        TileEntityDiaperShelf shelf = shelfOf(accessor);
        if (shelf == null) return tip;
        if (!shelf.getLabel()
            .isEmpty()) {
            tip.add(StatCollector.translateToLocalFormatted("tooltip.littlehorizons.shelf_label", shelf.getLabel()));
        }
        for (int i = 0; i < TileEntityDiaperShelf.SLOTS; i++) {
            ItemStack content = shelf.getTemplate(i);
            int count = shelf.getCount(i);
            if (content == null || count <= 0 && !shelf.isLocked(i)) {
                tip.add(StatCollector.translateToLocalFormatted("waila.littlehorizons.shelf.empty", i + 1));
            } else {
                tip.add(
                    StatCollector.translateToLocalFormatted(
                        shelf.isLocked(i) ? "waila.littlehorizons.shelf.slot_locked"
                            : "waila.littlehorizons.shelf.slot",
                        i + 1,
                        content.getDisplayName(),
                        count));
            }
        }
        tip.add(
            StatCollector
                .translateToLocalFormatted("waila.littlehorizons.shelf.limit", TileEntityDiaperShelf.MAX_PER_SLOT));
        return tip;
    }

    /** The contents sent by the server, or the client's own copy until the first answer arrives. */
    private static TileEntityDiaperShelf shelfOf(IWailaDataAccessor accessor) {
        NBTTagCompound data = accessor.getNBTData();
        if (data != null && data.hasKey(KEY)) {
            TileEntityDiaperShelf shelf = new TileEntityDiaperShelf();
            shelf.readFromNBT(data.getCompoundTag(KEY));
            return shelf;
        }
        TileEntity te = accessor.getTileEntity();
        return te instanceof TileEntityDiaperShelf ? (TileEntityDiaperShelf) te : null;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (te instanceof TileEntityDiaperShelf) {
            NBTTagCompound shelf = new NBTTagCompound();
            te.writeToNBT(shelf);
            tag.setTag(KEY, shelf);
        }
        return tag;
    }
}
