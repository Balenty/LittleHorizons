package com.littlehorizons.mod.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.blocks.TileEntityChangingTable;
import com.littlehorizons.mod.client.model.BoxDrawer;
import com.littlehorizons.mod.client.model.CubeDef;
import com.littlehorizons.mod.client.model.TableCubes;
import com.littlehorizons.mod.items.ItemPacifier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws one part of the changing table (head with pillow, or foot). */
@SideOnly(Side.CLIENT)
public class RenderChangingTable extends TileEntitySpecialRenderer {

    public static final ResourceLocation TEXTURE = new ResourceLocation(
        LittleHorizonsMod.MODID,
        "textures/models/changing_table.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        int meta = te.getBlockMetadata();
        int facing = meta & 3;
        boolean foot = (meta & 4) != 0;
        int color = te instanceof TileEntityChangingTable ? ((TileEntityChangingTable) te).getColor() : 0;
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 1.5, z + 0.5);
        // Facing 0 = the placer looked south, the pillow end goes south (+z). Unrotated the model's -z end maps to
        // +z after the flips below.
        GL11.glRotatef(-90F * facing, 0F, 1F, 0F);
        GL11.glScalef(1F, -1F, -1F);
        drawModel(foot, false, color);
        GL11.glPopMatrix();
    }

    /** Draws the model with the floor-centre of the block as origin, in block units (1 = one block). */
    public static void drawModel(boolean foot) {
        drawModel(foot, false, 0);
    }

    /**
     * Each part only has the two legs at its outer end (the head part at the pillow, the foot part at the other
     * end), so the whole table stands on four legs. {@code allLegs} (item in hand) draws all four.
     */
    public static void drawModel(boolean foot, boolean allLegs) {
        drawModel(foot, allLegs, 0);
    }

    public static void drawModel(boolean foot, boolean allLegs, int colorIndex) {
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        int rgb = ItemPacifier.colorOf(colorIndex);
        float pr = ((rgb >> 16) & 0xFF) / 255.0F;
        float pg = ((rgb >> 8) & 0xFF) / 255.0F;
        float pb = (rgb & 0xFF) / 255.0F;
        // Lighter tint for the pillow so it contrasts gently with the colored pad.
        float kr = 0.45F + pr * 0.55F;
        float kg = 0.45F + pg * 0.55F;
        float kb = 0.45F + pb * 0.55F;
        for (CubeDef c : TableCubes.CUBES) {
            if (foot && c.name.equals("pillow")) continue; // the pillow is only on the head part
            if (foot && c.name.equals("frame_h")) continue;
            if (!foot && c.name.equals("frame_f")) continue;
            if (!allLegs && foot && c.name.startsWith("leg_n")) continue; // seam side of the foot part
            if (!allLegs && !foot && c.name.startsWith("leg_s")) continue; // seam side of the head part
            if (c.name.equals("pad")) {
                GL11.glColor4f(pr, pg, pb, 1F);
            } else if (c.name.equals("pillow")) {
                GL11.glColor4f(kr, kg, kb, 1F);
            } else {
                GL11.glColor4f(1F, 1F, 1F, 1F);
            }
            BoxDrawer.drawCube(c, 1F / 16F, TableCubes.TEXTURE_WIDTH, TableCubes.TEXTURE_HEIGHT);
        }
        GL11.glColor4f(1F, 1F, 1F, 1F);
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
