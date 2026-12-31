package com.littlehorizons.mod.blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.entity.EntityPottySeat;
import com.littlehorizons.mod.entity.EntityToiletSeat;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.metabolism.MetabolismState;
import com.littlehorizons.mod.metabolism.MetabolismType;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Potty: a small, cheap toilet in 16 colors. Sitting on it for a moment does the same as the Dunny, but it must be
 * emptied after {@link TileEntityPotty#CAPACITY} uses.
 */
public class BlockPotty extends BlockContainer {

    /** Part of the message keys. */
    public static final String KEY = "potty";

    /** Height of the seat; the backrest above it does not block the way. */
    private static final double SEAT = 0.3125D;

    public BlockPotty() {
        super(Material.wood);
        setBlockName(LittleHorizonsMod.MODID + ".potty");
        setHardness(0.4F);
        setStepSound(soundTypeWood);
        setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.6F, 0.75F);
        setCreativeTab(ItemDiaper.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityPotty();
    }

    /** Only the bowl blocks the way. */
    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x + minX, y, z + minZ, x + maxX, y + SEAT, z + maxZ);
    }

    @Override
    public int getRenderType() {
        return MatDecor.renderId;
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
        blockIcon = reg.registerIcon("quartz_block_side");
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < ItemPacifier.COLOR_KEYS.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 2.5D) & 3;
        int color = stack.getItemDamage() & 15;
        world.setBlockMetadataWithNotify(x, y, z, color, 2);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityPotty) {
            TileEntityPotty p = (TileEntityPotty) te;
            p.color = color;
            p.uses = TileEntityPotty.usesOf(stack);
            p.wet = TileEntityPotty.wetOf(stack);
            p.messy = TileEntityPotty.messyOf(stack);
            p.facing = facing;
            p.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    private static int colorAt(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityPotty ? ((TileEntityPotty) te).color & 15 : 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 15;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        ItemStack stack = new ItemStack(this, 1, meta & 15);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityPotty) {
            TileEntityPotty p = (TileEntityPotty) te;
            stack.setItemDamage(p.color & 15);
            TileEntityPotty.setContents(stack, p.uses, p.wet, p.messy);
        }
        drops.add(stack);
        return drops;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (willHarvest) return true; // removed in harvestBlock, the drops still need the tile entity
        int mat = MatDecor.takeMat(world, x, y, z);
        boolean removed = super.removedByPlayer(world, player, x, y, z, false);
        MatDecor.restore(world, x, y, z, mat);
        return removed;
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        super.harvestBlock(world, player, x, y, z, meta);
        if (world.getBlock(x, y, z) != this) return; // already removed by the caller
        int mat = MatDecor.takeMat(world, x, y, z);
        world.setBlockToAir(x, y, z);
        MatDecor.restore(world, x, y, z, mat);
    }

    /** The item always drops, see {@link #onBlockExploded}. */
    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        dropBlockAsItem(world, x, y, z, colorAt(world, x, y, z), 0);
        int mat = MatDecor.takeMat(world, x, y, z);
        super.onBlockExploded(world, x, y, z, explosion);
        MatDecor.restore(world, x, y, z, mat);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        MatDecor.checkMatSupport(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        MatDecor.dropIfLeft(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return colorAt(world, x, y, z);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(this, 1, colorAt(world, x, y, z));
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPotty)) return false;
        if (!world.isRemote) {
            TileEntityPotty p = (TileEntityPotty) te;
            p.facing = (p.facing + 1) & 3;
            p.markDirty();
            world.markBlockForUpdate(x, y, z);
            world.playSoundEffect(x + 0.5, y + 0.4, z + 0.5, "step.wood", 0.5F, 1.2F);
        }
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (BlockToyBlocks.isWrench(player.getHeldItem())) {
            return rotateBlock(world, x, y, z, ForgeDirection.UP);
        }
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPotty)) return true;
        TileEntityPotty potty = (TileEntityPotty) te;
        if (potty.uses > 0 && takeWater(player)) {
            giveFeces(player, potty.messy);
            potty.uses = 0;
            potty.wet = 0;
            potty.messy = 0;
            sync(potty);
            emptied(player);
            return true;
        }
        sit(potty, player);
        return true;
    }

    private static void sync(TileEntityPotty potty) {
        potty.markDirty();
        potty.getWorldObj()
            .markBlockForUpdate(potty.xCoord, potty.yCoord, potty.zCoord);
    }

    private static void sit(TileEntityPotty potty, EntityPlayer player) {
        World world = potty.getWorldObj();
        int x = potty.xCoord;
        int y = potty.yCoord;
        int z = potty.zCoord;
        if (EntityToiletSeat.refuses(world, x, y, z, player, KEY)) return;
        if (potty.uses >= TileEntityPotty.CAPACITY) {
            Chat.warn(player, "message.littlehorizons.potty.full");
            return;
        }
        new EntityPottySeat(world, x, y, z, potty.facing).seat(player, potty.facing);
    }

    /** Server side: the player has stayed on the Potty long enough. */
    public static void use(World world, int x, int y, int z, EntityPlayer player) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPotty)) return;
        TileEntityPotty potty = (TileEntityPotty) te;
        if (Metabolism.resetControl(player) <= 0) {
            Chat.warn(player, "message.littlehorizons.potty.disabled");
            return;
        }
        if (potty.uses < TileEntityPotty.CAPACITY) potty.uses++;
        if (MetabolismState.load(player, MetabolismType.Wet).enabled && potty.wet < potty.uses) potty.wet++;
        if (MetabolismState.load(player, MetabolismType.Mess).enabled && potty.messy < potty.uses) potty.messy++;
        sync(potty);
        world.playSoundEffect(x + 0.5, y + 0.3, z + 0.5, "game.player.swim.splash", 0.25F, 1.5F);
        Chat.flavor(player, "message.littlehorizons.potty.used");
    }

    // ---- emptying --------------------------------------------------------------------------------------------

    /** True if this is a Potty with something in it. */
    public static boolean isFilled(ItemStack stack) {
        return stack != null && stack.getItem() == Item.getItemFromBlock(LHBlocks.POTTY)
            && TileEntityPotty.usesOf(stack) > 0;
    }

    /** Server side: empties the Potty in the player's hand (Dunny, Cauldron). */
    public static void emptyHeld(EntityPlayer player) {
        ItemStack stack = player.getHeldItem();
        if (!isFilled(stack)) return;
        int feces = TileEntityPotty.messyOf(stack) * stack.stackSize;
        TileEntityPotty.setContents(stack, 0, 0, 0);
        giveFeces(player, feces);
        player.inventoryContainer.detectAndSendChanges();
        emptied(player);
    }

    private static void emptied(EntityPlayer player) {
        player.worldObj.playSoundAtEntity(player, "game.player.swim.splash", 0.4F, 1.1F);
        Chat.flavor(player, "message.littlehorizons.potty.emptied");
    }

    private static void giveFeces(EntityPlayer player, int count) {
        if (count <= 0) return;
        ItemStack feces = new ItemStack(LHItems.FECES, count);
        if (!player.inventory.addItemStackToInventory(feces) && feces.stackSize > 0) {
            player.entityDropItem(feces, 0.5F);
        }
        player.inventoryContainer.detectAndSendChanges();
    }

    /** Takes one bucket of Water out of the held container (any bucket). False if it is none. */
    private static boolean takeWater(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        FluidStack fluid = held == null ? null : FluidContainerRegistry.getFluidForFilledItem(held);
        if (fluid == null || fluid.getFluid() != FluidRegistry.WATER
            || fluid.amount != FluidContainerRegistry.BUCKET_VOLUME) return false;
        if (player.capabilities.isCreativeMode) return true;
        ItemStack empty = FluidContainerRegistry.drainFluidContainer(held);
        if (--held.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, empty);
        } else if (empty != null && !player.inventory.addItemStackToInventory(empty)) {
            player.entityDropItem(empty, 0.5F);
        }
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }
}
