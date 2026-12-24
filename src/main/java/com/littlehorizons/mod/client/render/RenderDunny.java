package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.client.model.BoxDrawer;
import com.littlehorizons.mod.client.model.CubeDef;
import com.littlehorizons.mod.client.model.DunnyCubes;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the dunny with the boxes of the original model. */
@SideOnly(Side.CLIENT)
public class RenderDunny extends TileEntitySpecialRenderer {

    public static final ResourceLocation TEXTURE = new ResourceLocation(
        LittleHorizonsMod.MODID,
        "textures/models/dunny.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int facing = te.getBlockMetadata() & 3;
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 1.5, z + 0.5);
        // Unrotated, the model's front points south (+z). Facing 0 = the placer looked south, front goes north.
        GL11.glRotatef(180F - 90F * facing, 0F, 1F, 0F);
        GL11.glScalef(1F, -1F, -1F);
        drawModel();
        GL11.glPopMatrix();
    }

    /** Draws the model with the floor-centre of the block as origin, in block units (1 = one block). */
    public static void drawModel() {
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        for (CubeDef c : DunnyCubes.CUBES) {
            BoxDrawer.drawCube(c, 1F / 16F, DunnyCubes.TEXTURE_WIDTH, DunnyCubes.TEXTURE_HEIGHT);
        }
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
