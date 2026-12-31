package com.littlehorizons.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import com.littlehorizons.mod.blocks.BlockDiaperPail;
import com.littlehorizons.mod.blocks.BlockPlaypenRail;
import com.littlehorizons.mod.blocks.BlockUrinePuddle;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;
import com.littlehorizons.mod.blocks.TileEntityBabyMobile;
import com.littlehorizons.mod.blocks.TileEntityChangingTable;
import com.littlehorizons.mod.blocks.TileEntityCrib;
import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;
import com.littlehorizons.mod.blocks.TileEntityDunny;
import com.littlehorizons.mod.blocks.TileEntityHighChair;
import com.littlehorizons.mod.blocks.TileEntityNightlight;
import com.littlehorizons.mod.blocks.TileEntityPlushie;
import com.littlehorizons.mod.blocks.TileEntityPotty;
import com.littlehorizons.mod.blocks.TileEntityToyBlocks;
import com.littlehorizons.mod.client.ClientEvents;
import com.littlehorizons.mod.client.ClientHud;
import com.littlehorizons.mod.client.gui.GuiShelfLabel;
import com.littlehorizons.mod.client.render.DiaperItemRenderer;
import com.littlehorizons.mod.client.render.DunnyItemRenderer;
import com.littlehorizons.mod.client.render.RenderBabyMobile;
import com.littlehorizons.mod.client.render.RenderChangingTable;
import com.littlehorizons.mod.client.render.RenderCrib;
import com.littlehorizons.mod.client.render.RenderDiaperPail;
import com.littlehorizons.mod.client.render.RenderDiaperShelf;
import com.littlehorizons.mod.client.render.RenderDunny;
import com.littlehorizons.mod.client.render.RenderHighChair;
import com.littlehorizons.mod.client.render.RenderMatDecor;
import com.littlehorizons.mod.client.render.RenderNightlight;
import com.littlehorizons.mod.client.render.RenderNothing;
import com.littlehorizons.mod.client.render.RenderPlaypen;
import com.littlehorizons.mod.client.render.RenderPlushie;
import com.littlehorizons.mod.client.render.RenderPotty;
import com.littlehorizons.mod.client.render.RenderRideOnCar;
import com.littlehorizons.mod.client.render.RenderToyBlocks;
import com.littlehorizons.mod.client.render.RenderUrinePuddle;
import com.littlehorizons.mod.client.render.TableItemRenderer;
import com.littlehorizons.mod.client.render.UnderpadItemRenderer;
import com.littlehorizons.mod.entity.EntityDunnySeat;
import com.littlehorizons.mod.entity.EntityHighChairSeat;
import com.littlehorizons.mod.entity.EntityPottySeat;
import com.littlehorizons.mod.entity.EntityRideOnCar;
import com.littlehorizons.mod.integration.ChromaticTooltipsIntegration;
import com.littlehorizons.mod.integration.DuraDisplayIntegration;
import com.littlehorizons.mod.integration.NEIBrewing;
import com.littlehorizons.mod.integration.NEIIntegration;
import com.littlehorizons.mod.integration.NEISizeBuff;
import com.littlehorizons.mod.items.LHItems;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderers() {
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_OPEN);
        ClientEvents clientEvents = new ClientEvents();
        FMLCommonHandler.instance()
            .bus()
            .register(clientEvents);
        MinecraftForge.EVENT_BUS.register(clientEvents); // render events (lying pose)
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_HUD);
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_RELEASE);
        ClientHud hud = new ClientHud();
        FMLCommonHandler.instance()
            .bus()
            .register(hud);
        MinecraftForge.EVENT_BUS.register(hud); // RenderGameOverlayEvent
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityDunny.class, new RenderDunny());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.DUNNY), new DunnyItemRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityChangingTable.class, new RenderChangingTable());
        MinecraftForgeClient
            .registerItemRenderer(Item.getItemFromBlock(LHBlocks.CHANGING_TABLE), new TableItemRenderer());

        RenderBabyMobile mobileRender = new RenderBabyMobile();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityBabyMobile.class, mobileRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.BABY_MOBILE), mobileRender);

        RenderPlushie plushieRender = new RenderPlushie();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityPlushie.class, plushieRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.PLUSHIE), plushieRender);

        RenderDiaperShelf shelfRender = new RenderDiaperShelf();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityDiaperShelf.class, shelfRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.DIAPER_SHELF), shelfRender);

        RenderNightlight lightRender = new RenderNightlight();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityNightlight.class, lightRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.NIGHTLIGHT), lightRender);

        RenderToyBlocks blocksRender = new RenderToyBlocks();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityToyBlocks.class, blocksRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.TOY_BLOCKS), blocksRender);

        RenderCrib cribRender = new RenderCrib();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCrib.class, cribRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.CRIB), cribRender);

        RenderHighChair chairRender = new RenderHighChair();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityHighChair.class, chairRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.HIGH_CHAIR), chairRender);
        RenderingRegistry.registerEntityRenderingHandler(EntityHighChairSeat.class, new RenderNothing());

        RenderPotty pottyRender = new RenderPotty();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityPotty.class, pottyRender);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.POTTY), pottyRender);
        RenderingRegistry.registerEntityRenderingHandler(EntityPottySeat.class, new RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(EntityDunnySeat.class, new RenderNothing());

        MatDecor.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderMatDecor());
        BlockDiaperPail.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderDiaperPail());
        BlockPlaypenRail.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderPlaypen());

        RenderRideOnCar carRender = new RenderRideOnCar();
        RenderingRegistry.registerEntityRenderingHandler(EntityRideOnCar.class, carRender);
        MinecraftForgeClient.registerItemRenderer(LHItems.RIDE_ON_CAR, carRender);
        BlockUrinePuddle.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderUrinePuddle());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(LHBlocks.UNDERPAD), new UnderpadItemRenderer());
        if (!Loader.isModLoaded("duradisplay")) {
            MinecraftForgeClient.registerItemRenderer(LHItems.DIAPER, new DiaperItemRenderer());
        }
    }

    @Override
    public void openShelfLabelGui(int x, int y, int z, String current) {
        Minecraft.getMinecraft()
            .displayGuiScreen(new GuiShelfLabel(x, y, z, current));
    }

    @Override
    public void loadComplete() {
        DuraDisplayIntegration.register();
        ChromaticTooltipsIntegration.register();
        NEIIntegration.register();
        NEISizeBuff.register();
        NEIBrewing.register();
    }
}
