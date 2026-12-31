package com.littlehorizons.mod.integration;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.littlehorizons.mod.blocks.BlockBabyMobile;
import com.littlehorizons.mod.blocks.BlockCrib;
import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.BlockNightlight;
import com.littlehorizons.mod.blocks.BlockPlaymat;
import com.littlehorizons.mod.blocks.BlockPlushie;
import com.littlehorizons.mod.blocks.BlockToyBlocks;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.items.BabyFoodSort;
import com.littlehorizons.mod.items.BottleFill;
import com.littlehorizons.mod.items.ClothesDesign;
import com.littlehorizons.mod.items.ItemBabyBottle;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.items.OnesieDesign;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Soft-dependency integration with GTNH NEI's collapsible item groups ({@code codechicken.nei.api.API}): groups
 * diapers, colored Pacifiers, and colored Changing Tables cleanly in the NEI item panel.
 */
@SideOnly(Side.CLIENT)
public final class NEIIntegration {

    private NEIIntegration() {}

    public static void register() {
        if (!Loader.isModLoaded("NotEnoughItems")) return;
        try {
            Class<?> api = Class.forName("codechicken.nei.api.API");
            Method addGroup = api.getMethod("addCollapsibleGroup", Iterable.class);

            for (DiaperType type : DiaperType.values()) {
                add(addGroup, "group.littlehorizons.diaper_" + type.key, diaperStacks(type));
            }
            List<ItemStack> packs = new ArrayList<ItemStack>();
            for (DiaperType type : DiaperType.values()) {
                for (DiaperDesign design : DiaperDesign.all()) {
                    packs.add(ItemDiaperPack.create(type, design));
                }
            }
            add(addGroup, "group.littlehorizons.diaper_pack", packs);

            // Old items that can no longer be made.
            Method hideItem = api.getMethod("hideItem", ItemStack.class);
            for (Item old : new Item[] { LHItems.MOTIVE_CLOTH, LHItems.MOTIVE_PLASTIC, LHItems.BABY_FOOD }) {
                hideItem.invoke(null, new ItemStack(old, 1, OreDictionary.WILDCARD_VALUE));
            }
            add(addGroup, "group.littlehorizons.pacifier", range(LHItems.PACIFIER, ItemPacifier.COLOR_KEYS.length));
            add(
                addGroup,
                "group.littlehorizons.ride_on_car",
                range(LHItems.RIDE_ON_CAR, ItemPacifier.COLOR_KEYS.length));
            add(addGroup, "group.littlehorizons.baby_bottle", bottleStacks());
            add(addGroup, "group.littlehorizons.baby_bowl", bowlStacks());
            Item tableItem = Item.getItemFromBlock(LHBlocks.CHANGING_TABLE);
            if (tableItem != null) {
                add(addGroup, "group.littlehorizons.changing_table", range(tableItem, ItemPacifier.COLOR_KEYS.length));
            }
            addBlock(
                addGroup,
                "group.littlehorizons.baby_mobile",
                LHBlocks.BABY_MOBILE,
                BlockBabyMobile.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.plushie", LHBlocks.PLUSHIE, BlockPlushie.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.nightlight", LHBlocks.NIGHTLIGHT, BlockNightlight.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.playmat", LHBlocks.PLAYMAT, BlockPlaymat.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.toy_blocks", LHBlocks.TOY_BLOCKS, BlockToyBlocks.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.crib", LHBlocks.CRIB, BlockCrib.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.diaper_shelf", LHBlocks.DIAPER_SHELF, BlockDiaperShelf.COLORS);
            addBlock(addGroup, "group.littlehorizons.high_chair", LHBlocks.HIGH_CHAIR, BlockCrib.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.playpen_rail", LHBlocks.PLAYPEN_RAIL, BlockCrib.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.playpen_gate", LHBlocks.PLAYPEN_GATE, BlockCrib.VARIANTS.length);
            addBlock(addGroup, "group.littlehorizons.potty", LHBlocks.POTTY, ItemPacifier.COLOR_KEYS.length);
            add(addGroup, "group.littlehorizons.onesie", range(LHItems.ONESIE, OnesieDesign.count()));
            add(addGroup, "group.littlehorizons.mittens", range(LHItems.MITTENS, ClothesDesign.COUNT));
            add(addGroup, "group.littlehorizons.booties", range(LHItems.BOOTIES, ClothesDesign.COUNT));
            add(addGroup, "group.littlehorizons.grippy_socks", range(LHItems.GRIPPY_SOCKS, ClothesDesign.COUNT));
            add(addGroup, "group.littlehorizons.bonnet", range(LHItems.BONNET, ClothesDesign.COUNT));
            FMLLog.info("[LittleHorizons] Registered 33 NEI collapsible item groups.");
        } catch (Throwable t) {
            FMLLog.warning("[LittleHorizons] Could not register NEI collapsible item groups: %s", t);
        }
    }

    private static void addBlock(Method addGroup, String nameKey, net.minecraft.block.Block block, int count)
        throws Exception {
        Item item = Item.getItemFromBlock(block);
        if (item != null) add(addGroup, nameKey, range(item, count));
    }

    private static List<ItemStack> diaperStacks(DiaperType type) {
        List<DiaperDesign> designs = DiaperDesign.all();
        List<ItemStack> list = new ArrayList<ItemStack>(designs.size());
        for (DiaperDesign d : designs) {
            list.add(Undergarment.createClean(type, d));
        }
        return list;
    }

    private static List<ItemStack> bottleStacks() {
        List<ItemStack> list = new ArrayList<ItemStack>();
        list.add(new ItemStack(LHItems.BABY_BOTTLE, 1, ItemBabyBottle.MAX_SIPS));
        for (BottleFill fill : BottleFill.values()) {
            if (fill.craftable) list.add(fill.createFull());
        }
        return list;
    }

    private static List<ItemStack> bowlStacks() {
        List<ItemStack> list = new ArrayList<ItemStack>();
        list.add(new ItemStack(LHItems.BABY_BOWL, 1, ItemBabyBowl.MAX_SIPS));
        for (BabyFoodSort sort : BabyFoodSort.values()) {
            if (sort.isCraftable()) list.add(sort.createFull());
        }
        return list;
    }

    private static List<ItemStack> range(Item item, int count) {
        List<ItemStack> list = new ArrayList<ItemStack>(count);
        for (int i = 0; i < count; i++) {
            list.add(new ItemStack(item, 1, i));
        }
        return list;
    }

    private static void add(Method addGroup, String nameKey, List<ItemStack> stacks) throws Exception {
        Object group = addGroup.invoke(null, stacks);
        if (group != null) {
            group.getClass()
                .getMethod("setName", String.class)
                .invoke(group, nameKey);
        }
    }
}
