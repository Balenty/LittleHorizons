package com.littlehorizons.mod.factory;

import java.nio.FloatBuffer;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Draws the Diaper Packs that move over the belt behind the glass, from left to right as seen from the front. */
@SideOnly(Side.CLIENT)
final class DiaperFactoryRenderer implements MTEDiaperFactory.PackRenderer {

    /** The packs move one block above the belt, seen from the controller. */
    private static final int BLOCKS_UP = 2;
    private static final int BLOCKS_BACK = 2;

    private static final int PACKS = 3;
    /** Blocks between two packs. */
    private static final double SPACING = 2.0;
    /** A pack crosses the machine once per run, but never faster than this: it would only flicker. */
    private static final int MIN_TICKS = 40;
    /** The inside reaches from -2.5 to 2.5. The packs start and end inside the walls, where nobody sees it. */
    private static final double START = -SPACING * PACKS / 2;

    private static final float SCALE = 1.3F;
    /** Lets the packs stand on the belt; the belt ends half a block below the center. */
    private static final double HEIGHT = -0.41;
    /** Block light inside while the machine works, so the packs can be seen at night too. */
    private static final int MIN_LIGHT = 12;

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    /** Reused across frames so rendering does not fire EntityConstructing events every tick. */
    private EntityItem cachedEntity;

    DiaperFactoryRenderer() {}

    /** {@code runTicks}: duration of the current run; the longer it is, the slower the packs move. */
    @Override
    public void render(IGregTechTileEntity tile, ExtendedFacing facing, ItemStack pack, int runTicks, double x,
        double y, double z, float partialTicks) {
        World world = tile.getWorld();
        ForgeDirection up = facing.getRelativeUpInWorld();
        ForgeDirection back = facing.getRelativeBackInWorld();
        int dx = up.offsetX * BLOCKS_UP + back.offsetX * BLOCKS_BACK;
        int dy = up.offsetY * BLOCKS_UP + back.offsetY * BLOCKS_BACK;
        int dz = up.offsetZ * BLOCKS_UP + back.offsetZ * BLOCKS_BACK;

        float oldLightX = OpenGlHelper.lastBrightnessX;
        float oldLightY = OpenGlHelper.lastBrightnessY;
        int light = world.getLightBrightnessForSkyBlocks(
            tile.getXCoord() + dx,
            tile.getYCoord() + dy,
            tile.getZCoord() + dz,
            MIN_LIGHT);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >>> 16);

        if (cachedEntity == null || cachedEntity.worldObj != world) {
            cachedEntity = new EntityItem(world, 0, 0, 0, pack);
            cachedEntity.hoverStart = 0.0F;
        } else {
            cachedEntity.setEntityItemStack(pack);
        }

        GL11.glPushAttrib(GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        boolean prevInFrame = RenderItem.renderInFrame;
        try {
            GL11.glTranslated(x + 0.5 + dx, y + 0.5 + dy, z + 0.5 + dz);
            multiplyAxes(up, back.getOpposite());
            // The item lighting would make the packs much darker if the machine faces east or west.
            GL11.glDisable(GL11.GL_LIGHTING);

            int ticks = Math.max(MIN_TICKS, runTicks);
            double length = SPACING * PACKS;
            double moved = (world.getTotalWorldTime() % ticks + partialTicks) / ticks * length;
            RenderItem.renderInFrame = true;
            for (int i = 0; i < PACKS; i++) {
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(START + (i * SPACING + moved) % length, HEIGHT, 0);
                    GL11.glScalef(SCALE, SCALE, SCALE);
                    RenderManager.instance.renderEntityWithPosYaw(cachedEntity, 0, 0, 0, 0, 0);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            RenderItem.renderInFrame = prevInFrame;
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldLightX, oldLightY);
        }
    }

    /**
     * Turns the axes so that y points up in the machine and z out of its front. x then points to the right for someone
     * who looks at the front, also if the structure is mirrored.
     */
    private static void multiplyAxes(ForgeDirection up, ForgeDirection front) {
        MATRIX.clear();
        MATRIX.put(up.offsetY * front.offsetZ - up.offsetZ * front.offsetY)
            .put(up.offsetZ * front.offsetX - up.offsetX * front.offsetZ)
            .put(up.offsetX * front.offsetY - up.offsetY * front.offsetX)
            .put(0F);
        putAxis(up);
        putAxis(front);
        MATRIX.put(0F)
            .put(0F)
            .put(0F)
            .put(1F);
        MATRIX.flip();
        GL11.glMultMatrix(MATRIX);
    }

    private static void putAxis(ForgeDirection axis) {
        MATRIX.put(axis.offsetX)
            .put(axis.offsetY)
            .put(axis.offsetZ)
            .put(0F);
    }
}
