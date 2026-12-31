package com.littlehorizons.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;

/**
 * Mixins into other mods. UniMixins finds this class by its annotation after all mods are known, so each mixin
 * is only applied when the mod it belongs to is installed. Nothing in LittleHorizons refers to this class.
 */
@LateMixin
public class LateMixins implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.littlehorizons.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<String>();
        if (loadedMods.contains("gregtech")) {
            mixins.add("MixinRecipeMapBackend");
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("MixinItemFluidDisplay");
        }
        if (loadedMods.contains("Baubles")) mixins.add("MixinSlotBauble");
        if (loadedMods.contains("etfuturum")) {
            mixins.add("MixinEntityArmourStand");
            mixins.add("MixinTileEntityNewBrewingStand");
        }
        if (loadedMods.contains("NotEnoughItems") && FMLLaunchHandler.side()
            .isClient()) mixins.add("MixinBrewingRecipeHandler");
        if (loadedMods.contains("BiblioCraft")) {
            mixins.add("MixinBlockArmorStand");
            mixins.add("MixinSlotArmorCuirass");
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("MixinTileEntityArmorStandRenderer");
        }
        if (loadedMods.contains("betterquesting")) {
            mixins.add("MixinItemComparison");
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("MixinRenderUtils");
        }
        return mixins;
    }
}
