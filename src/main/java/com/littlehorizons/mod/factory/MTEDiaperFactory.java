package com.littlehorizons.mod.factory;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.GTSoundLoop;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;

/**
 * Diaper Factory: a multiblock that makes whole Diaper Packs from the raw materials. The circuit picks the design, the
 * materials pick the diaper type, and the mode of the machine picks single or double diapers.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEDiaperFactory extends MTEExtendedPowerMultiBlockBase<MTEDiaperFactory>
    implements ISurvivalConstructable, ICasingTextureProvider, IMTERenderer {

    private static final int MODE_SINGLE = 0;

    private static final String MAIN = "main";
    // Position of the controller (~) in the shape: 4th block of the bottom layer in front.
    private static final int OFFSET_X = 3;
    private static final int OFFSET_Y = 3;
    private static final int OFFSET_Z = 0;
    /** The structure has 99 places for casings, so there is room for 24 hatches and buses. */
    private static final int MIN_CASINGS = 75;

    private static final IIconContainer FRONT = icon("front");
    private static final IIconContainer FRONT_GLOW = icon("front_glow");
    private static final IIconContainer FRONT_ACTIVE = icon("front_active");
    private static final IIconContainer FRONT_ACTIVE_GLOW = icon("front_active_glow");

    private static IStructureDefinition<MTEDiaperFactory> structure;

    interface PackRenderer {

        void render(IGregTechTileEntity tile, ExtendedFacing facing, ItemStack pack, int runTicks, double x, double y,
            double z, float partialTicks);
    }

    private static PackRenderer packRenderer;
    private static boolean packRendererLookedUp;

    private static PackRenderer packRenderer() {
        if (!packRendererLookedUp) {
            packRendererLookedUp = true;
            if (FMLCommonHandler.instance()
                .getSide()
                .isClient()) {
                try {
                    packRenderer = (PackRenderer) Class.forName("com.littlehorizons.mod.factory.DiaperFactoryRenderer")
                        .getDeclaredConstructor()
                        .newInstance();
                } catch (Throwable ignored) {
                    packRenderer = null;
                }
            }
        }
        return packRenderer;
    }

    private int casings;

    /** Server: the last product ({@link DiaperType#meta}, -1 if unknown) and design index, synced with render data. */
    private int productType = -1;
    private int productDesign;
    /** Client: the pack that is shown behind the glass. */
    private ItemStack shownPack;
    /** Server: the duration that was sent last. Client: the duration of the current run, 0 until it is known. */
    private int runTicks;

    public MTEDiaperFactory(int id, String name, String regionalName) {
        super(id, name, regionalName);
    }

    public MTEDiaperFactory(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new MTEDiaperFactory(mName);
    }

    // ---- Structure -------------------------------------------------------------------------------------------

    @Override
    public IStructureDefinition<MTEDiaperFactory> getStructureDefinition() {
        if (structure == null) {
            structure = StructureDefinition.<MTEDiaperFactory>builder()
                // Front to back, each from top to bottom. C = casing or hatch, G = glass, B = belt, - = air.
                .addShape(
                    MAIN,
                    new String[][] { { "CCCCCCC", "CGGGGGC", "CGGGGGC", "CCC~CCC" },
                        { "CCCCCCC", "C-----C", "C-----C", "CCCCCCC" }, { "CCCCCCC", "C-----C", "CBBBBBC", "CCCCCCC" },
                        { "CCCCCCC", "C-----C", "C-----C", "CCCCCCC" },
                        { "CCCCCCC", "CCCCCCC", "CCCCCCC", "CCCCCCC" } })
                .addElement('G', chainAllGlasses())
                .addElement('B', Casings.SteelGearBoxCasing.asElement())
                .addElement(
                    'C',
                    buildHatchAdder(MTEDiaperFactory.class)
                        .atLeast(InputBus, InputHatch, OutputBus, Maintenance, Energy)
                        .casingIndex(Casings.SolidSteelMachineCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(
                                MTEDiaperFactory::onCasingAdded,
                                Casings.SolidSteelMachineCasing.asElement())))
                .build();
        }
        return structure;
    }

    private void onCasingAdded() {
        casings++;
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        buildPiece(MAIN, trigger, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN, trigger, OFFSET_X, OFFSET_Y, OFFSET_Z, budget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        if (!checkPiece(MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
    }

    // ---- Look and tooltip ------------------------------------------------------------------------------------

    private static IIconContainer icon(String name) {
        return Textures.BlockIcons.custom(LittleHorizonsMod.MODID, "diaper_factory/" + name);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        return Textures.BlockIcons
            .createTextureWithCasing(this, side, facing, active, FRONT, FRONT_GLOW, FRONT_ACTIVE, FRONT_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SolidSteelMachineCasing.getCasingTexture();
    }

    /** Syncs current product and run duration to clients on change and every second for late-arriving players. */
    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (!tile.isServerSide() || mMaxProgresstime <= 0) return;
        int nextType = productType;
        int nextDesign = productDesign;
        ItemStack[] outputs = mOutputItems;
        if (outputs != null && outputs.length > 0
            && outputs[0] != null
            && outputs[0].getItem() == LHItems.DIAPER_PACK) {
            nextType = ItemDiaperPack.getType(outputs[0]).meta;
            nextDesign = ItemDiaperPack.getDesign(outputs[0])
                .index();
        }
        if (runTicks != mMaxProgresstime || productType != nextType || productDesign != nextDesign || tick % 20 == 0) {
            runTicks = mMaxProgresstime;
            productType = nextType;
            productDesign = nextDesign;
            sendRenderDataToClient(this);
        }
    }

    @Override
    public void encodeRenderData(ByteBuf buffer) {
        buffer.writeInt(runTicks);
        buffer.writeShort(productType);
        buffer.writeShort(productDesign);
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput buffer) {
        runTicks = buffer.readInt();
        int type = buffer.readShort();
        int design = buffer.readShort();
        shownPack = type >= 0 ? ItemDiaperPack.create(DiaperType.byMeta(type), DiaperDesign.byIndex(design)) : null;
    }

    @Override
    public void renderTESR(double x, double y, double z, float partialTicks) {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile == null || !tile.isClientSide() || tile.getWorld() == null || !tile.isActive()) return;
        if (shownPack == null || runTicks <= 0) return;
        PackRenderer renderer = packRenderer();
        if (renderer != null) {
            renderer.render(tile, getExtendedFacing(), shownPack, runTicks, x, y, z, partialTicks);
        }
    }

    /** GregTech only asks whether there is a sound; ours is not in its list, see {@link #createSoundLoop}. */
    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_ASSEMBLER;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected GTSoundLoop createSoundLoop(SoundResource sound) {
        return new GTSoundLoop(new ResourceLocation(LHSounds.FACTORY_LOOP), getBaseMetaTileEntity(), false, true)
            .setPosition(getSoundPosition());
    }

    /** Far enough for the whole belt, whichever way the machine is turned. */
    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x - 4, y - 4, z - 4, x + 5, y + 5, z + 5);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String anyCasing = StatCollector.translateToLocal("gt.mbtt.structure.any_casing");
        MultiblockTooltipBuilder tooltip = new MultiblockTooltipBuilder();
        tooltip.addMachineType(text("type"))
            .addInfo(text("info.pack"))
            .addInfo(text("info.circuit"))
            .addInfo(text("info.mode"))
            .addInfo(text("info.separation"))
            .addInfo(text("info.voltage"))
            .beginStructureBlock(7, 4, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing(MIN_CASINGS + "-94", Casings.SolidSteelMachineCasing.getLocalizedName(), false)
            .addCasing("10", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("5", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", anyCasing, 1)
            .addMaintenanceHatch("1", anyCasing, 1)
            .addInputBus("1+", anyCasing, 1)
            .addInputHatch("1+", anyCasing, 1)
            .addOutputBus("1+", anyCasing, 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tooltip;
    }

    private static String text(String key) {
        return StatCollector.translateToLocal("tooltip.littlehorizons.diaper_factory." + key);
    }

    // ---- Recipes ---------------------------------------------------------------------------------------------

    @Override
    public RecipeMap<?> getRecipeMap() {
        return machineMode == MODE_SINGLE ? DiaperFactory.SINGLE_RECIPES : DiaperFactory.DOUBLE_RECIPES;
    }

    @Nonnull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.<RecipeMap<?>>asList(DiaperFactory.SINGLE_RECIPES, DiaperFactory.DOUBLE_RECIPES);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            /**
             * The other types need the same materials as Plastic plus a SAP. With enough pulp for Plastic the machine
             * would make either of them, so any SAP next to it rules Plastic out. A locked recipe is the player's
             * choice.
             */
            @Nonnull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                boolean locked = isRecipeLockingEnabled() && getSingleRecipeCheck() != null;
                if (!locked && ItemDiaperPack.getType(recipe.mOutputs[0])
                    .polymer() == null && hasPolymer(inputItems)) {
                    return CheckRecipeResultRegistry.NO_RECIPE;
                }
                return super.validateRecipe(recipe);
            }
        }.setMaxParallelSupplier(this::getTrueParallel);
    }

    private static boolean hasPolymer(ItemStack[] items) {
        if (items == null) return false;
        for (ItemStack stack : items) {
            if (stack == null) continue;
            Item item = stack.getItem();
            if (item == LHItems.SAP_POWDER || item == LHItems.SURFACE_CROSSLINKED_SAP || item == LHItems.GRAPHENE_SAP) {
                return true;
            }
        }
        return false;
    }

    // ---- Mode ------------------------------------------------------------------------------------------------

    @Override
    public boolean supportsMachineModeSwitch() {
        return true;
    }

    @Override
    public String getMachineModeKey() {
        return "mode.littlehorizons.diaper_factory." + machineMode;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        setMachineMode(nextMachineMode());
        GTUtility.sendChatTrans(player, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    public void setMachineModeIcons() {
        for (String mode : MODE_ICONS) {
            machineModeIcons
                .add(com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(LittleHorizonsMod.MODID, mode));
        }
    }

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new MTEMultiBlockBaseGui<>(this).withMachineModeIcons(
            com.cleanroommc.modularui.drawable.UITexture.fullImage(LittleHorizonsMod.MODID, MODE_ICONS[0]),
            com.cleanroommc.modularui.drawable.UITexture.fullImage(LittleHorizonsMod.MODID, MODE_ICONS[1]));
    }

    private static final String[] MODE_ICONS = { "gui/overlay_button/diaper_factory_single",
        "gui/overlay_button/diaper_factory_double" };

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setString("mode", getMachineModeName());
    }

    // ---- Buttons of the controller ---------------------------------------------------------------------------

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }
}
