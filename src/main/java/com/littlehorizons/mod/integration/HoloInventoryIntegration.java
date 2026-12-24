package com.littlehorizons.mod.integration;

import net.dries007.holoInventory.compat.InventoryDecoder;
import net.dries007.holoInventory.compat.InventoryDecoderRegistry;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * Holo Inventory (Holo Glasses / "Holo Lens") soft integration: shows the real item count of each Diaper Shelf
 * compartment instead of the 1-item IInventory window. Only touched when the mod is loaded.
 */
public final class HoloInventoryIntegration {

    private HoloInventoryIntegration() {}

    public static void register() {
        if (!Loader.isModLoaded("holoinventory")) return;
        try {
            Impl.register();
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Holo Inventory integration failed: %s", t);
        }
    }

    /** Separate class so Holo Inventory types are only loaded when the mod is present. */
    private static final class Impl {

        static void register() {
            InventoryDecoderRegistry.register(new InventoryDecoder(TileEntityDiaperShelf.class) {

                @Override
                public NBTTagList toNBT(IInventory inv) {
                    TileEntityDiaperShelf shelf = (TileEntityDiaperShelf) inv;
                    NBTTagList list = new NBTTagList();
                    for (int i = 0; i < TileEntityDiaperShelf.SLOTS; i++) {
                        ItemStack tmpl = shelf.getTemplate(i);
                        int count = shelf.getCount(i);
                        if (tmpl == null || count <= 0) continue;
                        NBTTagCompound tag = tmpl.writeToNBT(new NBTTagCompound());
                        tag.setInteger(net.dries007.holoInventory.util.NBTKeys.NBT_KEY_COUNT, count);
                        list.appendTag(tag);
                    }
                    return list;
                }
            });
        }
    }
}
