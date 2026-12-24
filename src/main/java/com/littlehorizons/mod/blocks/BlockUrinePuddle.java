package com.littlehorizons.mod.blocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLogic;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.items.ItemCleaningTool;
import com.littlehorizons.mod.table.TableLying;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A thin, slippery, semi-transparent puddle left behind by a wet accident without a diaper or when a full diaper
 * leaks. Cannot be broken directly (wipe it up with a Rag or Mop instead), disappears if the block below is removed,
 * and evaporates on its own after roughly {@link LHConfig#puddleEvaporateSeconds} seconds via random ticks.
 */
public class BlockUrinePuddle extends Block {

    /** Interval between scheduled puddle evaporation / rain-wash checks (10 seconds). */
    private static final int CHECK_INTERVAL_TICKS = 200;

    /** Average evaporation time in seconds when exposed to direct rain. */
    private static final double RAIN_EVAPORATE_SECONDS = 30.0D;

    /** Maximum Manhattan radius a puddle can overflow into when repeated accidents happen on the same spot. */
    private static final int MAX_SPREAD_RADIUS = 3;

    /** Maximum horizontal radius searched when the player's own block cannot hold a puddle (e.g. slab, stairs). */
    private static final int NEARBY_SEARCH_RADIUS = 2;

    /** Maximum number of blocks a spilling puddle may drop down over an edge (never flows upward). */
    private static final int MAX_DROP = 8;

    private static final int[] DX = { 1, -1, 0, 0 };
    private static final int[] DZ = { 0, 0, 1, -1 };

    /** Harvest tool class recognized by Rag and Mop so WAILA shows Harvestable when holding them. */
    public static final String HARVEST_TOOL = "mop";

    /** Non-solid, non-blocking material like circuits, but requiring the wiping tool for Forge/WAILA harvest checks. */
    private static final Material PUDDLE_MATERIAL = new MaterialLogic(MapColor.yellowColor) {

        {
            setRequiresTool();
        }
    };

    /** Assigned by ClientProxy when registering {@code RenderUrinePuddle}. */
    public static int renderId = -1;

    @SideOnly(Side.CLIENT)
    private IIcon connectedIcon;

    public BlockUrinePuddle() {
        super(PUDDLE_MATERIAL);
        setBlockName(LittleHorizonsMod.MODID + ".urine_puddle");
        setBlockTextureName(LittleHorizonsMod.MODID + ":urine_puddle");
        setHardness(0.2F);
        setHarvestLevel(HARVEST_TOOL, 0);
        setResistance(0.5F);
        setStepSound(soundTypeCloth);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
        setTickRandomly(true);
        this.slipperiness = 0.98F;
    }

    /** Cannot be broken by hand or normal tools; only a non-full Rag or Mop can wipe it up. */
    @Override
    public float getPlayerRelativeBlockHardness(EntityPlayer player, World world, int x, int y, int z) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof ItemCleaningTool && !ItemCleaningTool.isFull(held)) {
            return 1.0F;
        }
        return 0.0F;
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
    public int getRenderBlockPass() {
        return 1; // alpha-blended transparency like ice and stained glass
    }

    @Override
    public int getRenderType() {
        return renderId >= 0 ? renderId : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":urine_puddle");
        connectedIcon = reg.registerIcon(LittleHorizonsMod.MODID + ":urine_puddle_connected");
    }

    @SideOnly(Side.CLIENT)
    public IIcon connectedIcon() {
        return connectedIcon != null ? connectedIcon : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return side == 1; // flat top face only, no stretched 1-pixel edges
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null; // walk smoothly across the puddle without stepping up
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        return false;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return null;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return y > 0 && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) {
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) {
            world.scheduleBlockUpdate(x, y, z, this, CHECK_INTERVAL_TICKS);
        }
    }

    /**
     * Evaporates on a 10-second scheduled tick: washes away in ~30 seconds on average when hit by direct rain, or
     * evaporates over 4 stages in roughly {@link LHConfig#puddleEvaporateSeconds} seconds (default 10 min) otherwise.
     */
    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        if (world.isRemote) return;
        if (!canBlockStay(world, x, y, z)) {
            world.setBlockToAir(x, y, z);
            return;
        }
        double checkSeconds = CHECK_INTERVAL_TICKS / 20.0D;
        if (isExposedToRain(world, x, y, z)) {
            if (rand.nextDouble() < checkSeconds / RAIN_EVAPORATE_SECONDS) {
                world.setBlockToAir(x, y, z);
                return;
            }
            world.scheduleBlockUpdate(x, y, z, this, CHECK_INTERVAL_TICKS);
            return;
        }

        int evapSec = LHConfig.puddleEvaporateSeconds;
        if (evapSec <= 0) {
            world.scheduleBlockUpdate(x, y, z, this, CHECK_INTERVAL_TICKS);
            return;
        }

        int steps = evapSec >= 40 ? 4 : 1;
        double stepChance = (checkSeconds * steps) / evapSec;
        if (rand.nextDouble() < stepChance) {
            int next = world.getBlockMetadata(x, y, z) + 1;
            if (next >= steps) {
                world.setBlockToAir(x, y, z);
                return;
            }
            world.setBlockMetadataWithNotify(x, y, z, next, 2);
        }
        world.scheduleBlockUpdate(x, y, z, this, CHECK_INTERVAL_TICKS);
    }

    private static boolean isExposedToRain(World world, int x, int y, int z) {
        if (!world.isRaining() || !world.canBlockSeeTheSky(x, y, z)) return false;
        net.minecraft.world.biome.BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome != null && biome.canSpawnLightningBolt();
    }

    /**
     * Server side: places a urine puddle at the player's feet. If a puddle is already there, refreshes it and flows
     * over into a random adjacent free spot (expanding layer by layer up to {@link #MAX_SPREAD_RADIUS} blocks). If the
     * player's own block cannot hold a puddle (e.g. stairs, slab, pipe, or mid-jump), drops straight down if possible
     * or searches the immediate surroundings (radius 1..2, same level or downward) for a suitable block.
     */
    public static boolean tryPlace(World world, EntityPlayer player) {
        if (world.isRemote) return false;
        TableLying.State table = TableLying.getState(player);
        if (table != null) {
            int[][] halves = MatFurniture.footAndHead(world, table.x, table.y, table.z);
            if (halves != null) return leakLying(world, table.y, halves);
        }
        if (player.isPlayerSleeping()) {
            int[][] halves = cribHalves(world, player);
            if (halves != null) return leakLying(world, player.playerLocation.posY, halves);
        }
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY);
        int z = MathHelper.floor_double(player.posZ);
        if (y <= 0 || y >= world.getHeight()) return false;

        if (BlockUnderpad.absorbAt(world, x, y, z)) return true;
        if (canPlaceAt(world, x, y, z)) {
            return world.setBlock(x, y, z, LHBlocks.URINE_PUDDLE, 0, 3);
        }
        if (world.getBlock(x, y, z) == LHBlocks.URINE_PUDDLE) {
            return refreshAndSpread(world, x, y, z);
        }

        // Standing in air (e.g. mid-jump or hanging off an edge): check straight down first.
        if (isPassable(world, x, y, z)) {
            int dropY = findDropTarget(world, x, y - 1, z);
            if (dropY > 0) {
                Block landed = world.getBlock(x, dropY, z);
                if (BlockUnderpad.absorbAt(world, x, dropY, z)) return true;
                if (landed == LHBlocks.URINE_PUDDLE) {
                    return refreshAndSpread(world, x, dropY, z);
                }
                return world.setBlock(x, dropY, z, LHBlocks.URINE_PUDDLE, 0, 3);
            }
        }

        // Own block is occupied (slab, stairs, cable, carpet, etc.): search nearby rings (radius 1, then 2).
        return placeNearby(world, x, y, z);
    }

    /**
     * Used on nighttime bedwetting / waking up. In a Crib see {@link #leakLying}. In other beds it always prefers a
     * nearby Underpad, with or without furniture on it (radius 0..2 around the wake-up / bed position, same level or 1
     * block lower) before falling back to placing a puddle.
     */
    public static boolean tryPlaceNearBed(World world, EntityPlayer player) {
        if (world.isRemote) return false;
        int[][] halves = cribHalves(world, player);
        if (halves != null) return leakLying(world, player.playerLocation.posY, halves);
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY);
        int z = MathHelper.floor_double(player.posZ);
        if (y <= 0 || y >= world.getHeight()) return false;

        if (absorbNearby(world, x, y, z, false)) return true;
        return tryPlace(world, player);
    }

    /**
     * Foot and head half of the Crib the player sleeps or slept in, or null. Uses the bed position, because the player
     * may already have been moved out of the bed.
     */
    private static int[][] cribHalves(World world, EntityPlayer player) {
        ChunkCoordinates bed = player.playerLocation;
        if (bed == null || world.getBlock(bed.posX, bed.posY, bed.posZ) != LHBlocks.CRIB) return null;
        return MatFurniture.footAndHead(world, bed.posX, bed.posY, bed.posZ);
    }

    /**
     * An accident while lying in a Crib or on a Changing Table. The crotch is over the foot half, so its Underpad is
     * used first until it is fully stained, then the one under the head half, then others nearby. If all of them are
     * fully stained, they still soak it up. Without any Underpad the puddle appears next to the foot half if possible.
     *
     * @param halves position {x, z} of the foot half and of the head half
     */
    private static boolean leakLying(World world, int y, int[][] halves) {
        for (int[] half : halves) {
            if (BlockUnderpad.absorbFresh(world, half[0], y, half[1])) return true;
        }
        for (int[] half : halves) {
            if (absorbNearby(world, half[0], y, half[1], true)) return true;
        }
        for (int[] half : halves) {
            if (absorbNearby(world, half[0], y, half[1], false)) return true;
        }
        return placeBeside(world, halves[0][0], y, halves[0][1]) || placeNearby(world, halves[0][0], y, halves[0][1])
            || placeNearby(world, halves[1][0], y, halves[1][1]);
    }

    /** A new puddle on a free spot directly beside this block (not diagonal), at the same level or below. */
    private static boolean placeBeside(World world, int x, int y, int z) {
        List<int[]> spots = new ArrayList<int[]>();
        for (int d = 0; d < 4; d++) {
            int nx = x + DX[d];
            int nz = z + DZ[d];
            int ny = findDropTarget(world, nx, y, nz);
            if (ny > 0 && canPlaceAt(world, nx, ny, nz) && MatDecor.stainAt(world, nx, ny, nz) < 0) {
                spots.add(new int[] { nx, ny, nz });
            }
        }
        if (spots.isEmpty()) return false;
        int[] pick = spots.get(world.rand.nextInt(spots.size()));
        return world.setBlock(pick[0], pick[1], pick[2], LHBlocks.URINE_PUDDLE, 0, 3);
    }

    /**
     * The closest Underpad within 2 blocks (same level or 1 block lower) soaks it up.
     *
     * @param freshOnly skips fully stained Underpads
     */
    private static boolean absorbNearby(World world, int x, int y, int z, boolean freshOnly) {
        for (int r = 0; r <= NEARBY_SEARCH_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int nx = x + dx;
                    int nz = z + dz;
                    for (int dy = 0; dy >= -1; dy--) {
                        int ny = y + dy;
                        if (ny <= 0 || MatDecor.stainAt(world, nx, ny, nz) < 0) continue;
                        if (BlockUnderpad.absorbFresh(world, nx, ny, nz) || !freshOnly) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean refreshAndSpread(World world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) > 0) {
            world.setBlockMetadataWithNotify(x, y, z, 0, 2);
        }
        return spreadFrom(world, x, y, z);
    }

    /**
     * Drops vertically from startY down to startY - MAX_DROP, returning the landing Y (free, puddle, or underpad) or
     * -1.
     */
    private static int findDropTarget(World world, int x, int startY, int z) {
        int minY = Math.max(1, startY - MAX_DROP);
        for (int ny = startY; ny >= minY; ny--) {
            Block b = world.getBlock(x, ny, z);
            if (b == LHBlocks.URINE_PUDDLE || MatDecor.stainAt(world, x, ny, z) >= 0) return ny;
            if (!isPassable(world, x, ny, z)) return -1;
            if (world.isSideSolid(x, ny - 1, z, ForgeDirection.UP)) return ny;
        }
        return -1;
    }

    /** Searches Chebyshev rings around (cx, cy, cz) for a valid spot at cy or below (never upward). */
    private static boolean placeNearby(World world, int cx, int cy, int cz) {
        for (int r = 1; r <= NEARBY_SEARCH_RADIUS; r++) {
            List<int[]> freeSpots = new ArrayList<int[]>();
            List<int[]> existingPuddles = new ArrayList<int[]>();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int nx = cx + dx;
                    int nz = cz + dz;
                    int ny = findDropTarget(world, nx, cy, nz);
                    if (ny <= 0) continue;
                    Block found = world.getBlock(nx, ny, nz);
                    if (MatDecor.stainAt(world, nx, ny, nz) >= 0) {
                        BlockUnderpad.absorb(world, nx, ny, nz);
                        return true;
                    }
                    if (found == LHBlocks.URINE_PUDDLE) {
                        existingPuddles.add(new int[] { nx, ny, nz });
                    } else {
                        freeSpots.add(new int[] { nx, ny, nz });
                    }
                }
            }
            if (!freeSpots.isEmpty()) {
                int[] pick = freeSpots.get(world.rand.nextInt(freeSpots.size()));
                return world.setBlock(pick[0], pick[1], pick[2], LHBlocks.URINE_PUDDLE, 0, 3);
            }
            if (!existingPuddles.isEmpty()) {
                int[] pick = existingPuddles.get(world.rand.nextInt(existingPuddles.size()));
                if (refreshAndSpread(world, pick[0], pick[1], pick[2])) return true;
            }
        }
        return false;
    }

    private static boolean spreadFrom(World world, int startX, int startY, int startZ) {
        Queue<int[]> frontier = new ArrayDeque<int[]>();
        Set<Long> visited = new HashSet<Long>();
        frontier.add(new int[] { startX, startY, startZ });
        visited.add(pack(startX, startY, startZ));

        for (int depth = 0; depth < MAX_SPREAD_RADIUS && !frontier.isEmpty(); depth++) {
            int layerSize = frontier.size();
            List<int[]> underpads = new ArrayList<int[]>();
            List<int[]> candidates = new ArrayList<int[]>();
            for (int i = 0; i < layerSize; i++) {
                int[] cur = frontier.poll();
                int cx = cur[0];
                int cy = cur[1];
                int cz = cur[2];
                for (int d = 0; d < 4; d++) {
                    int nx = cx + DX[d];
                    int nz = cz + DZ[d];
                    if (Math.abs(nx - startX) + Math.abs(nz - startZ) > MAX_SPREAD_RADIUS) continue;
                    // Flow at the same level or drop downward over edges, never upward.
                    int minY = Math.max(1, cy - MAX_DROP);
                    for (int ny = cy; ny >= minY; ny--) {
                        Block b = world.getBlock(nx, ny, nz);
                        if (MatDecor.stainAt(world, nx, ny, nz) >= 0) {
                            if (visited.add(pack(nx, ny, nz))) {
                                underpads.add(new int[] { nx, ny, nz });
                            }
                            break;
                        }
                        if (b == LHBlocks.URINE_PUDDLE) {
                            if (visited.add(pack(nx, ny, nz))) {
                                frontier.add(new int[] { nx, ny, nz });
                            }
                            break;
                        }
                        if (!isPassable(world, nx, ny, nz)) break; // wall or liquid blocks flow
                        if (world.isSideSolid(nx, ny - 1, nz, ForgeDirection.UP)) {
                            if (visited.add(pack(nx, ny, nz))) {
                                candidates.add(new int[] { nx, ny, nz });
                            }
                            break;
                        }
                    }
                }
            }
            // Always prefer an adjacent Underpad to soak up the spill before wetting another floor block.
            if (!underpads.isEmpty()) {
                int[] pick = underpads.get(world.rand.nextInt(underpads.size()));
                BlockUnderpad.absorb(world, pick[0], pick[1], pick[2]);
                return true;
            }
            if (!candidates.isEmpty()) {
                int[] pick = candidates.get(world.rand.nextInt(candidates.size()));
                return world.setBlock(pick[0], pick[1], pick[2], LHBlocks.URINE_PUDDLE, 0, 3);
            }
        }
        return false;
    }

    private static boolean canPlaceAt(World world, int x, int y, int z) {
        return y > 0 && world.isSideSolid(x, y - 1, z, ForgeDirection.UP) && isPassable(world, x, y, z);
    }

    private static boolean isPassable(World world, int x, int y, int z) {
        Block existing = world.getBlock(x, y, z);
        if (existing == LHBlocks.URINE_PUDDLE) return false;
        if (existing.getMaterial()
            .isLiquid()) return false;
        return existing.isAir(world, x, y, z) || existing.isReplaceable(world, x, y, z);
    }

    private static long pack(int x, int y, int z) {
        return (((long) (x & 0x3FFFFFF)) << 38) | (((long) (z & 0x3FFFFFF)) << 12) | (y & 0xFFFL);
    }
}
