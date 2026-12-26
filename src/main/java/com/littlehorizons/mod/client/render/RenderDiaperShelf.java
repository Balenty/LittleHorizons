package com.littlehorizons.mod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityDiaperShelf;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 3D wooden 2x2 Diaper Shelf TESR showing stored diapers/items visually in each compartment + count badge. */
@SideOnly(Side.CLIENT)
public class RenderDiaperShelf extends TileEntitySpecialRenderer implements IItemRenderer {

    /** Item count from which a compartment looks full (16 layers), independent of its real capacity. */
    private static final int FULL_LOOK_COUNT = 32;

    /**
     * { frame, dividers, text } per block metadata. Item lighting multiplies top faces by about 1.37 and clamps at 255,
     * fronts get about 0.65 (north/south) or 0.44 (east/west). Preview: scripts/PreviewShelfColors.java.
     */
    private static final int[][] COLORS = { { 0xC49562, 0x9C7144, 0xFFF5E6 }, // 0 Wood (Brown Dye)
        { 0xD98A3A, 0xAE6D2C, 0xFFF5E6 }, // 1 Orange
        { 0xB85AB8, 0x924592, 0xFFF5E6 }, // 2 Magenta
        { 0x7DB4D8, 0x6190AE, 0xFFF5E6 }, // 3 Light Blue
        { 0xD9BC45, 0xAE9635, 0xFFF5E6 }, // 4 Yellow
        { 0x84BE4A, 0x69983B, 0xFFF5E6 }, // 5 Lime
        { 0xD98FA8, 0xAE7286, 0xFFF5E6 }, // 6 Pink
        { 0x62676E, 0x4C5056, 0xFFF5E6 }, // 7 Gray
        { 0xA4A9AF, 0x82868B, 0xFFF5E6 }, // 8 Light Gray
        { 0x3F9AA2, 0x317980, 0xFFF5E6 }, // 9 Cyan
        { 0x8554B8, 0x694292, 0xFFF5E6 }, // 10 Purple
        { 0x4462B8, 0x354D92, 0xFFF5E6 }, // 11 Blue
        { 0xF0F0F2, 0xDCDDE1, 0x100C08 }, // 12 White
        { 0x4C8A42, 0x3B6D34, 0xFFF5E6 }, // 13 Green
        { 0xBC4545, 0x953636, 0xFFF5E6 }, // 14 Red
        { 0x2F3238, 0x4A4E57, 0xFFF5E6 } // 15 Black
    };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityDiaperShelf shelf = te instanceof TileEntityDiaperShelf ? (TileEntityDiaperShelf) te : null;
        int facing = shelf != null ? (shelf.facing & 3) : 0;
        int color = shelf != null && te.getWorldObj() != null ? te.getBlockMetadata() & 15 : 0;
        int textColor = COLORS[color][2];

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(-90.0F * facing, 0F, 1F, 0F);
        drawFrame(color);

