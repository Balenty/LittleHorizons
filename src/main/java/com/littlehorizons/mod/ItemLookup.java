package com.littlehorizons.mod;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Finds items of other mods by their registry name, so there is no compile-time dependency on them. */
public final class ItemLookup {

    private ItemLookup() {}

    /** "modid:name" or "modid:name:meta" (case-insensitive registry lookup). Returns null if it is not found. */
    public static ItemStack find(String spec, int count) {
        if (spec == null) return null;
        String[] parts = spec.trim()
            .split(":");
        if (parts.length < 2) return null;
        String key = parts[0] + ":" + parts[1];
        int meta = 0;
        if (parts.length > 2) {
            try {
                meta = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        Object item = Item.itemRegistry.getObject(key);
        if (!(item instanceof Item)) {
            for (Object name : Item.itemRegistry.getKeys()) {
                if (String.valueOf(name)
                    .equalsIgnoreCase(key)) {
                    item = Item.itemRegistry.getObject(String.valueOf(name));
                    break;
                }
            }
        }
        return item instanceof Item ? new ItemStack((Item) item, count, meta) : null;
    }

    /** The configured fertilizer, else IC2's, else Forestry's. Null if none is installed. */
    public static ItemStack fertilizer(int count) {
        ItemStack stack = find(LHConfig.fertilizerItem, count);
        if (stack == null) stack = find("cropsnh:fertilizer", count);
        if (stack == null) stack = find("IC2:itemFertilizer", count);
        if (stack == null) stack = find("Forestry:fertilizerCompound", count);
        return stack;
    }

    /**
     * The configured cellulose item (GT++ "Cellulose Pulp" by default), else the known GT++ Cellulose Pulp. The second
     * lookup also rescues configs that still contain the first, wrong default of an earlier version.
     */
    public static ItemStack cellulose(int count) {
        ItemStack stack = find(LHConfig.celluloseItem, count);
        if (stack == null) stack = find("miscutils:item.BasicAgrichemItem:11", count);
        return stack;
    }
}
