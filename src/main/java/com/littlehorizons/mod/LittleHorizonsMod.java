package com.littlehorizons.mod;

import net.minecraftforge.common.MinecraftForge;

import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.command.CommandMetabolism;
import com.littlehorizons.mod.entity.EntityDunnySeat;
import com.littlehorizons.mod.entity.EntityHighChairSeat;
import com.littlehorizons.mod.entity.EntityPottySeat;
import com.littlehorizons.mod.entity.EntityRideOnCar;
import com.littlehorizons.mod.events.LHEvents;
import com.littlehorizons.mod.gui.LHGuiHandler;
import com.littlehorizons.mod.integration.AppleCoreIntegration;
import com.littlehorizons.mod.integration.GregTechIntegration;
import com.littlehorizons.mod.integration.HoloInventoryIntegration;
import com.littlehorizons.mod.integration.QuestIntegration;
import com.littlehorizons.mod.integration.QuestMachines;
import com.littlehorizons.mod.integration.TConstructIntegration;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.metabolism.SettingsNotice;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.table.TableLying;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.ToddlerLeash;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * LittleHorizonsMod, unofficial 1.7.10 / GTNH port. Original mod (MIT) by Galen and Vahn:
 * https://github.com/crinkle-ninja/crinklemod
 */
@Mod(
    modid = LittleHorizonsMod.MODID,
    name = "LittleHorizons",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    // GTNH core mods required for progression, recipes and Baubles slots; GregTech preInit must run before ours.
    dependencies = "required-after:gregtech;" + "required-after:Baubles|Expanded;"
        + "required-after:harvestcraft;"
        + "required-after:Natura;"
        + "required-after:TConstruct;"
        + "required-after:miscutils;"
        + "after:betterquesting")
public class LittleHorizonsMod {

    public static final String MODID = "littlehorizons";

    @Mod.Instance(LittleHorizonsMod.MODID)
    public static LittleHorizonsMod instance;

    @SidedProxy(clientSide = "com.littlehorizons.mod.ClientProxy", serverSide = "com.littlehorizons.mod.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // Config must be read before items are created (armor value is baked into the armor material).
        LHConfig.load(event.getSuggestedConfigurationFile());
        NetworkHandler.init();
        LHItems.init();
        LHBlocks.init();
        // Update every tick, so the ride is smooth for the driver and for others.
        EntityRegistry.registerModEntity(EntityRideOnCar.class, "ride_on_car", 0, this, 80, 1, false);
        EntityRegistry.registerModEntity(EntityHighChairSeat.class, "high_chair_seat", 1, this, 80, 20, false);
        EntityRegistry.registerModEntity(EntityPottySeat.class, "potty_seat", 2, this, 80, 20, false);
        EntityRegistry.registerModEntity(EntityDunnySeat.class, "dunny_seat", 3, this, 80, 20, false);
        proxy.registerRenderers();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new LHGuiHandler());
        LHEvents events = new LHEvents();
        FMLCommonHandler.instance()
            .bus()
            .register(events);
        MinecraftForge.EVENT_BUS.register(events);
        LHAchievement.register();
        // In init: GregTech's empty cell exists, and GregTech reads the fluid containers in its postInit.
        GregTechIntegration.registerCell();
        GregTechIntegration.registerFactory();
        // Waila calls this method itself; without Waila the message is ignored.
        FMLInterModComms
            .sendMessage("Waila", "register", "com.littlehorizons.mod.integration.WailaIntegration.register");
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        // Needs the items of HarvestCraft / Natura, so it runs after all mods have registered theirs.
        LHRecipes.register();
        // In postInit, because GT++ copies the Dehydrator recipes to the Industrial Dehydrator in loadComplete.
        GregTechIntegration.registerDehydrator();
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        // After GregTech has set up its recipe maps. Soft dependency: does nothing if GregTech is not installed.
        LHRecipes.registerLate();
        GregTechIntegration.register();
        QuestMachines.register();
        TConstructIntegration.register();
        HoloInventoryIntegration.register();
        AppleCoreIntegration.register();
        proxy.loadComplete();
        // Diagnostics: the names under which the items are registered.
        net.minecraft.item.Item[] items = { LHItems.DIAPER, LHItems.MOTIVE_CLOTH, LHItems.FECES };
        for (net.minecraft.item.Item item : items) {
            FMLLog.info(
                "[LittleHorizons] registered item: %s (id %d)",
                net.minecraft.item.Item.itemRegistry.getNameForObject(item),
                net.minecraft.item.Item.getIdFromItem(item));
        }
    }

    /** Remaps legacy separate diaper items to the unified NBT-driven {@code littlehorizons:diaper} item. */
    @Mod.EventHandler
    public void missingMappings(FMLMissingMappingsEvent event) {
        for (FMLMissingMappingsEvent.MissingMapping mapping : event.get()) {
            if (mapping.type == GameRegistry.Type.ITEM && ("littlehorizons:diaper_cloth".equals(mapping.name)
                || "littlehorizons:diaper_plastic".equals(mapping.name)
                || "littlehorizons:diaper_cloth_double".equals(mapping.name)
                || "littlehorizons:diaper_plastic_double".equals(mapping.name))) {
                mapping.remap(LHItems.DIAPER);
            } else if (mapping.name.startsWith("littlehorizons:motive_outline_")) {
                mapping.ignore();
            } else if (mapping.type == GameRegistry.Type.ITEM && "littlehorizons:zinc_oxide".equals(mapping.name)) {
                // Removed item. A remap keeps the damage value, so it cannot turn into GregTech's Zincite Dust.
                mapping.ignore();
            }
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        if (LHConfig.allowOfflineLan && !event.getServer()
            .isDedicatedServer()) {
            event.getServer()
                .setOnlineMode(false);
        }
        event.registerServerCommand(new CommandMetabolism());
    }

    /** Better Questing has loaded its databases in serverStarting, and nobody is logged in yet. */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        QuestIntegration.serverStarted();
    }

    /** In single player the game goes on after this, so nothing of the closed world may be left in memory. */
    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        TableLying.clear();
        LockedPants.clear();
        ToddlerLeash.clear();
        SettingsNotice.clear();
        BlockDiaperShelf.clear();
        NetworkHandler.clear();
        QuestIntegration.clear();
    }
}
