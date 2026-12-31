package com.littlehorizons.mod.blocks;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.entity.EntityDunnySeat;
import com.littlehorizons.mod.entity.EntityToiletSeat;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The dunny (toilet). Right-click sits down; after a moment this resets the control decay (the whole pang state
 * machine) of every enabled metabolism type of the player and flushes. Facing is stored in the metadata (0-3).
 */
public class BlockDunny extends BlockContainer {

    /** Part of the message keys. */
    public static final String KEY = "dunny";

    public BlockDunny() {
        super(Material.rock);
        setBlockName(LittleHorizonsMod.MODID + ".dunny");
        setHardness(1.0F);
        setResistance(6.0F);
        setStepSound(soundTypeStone);
        setCreativeTab(ItemDiaper.TAB);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.75F, 0.9F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityDunny();
    }

    /** -1 = the world renderer draws nothing; the TileEntitySpecialRenderer draws the model. */
    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":dunny_particle"); // only used for break particles
    }

    /** The front of the dunny turns towards the player who places it. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, facing, 2);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) return true; // swing the arm on the client, do the work on the server
        if (BlockPotty.isFilled(player.getHeldItem())) {
            BlockPotty.emptyHeld(player);
            TileEntity dunny = world.getTileEntity(x, y, z);
            if (dunny instanceof TileEntityDunny) ((TileEntityDunny) dunny).flush();
            return true;
        }
        if (EntityToiletSeat.refuses(world, x, y, z, player, KEY)) return true;
        int facing = world.getBlockMetadata(x, y, z) + 2 & 3; // the player looks out of the front
        new EntityDunnySeat(world, x, y, z, facing).seat(player, facing);
        return true;
    }

    /** Server side: the player has stayed on the Dunny long enough. */
    public static void use(World world, int x, int y, int z, EntityPlayer player) {
        if (Metabolism.resetControl(player) > 0) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityDunny) ((TileEntityDunny) te).flush();
            Chat.flavor(player, "message.littlehorizons.dunny.used");
            Progress.grant(player, LHAchievement.BIG_KID);
        } else {
            Chat.warn(player, "message.littlehorizons.dunny.disabled");
        }
    }
}
