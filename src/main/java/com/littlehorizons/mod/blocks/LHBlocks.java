package com.littlehorizons.mod.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.PlushieBonus;
import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class LHBlocks {

    public static Block DUNNY;
    public static Block CHANGING_TABLE;
    public static Block URINE_PUDDLE;
    public static Block UNDERPAD;
    public static Block DIAPER_PAIL;
    public static Block BABY_MOBILE;
    public static Block PLUSHIE;
    public static Block DIAPER_SHELF;
    public static Block NIGHTLIGHT;
    public static Block PLAYMAT;
    public static Block TOY_BLOCKS;
    public static Block CRIB;
    public static Block HIGH_CHAIR;
    public static Block HIGH_CHAIR_TOP;
    public static Block PLAYPEN_RAIL;
    public static Block PLAYPEN_GATE;
    public static Block POTTY;

    private LHBlocks() {}

    public static void init() {
        DUNNY = new BlockDunny();
        GameRegistry.registerBlock(DUNNY, "dunny");
        GameRegistry.registerTileEntity(TileEntityDunny.class, LittleHorizonsMod.MODID + ":dunny");

        CHANGING_TABLE = new BlockChangingTable();
        GameRegistry.registerBlock(CHANGING_TABLE, ItemChangingTable.class, "changing_table");
        GameRegistry.registerTileEntity(TileEntityChangingTable.class, LittleHorizonsMod.MODID + ":changing_table");

        URINE_PUDDLE = new BlockUrinePuddle();
        GameRegistry.registerBlock(URINE_PUDDLE, "urine_puddle");

        UNDERPAD = new BlockUnderpad();
        GameRegistry.registerBlock(UNDERPAD, ItemUnderpad.class, "underpad");

        DIAPER_PAIL = new BlockDiaperPail();
        GameRegistry.registerBlock(DIAPER_PAIL, ItemDiaperPail.class, "diaper_pail");
        GameRegistry.registerTileEntity(TileEntityDiaperPail.class, LittleHorizonsMod.MODID + ":diaper_pail");

        BABY_MOBILE = new BlockBabyMobile();
        GameRegistry.registerBlock(BABY_MOBILE, ItemBabyMobile.class, "baby_mobile");
        GameRegistry.registerTileEntity(TileEntityBabyMobile.class, LittleHorizonsMod.MODID + ":baby_mobile");

        PLUSHIE = new BlockPlushie();
        GameRegistry.registerBlock(PLUSHIE, ItemPlushie.class, "plushie");
        GameRegistry.registerTileEntity(TileEntityPlushie.class, LittleHorizonsMod.MODID + ":plushie");

        DIAPER_SHELF = new BlockDiaperShelf();
        GameRegistry.registerBlock(DIAPER_SHELF, ItemDiaperShelf.class, "diaper_shelf");
        GameRegistry.registerTileEntity(TileEntityDiaperShelf.class, LittleHorizonsMod.MODID + ":diaper_shelf");

        NIGHTLIGHT = new BlockNightlight();
        GameRegistry.registerBlock(NIGHTLIGHT, ItemNightlight.class, "nightlight");
        GameRegistry.registerTileEntity(TileEntityNightlight.class, LittleHorizonsMod.MODID + ":nightlight");

        PLAYMAT = new BlockPlaymat();
        GameRegistry.registerBlock(PLAYMAT, ItemPlaymat.class, "playmat");

        TOY_BLOCKS = new BlockToyBlocks();
        GameRegistry.registerBlock(TOY_BLOCKS, ItemToyBlocks.class, "toy_blocks");
        GameRegistry.registerTileEntity(TileEntityToyBlocks.class, LittleHorizonsMod.MODID + ":toy_blocks");

        CRIB = new BlockCrib();
        GameRegistry.registerBlock(CRIB, ItemCrib.class, "crib");
        GameRegistry.registerTileEntity(TileEntityCrib.class, LittleHorizonsMod.MODID + ":crib");

        HIGH_CHAIR = new BlockHighChair();
        GameRegistry.registerBlock(HIGH_CHAIR, ItemHighChair.class, "high_chair");
        GameRegistry.registerTileEntity(TileEntityHighChair.class, LittleHorizonsMod.MODID + ":high_chair");
        HIGH_CHAIR_TOP = new BlockHighChairTop();
        GameRegistry.registerBlock(HIGH_CHAIR_TOP, null, "high_chair_top");

        PLAYPEN_RAIL = new BlockPlaypenRail();
        GameRegistry.registerBlock(PLAYPEN_RAIL, ItemPlaypen.class, "playpen_rail");
        PLAYPEN_GATE = new BlockPlaypenGate();
        GameRegistry.registerBlock(PLAYPEN_GATE, ItemPlaypen.class, "playpen_gate");
        GameRegistry.registerTileEntity(TileEntityPlaypen.class, LittleHorizonsMod.MODID + ":playpen");

        POTTY = new BlockPotty();
        GameRegistry.registerBlock(POTTY, ItemPotty.class, "potty");
        GameRegistry.registerTileEntity(TileEntityPotty.class, LittleHorizonsMod.MODID + ":potty");
    }

    public static final class ItemBabyMobile extends ItemVariantBlock {

        public ItemBabyMobile(Block b) {
            super(b, BlockBabyMobile.VARIANTS, "mobile.littlehorizons.");
        }
    }

    public static final class ItemPlushie extends ItemVariantBlock {

        public ItemPlushie(Block b) {
            super(b, BlockPlushie.VARIANTS, "plushie.littlehorizons.");
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
            int variant = getMetadata(stack.getItemDamage());
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.plushie.1"));
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.plushie.2",
                    StatCollector.translateToLocal(
                        PlushieBonus.potion(variant)
                            .getName()),
                    PlushieBonus.minutes(variant)));
        }
    }

    public static final class ItemPotty extends ItemVariantBlock {

        public ItemPotty(Block b) {
            super(b, ItemPacifier.COLOR_KEYS, "color.littlehorizons.");
        }

        /** Used ones do not stack, so each is emptied by itself. */
        @Override
        public int getItemStackLimit(ItemStack stack) {
            return TileEntityPotty.usesOf(stack) > 0 ? 1 : super.getItemStackLimit(stack);
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.potty.uses",
                    TileEntityPotty.usesOf(stack),
                    TileEntityPotty.CAPACITY));
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.potty.1"));
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.potty.2"));
            if (TileEntityPotty.usesOf(stack) > 0 && Loader.isModLoaded("gregtech")) {
                tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.potty.3"));
            }
        }
    }

    public static final class ItemNightlight extends ItemVariantBlock {

        public ItemNightlight(Block b) {
            super(b, BlockNightlight.VARIANTS, "nightlight.littlehorizons.");
        }
    }

    public static final class ItemPlaymat extends ItemVariantBlock {

        public ItemPlaymat(Block b) {
            super(b, BlockPlaymat.VARIANTS, "playmat.littlehorizons.");
        }
    }

    public static final class ItemToyBlocks extends ItemVariantBlock {

        public ItemToyBlocks(Block b) {
            super(b, BlockToyBlocks.VARIANTS, "toyblocks.littlehorizons.");
        }
    }

    public static final class ItemHighChair extends ItemVariantBlock {

        public ItemHighChair(Block b) {
            super(b, BlockCrib.VARIANTS, "crib.littlehorizons.");
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.high_chair.1"));
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.high_chair.2"));
        }
    }

    public static final class ItemPlaypen extends ItemVariantBlock {

        public ItemPlaypen(Block b) {
            super(b, BlockCrib.VARIANTS, "crib.littlehorizons.");
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
            if (field_150939_a != PLAYPEN_RAIL) return;
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.playpen_rail.1"));
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.playpen_rail.2"));
        }
    }
}