        if (shelf != null && te.getWorldObj() != null) {
            for (int i = 0; i < TileEntityDiaperShelf.SLOTS; i++) {
                ItemStack tmpl = shelf.getTemplate(i);
                int count = shelf.getCount(i);
                boolean locked = shelf.isLocked(i);
                if (tmpl == null || count <= 0 && !locked) continue;
                boolean ghost = count <= 0; // empty but locked: one pale item
                int col = i % 2;
                int row = i / 2;
                double cx = col == 0 ? -0.22 : 0.22;
                double cy = row == 0 ? 0.62 : 0.16;

                EntityItem ei = new EntityItem(te.getWorldObj(), 0, 0, 0, tmpl.copy());
                ei.hoverStart = 0.0F;
                RenderItem.renderInFrame = true;
                boolean playmat = tmpl.getItem() == Item.getItemFromBlock(LHBlocks.PLAYMAT);
                boolean underpad = tmpl.getItem() == Item.getItemFromBlock(LHBlocks.UNDERPAD);
                // The Underpad renderer draws a smaller, lower centered pad than the item sprites.
                double y0 = underpad ? cy + 0.034 : cy;
                float scale = underpad ? 1.1F : 0.65F;
                // One layer per 2 items; from FULL_LOOK_COUNT items on the compartment looks full
                int layers = ghost ? 1 : count == 2 ? 2 : (Math.min(count, FULL_LOOK_COUNT) + 1) / 2;
                double zFront = ghost ? 0.30 : 0.42;
                double zStep = 0.74 / 15.0; // spans from +0.42 (front) back to -0.32 (back wall) at max fill
                for (int k = 0; k < layers; k++) {
                    if (playmat) {
                        drawPlaymat(tmpl.getItemDamage(), cx, cy + 0.095, zFront - k * zStep);
                        continue;
                    }
                    GL11.glPushMatrix();
                    GL11.glTranslated(cx, y0, zFront - k * zStep);
                    GL11.glScalef(scale, scale, scale);
                    RenderManager.instance.renderEntityWithPosYaw(ei, 0, 0, 0, 0, 0);
                    GL11.glPopMatrix();
                }
                GL11.glColor4f(1F, 1F, 1F, 1F); // tinted items (Baby Bottle, Pacifier) leave their color behind
                RenderItem.renderInFrame = false;
                if (ghost) drawVeil(col, row, COLORS[color][0]);

                // Small count label centered on the bar below the compartment (same size as the shelf label)
                GL11.glPushMatrix();
                GL11.glTranslated(cx, row == 0 ? 0.50 : 0.04, row == 0 ? 0.482 : 0.502);
                GL11.glScalef(0.0075F, -0.0075F, 0.0075F);
                GL11.glDisable(GL11.GL_LIGHTING);
                String txt = String.valueOf(count);
                int w = Minecraft.getMinecraft().fontRenderer.getStringWidth(txt);
                int left = -(locked ? w + 7 : w) / 2;
                Minecraft.getMinecraft().fontRenderer.drawString(txt, left, -4, textColor);
                if (locked) drawPadlock(left + w + 1, -4, textColor);
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glPopMatrix();
            }

            // Shelf label in small letters on the front of the top bar
            String label = shelf.getLabel();
            if (label != null && !label.isEmpty()) {
                GL11.glPushMatrix();
                GL11.glTranslated(0.0, 0.96, 0.502);
                GL11.glScalef(0.0075F, -0.0075F, 0.0075F);
                GL11.glDisable(GL11.GL_LIGHTING);
                String txt = Minecraft.getMinecraft().fontRenderer.trimStringToWidth(label, 124);
                int w = Minecraft.getMinecraft().fontRenderer.getStringWidth(txt);
                Minecraft.getMinecraft().fontRenderer.drawString(txt, -w / 2, -4, textColor);
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glPopMatrix();
            }
        }
        GL11.glPopMatrix();
    }

    /** Covers a compartment with a translucent pane in the color of the shelf, so the item behind it looks pale. */
    private static void drawVeil(int col, int row, int rgb) {
        double x0 = col == 0 ? -0.42 : 0.04;
        double x1 = col == 0 ? -0.04 : 0.42;
        double y0 = row == 0 ? 0.54 : 0.08;
        double y1 = row == 0 ? 0.92 : 0.46;
        double z = 0.46;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // Unlit, so about as dark as the lit back wall behind it
        t.setColorRGBA((rgb >> 16 & 255) * 3 / 5, (rgb >> 8 & 255) * 3 / 5, (rgb & 255) * 3 / 5, 150);
        t.addVertex(x0, y0, z);
        t.addVertex(x1, y0, z);
        t.addVertex(x1, y1, z);
        t.addVertex(x0, y1, z);
        t.draw();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /** A 5x7 pixel padlock next to the count, in the same coordinates as the text. */
    private static void drawPadlock(int x, int y, int rgb) {
        int argb = 0xFF000000 | rgb;
        Gui.drawRect(x + 1, y, x + 4, y + 1, argb);
        Gui.drawRect(x + 1, y + 1, x + 2, y + 3, argb);
        Gui.drawRect(x + 3, y + 1, x + 4, y + 3, argb);
        Gui.drawRect(x, y + 3, x + 5, y + 7, argb);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /** Draws one Playmat standing upright with its pattern to the front; the position is its center. */
    private void drawPlaymat(int meta, double x, double y, double z) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(0.34F, 0.34F, 0.34F);
        // renderBlockAsItem centers a full cube, the mat only fills its lowest 1/16
        GL11.glTranslatef(0.0F, 0.46875F, 0.0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        bindTexture(TextureMap.locationBlocksTexture);
        RenderBlocks.getInstance()
            .renderBlockAsItem(LHBlocks.PLAYMAT, meta, 1.0F);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    /**
     * Frame and back wall as one closed surface: each row is a normal followed by four corners. Every outer side is a
     * single quad and neighbouring quads share their exact corners, so no seam can open between them.
     */
    // spotless:off
    private static final double[][] SHELL = {
        // Outer sides: top, bottom, left, right, back
        { 0, 1, 0, -0.50, 1.00, -0.50, -0.50, 1.00, 0.50, 0.50, 1.00, 0.50, 0.50, 1.00, -0.50 },
        { 0, -1, 0, -0.50, 0.00, -0.50, 0.50, 0.00, -0.50, 0.50, 0.00, 0.50, -0.50, 0.00, 0.50 },
        { -1, 0, 0, -0.50, 0.00, -0.50, -0.50, 0.00, 0.50, -0.50, 1.00, 0.50, -0.50, 1.00, -0.50 },
        { 1, 0, 0, 0.50, 0.00, -0.50, 0.50, 1.00, -0.50, 0.50, 1.00, 0.50, 0.50, 0.00, 0.50 },
        { 0, 0, -1, -0.50, 0.00, -0.50, -0.50, 1.00, -0.50, 0.50, 1.00, -0.50, 0.50, 0.00, -0.50 },
        // Front rim, mitred at the corners: top, bottom, left, right
        { 0, 0, 1, -0.42, 0.92, 0.50, 0.42, 0.92, 0.50, 0.50, 1.00, 0.50, -0.50, 1.00, 0.50 },
        { 0, 0, 1, -0.50, 0.00, 0.50, 0.50, 0.00, 0.50, 0.42, 0.08, 0.50, -0.42, 0.08, 0.50 },
        { 0, 0, 1, -0.50, 0.00, 0.50, -0.42, 0.08, 0.50, -0.42, 0.92, 0.50, -0.50, 1.00, 0.50 },
        { 0, 0, 1, 0.50, 0.00, 0.50, 0.50, 1.00, 0.50, 0.42, 0.92, 0.50, 0.42, 0.08, 0.50 },
        // Inner sides: ceiling, floor, left, right, back wall
        { 0, -1, 0, -0.42, 0.92, -0.40, 0.42, 0.92, -0.40, 0.42, 0.92, 0.50, -0.42, 0.92, 0.50 },
        { 0, 1, 0, -0.42, 0.08, -0.40, -0.42, 0.08, 0.50, 0.42, 0.08, 0.50, 0.42, 0.08, -0.40 },
        { 1, 0, 0, -0.42, 0.08, -0.40, -0.42, 0.92, -0.40, -0.42, 0.92, 0.50, -0.42, 0.08, 0.50 },
        { -1, 0, 0, 0.42, 0.08, -0.40, 0.42, 0.08, 0.50, 0.42, 0.92, 0.50, 0.42, 0.92, -0.40 },
        { 0, 0, 1, -0.42, 0.08, -0.40, 0.42, 0.08, -0.40, 0.42, 0.92, -0.40, -0.42, 0.92, -0.40 },
    };
    // spotless:on

    public static void drawFrame(int color) {
        RenderUtil.beginColorBoxes();
        int wood = COLORS[color & 15][0];
        int woodDark = COLORS[color & 15][1];

        for (double[] quad : SHELL) {
            RenderUtil.quadRgb(quad, wood);
        }
        // Center dividers: their ends sit 0.01 inside the frame and the back wall, never near an outer face
        RenderUtil.boxRgb(-0.43, 0.46, -0.41, 0.43, 0.54, 0.48, woodDark);
        RenderUtil.boxRgb(-0.04, 0.07, -0.41, 0.04, 0.46, 0.48, woodDark);
        RenderUtil.boxRgb(-0.04, 0.54, -0.41, 0.04, 0.93, 0.48, woodDark);
        RenderUtil.endColorBoxes();
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0F, -0.5F, 0F);
        } else {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
            GL11.glScalef(0.85F, 0.85F, 0.85F);
        }
        drawFrame(item.getItemDamage());
        GL11.glPopMatrix();
    }
}
