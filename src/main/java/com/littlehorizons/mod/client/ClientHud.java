package com.littlehorizons.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.ItemPacifier;
import com.littlehorizons.mod.network.ClientState;
import com.littlehorizons.mod.network.MessageRequestState;
import com.littlehorizons.mod.network.MessageState;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.undergarment.BoosterType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Layered LittleHorizons HUD:
 * <ul>
 * <li>Modular character mascot ({@code textures/gui/hud/characters/<theme>/}) with distinct expressions for all six
 * {@code Pang} states ({@code calm}, {@code delay}, {@code relief}, {@code minor}, {@code major}, {@code accident})
 * plus a dye-tinted pacifier overlay when a {@link ItemPacifier} is worn.</li>
 * <li>Single or split {@code Wet | Messy} speech bubble showing all simultaneous urge &amp; metabolism combinations
 * without alternating or hiding one channel behind the other.</li>
 * <li>Complete 8-state diaper matrix ({@code bare} warning, {@code clean}, {@code wet_light/full},
 * {@code messy_light/full}, {@code both_light/full}) plus pixel-art badges for the unlimited {@code Void Diaper}
 * (never shown as full), {@code Diaper Booster},
 * {@code Baby Powder}, and {@code Diaper Rash Cream}.</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public class ClientHud {

    /** Available built-in HUD character mascot themes under {@code textures/gui/hud/characters/}. */
    public static final String[] CHARACTERS = { "white_wolf", "husky", "tiger", "bunny", "snow_leopard",
        "golden_retriever", "fox" };

    /** Runtime switch (key binding), starts with the config value. */
    public static boolean visible = LHConfig.hudEnabled;

    // Pang ordinals: 0 None, 1 Delay, 2 Relief, 3 Minor, 4 Major, 5 Accident.
    private static final int MAJOR = 4;
    private static final double[] SPEED = { 0.8, 1.2, 0.9, 1.6, 2.4, 3.2 };
    private static final String[] FACE_STATE = { "calm", "delay", "relief", "minor", "major", "accident" };
    private static final String[] GLYPH_STATE = { "none", "delay", "relief", "minor", "major", "accident" };

    /** True while the position screen is open: it draws its own preview, so the real HUD is skipped. */
    public static boolean editing;

    private int ticks;

    private static ResourceLocation tex(String relPath) {
        return new ResourceLocation(LittleHorizonsMod.MODID, "textures/gui/hud/" + relPath + ".png");
    }

    public static String characterFolder() {
        String c = LHConfig.hudCharacter;
        if (c != null) {
            String trimmed = c.trim();
            for (String known : CHARACTERS) {
                if (known.equalsIgnoreCase(trimmed)) return known;
            }
        }
        return CHARACTERS[0];
    }

    // ---- state requests --------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !visible) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (++ticks % 20 == 0) NetworkHandler.CHANNEL.sendToServer(new MessageRequestState());
    }

    /** Do not show the state of the last world after leaving it. */
    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ClientState.latest = null;
        ClientState.rashStingUntilMs = 0L;
    }

    // ---- drawing ---------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || !visible || editing) return;
        Minecraft mc = Minecraft.getMinecraft();
        MessageState st = ClientState.latest;
        if (st == null || mc.thePlayer == null || mc.gameSettings.hideGUI) return;

        boolean wetEnabled = st.enabled[0];
        boolean messEnabled = st.enabled[1];
        boolean metabolism = wetEnabled || messEnabled;
        if (!metabolism && !st.hasDiaper) return;

        ScaledResolution res = event.resolution;
        int size = LHConfig.hudSize;
        int x0 = originX(res.getScaledWidth(), size);
        int y0 = originY(res.getScaledHeight(), size);

        int wetPang = wetEnabled ? clampPang(st.pang[0]) : 0;
        int messPang = messEnabled ? clampPang(st.pang[1]) : 0;
        boolean hasWet = st.liquids > 0;
        boolean hasMess = st.solids > 0;
        Undergarment liveWorn = Undergarment.worn(mc.thePlayer);
        boolean unlimited = liveWorn != null ? liveWorn.isUnlimited() : st.unlimitedDiaper;
        if (unlimited) {
            // The void swallows everything: clean, except for a short moment right after an accident.
            boolean[] flash = VoidFlash.update(-1, st.liquids - st.water, st.solids);
            hasWet = flash[0];
            hasMess = flash[1];
        }
        boolean wetFull = !unlimited && st.maxLiquids > 0 && st.liquids >= st.maxLiquids;
        boolean messFull = !unlimited && st.maxSolids > 0 && st.solids >= st.maxSolids;

        int paciMeta = BaublesIntegration.getWornPacifierMeta(mc.thePlayer);
        if (paciMeta < 0) paciMeta = st.pacifierMeta;

        boolean isPlastic = liveWorn != null ? liveWorn.type().plastic : st.plasticDiaper;
        boolean liveSoiled = liveWorn != null && liveWorn.isWetFull() && liveWorn.isMessyFull();
        boolean rashSting = liveSoiled && st.rashProtectSeconds <= 0
            && System.currentTimeMillis() < ClientState.rashStingUntilMs;

        drawHud(
            mc,
            x0,
            y0,
            size,
            wetEnabled,
            messEnabled,
            wetPang,
            messPang,
            st.hasDiaper,
            isPlastic,
            liveWorn != null ? liveWorn.type()
                .tint() : 0xFFFFFF,
            unlimited,
            liveWorn != null ? liveWorn.getBoosterType() : st.boosterType,
            hasWet,
            hasMess,
            wetFull,
            messFull,
            paciMeta,
            st.rashProtectKind,
            st.rashProtectSeconds,
            rashSting);
    }

    // ---- layout (shared with the position screen) -------------------------------------------------------------

    public static int hudWidth(int size) {
        return (int) (size * 2.86F);
    }

    public static int hudHeight(int size) {
        return (int) (size * 1.38F);
    }

    /** corner: 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
    public static int originX(int screenW, int size) {
        int corner = LHConfig.hudCorner;
        int offX = LHConfig.hudOffsetX;
        return (corner == 1 || corner == 3) ? screenW - hudWidth(size) - offX : offX;
    }

    public static int originY(int screenH, int size) {
        int corner = LHConfig.hudCorner;
        int offY = LHConfig.hudOffsetY;
        return (corner == 2 || corner == 3) ? screenH - hudHeight(size) - offY : offY;
    }

    /** Renders the complete layered HUD at {@code (x0, y0)}. {@code diaperTint}: RGB, see {@code DiaperType.tint()}. */
    public static void drawHud(Minecraft mc, int x0, int y0, int size, boolean wetEnabled, boolean messEnabled,
        int wetPang, int messPang, boolean hasDiaper, boolean plasticDiaper, int diaperTint, boolean unlimitedDiaper,
        int boosterType, boolean hasWet, boolean hasMess, boolean wetFull, boolean messFull, int pacifierMeta,
        int rashProtectKind, int rashProtectSeconds, boolean rashSting) {
        boolean metabolism = wetEnabled || messEnabled;
        int wPang = clampPang(wetPang);
        int mPang = clampPang(messPang);
        int facePang = Math.max(wPang, mPang);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1F, 1F, 1F, 1F);

        // 1. Speech bubble (urgent rash alert during a diaper-rash sting, otherwise normal urge bubble)
        if (rashSting) {
            float bx = x0 + size * 0.86F;
            float by = y0 - size * 0.08F;
            drawAnim2(mc, "bubbles/base_single_urgent", 3.6, bx, by, size);
            drawAnim2(mc, "bubbles/rash", 3.6, bx, by, size);
        } else if (metabolism) {
            float bx = x0 + size * 0.86F;
            float by = y0 - size * 0.08F;
            drawSpeechBubble(mc, bx, by, size, wetEnabled, messEnabled, wPang, mPang);
        }

        // 2. Character mascot + optional dye-colored Pacifier overlay (winces & shivers on rash damage)
        float shiver = rashSting ? (float) Math.sin(System.currentTimeMillis() * 0.045D) * 1.1F : 0.0F;
        float cx = x0 + shiver;
        float cy = y0 + size * 0.36F;
        String charBase = "characters/" + characterFolder() + "/";
        if (rashSting) {
            drawAnim2(mc, charBase + "rash", 3.6, cx, cy, size);
        } else {
            drawAnim2(mc, charBase + FACE_STATE[facePang], SPEED[facePang], cx, cy, size);
        }
        if (pacifierMeta >= 0) {
            int rgb = ItemPacifier.colorOf(pacifierMeta);
            float r = ((rgb >> 16) & 0xFF) / 255.0F;
            float g = ((rgb >> 8) & 0xFF) / 255.0F;
            float b = (rgb & 0xFF) / 255.0F;
            GL11.glColor4f(r, g, b, 1F);
            drawQuad(mc, tex(charBase + "pacifier_shield"), cx, cy, size);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            drawQuad(mc, tex(charBase + "pacifier_detail"), cx, cy, size);
        }

        // 3. Diaper status icon (or Bare warning when metabolism is active without a diaper) + Booster '+' badge
        float dx = x0 + size * 1.84F;
        float dy = y0 + size * 0.36F;
        if (hasDiaper) {
            String dState;
            if (hasWet && hasMess) {
                dState = (wetFull || messFull) ? "both_full" : "both_light";
            } else if (hasMess) {
                dState = messFull ? "messy_full" : "messy_light";
            } else if (hasWet) {
                dState = wetFull ? "wet_full" : "wet_light";
            } else {
                dState = "clean";
            }
            double dSpeed = rashSting ? 3.6 : ((wetFull || messFull) ? 2.2 : 1.0);
            String dFolder = plasticDiaper ? "diapers/plastic/" : "diapers/cloth/";
            GL11.glColor4f(
                (diaperTint >> 16 & 0xFF) / 255.0F,
                (diaperTint >> 8 & 0xFF) / 255.0F,
                (diaperTint & 0xFF) / 255.0F,
                1F);
            drawAnim2(mc, dFolder + dState, dSpeed, dx, dy, size);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            if (rashSting) {
                drawAnim2(mc, "badges/rash", 3.6, dx, dy, size);
            }
            if (unlimitedDiaper) {
                float vSz = Math.max(11.0F, size * 0.44F);
                drawQuad(mc, tex("badges/void"), dx + size * 0.60F, dy - size * 0.02F, vSz);
            } else if (boosterType > 0) {
                float bSz = Math.max(9.0F, size * 0.36F);
                BoosterType booster = BoosterType.byId(boosterType);
                String badge = (booster != null ? booster : BoosterType.CELLULOSE).badge;
                drawQuad(mc, tex("badges/" + badge), dx + size * 0.66F, dy + size * 0.02F, bSz);
            }
        } else if (metabolism) {
            double bareSpeed = facePang >= 3 ? 2.2 : 1.1;
            drawAnim2(mc, "diapers/bare", bareSpeed, dx, dy, size);
        }

        // 4. Baby Powder / Diaper Rash Cream protection badge + timer in the upper-right quadrant above the diaper
        if (rashProtectSeconds > 0) {
            drawProtectionBadge(mc, x0, y0, size, rashProtectKind, rashProtectSeconds);
        }

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    private static void drawSpeechBubble(Minecraft mc, float bx, float by, int size, boolean wetEnabled,
        boolean messEnabled, int wPang, int mPang) {
        if (wPang == 0 && mPang == 0) {
            drawAnim2(mc, "bubbles/base_single", SPEED[0], bx, by, size);
            String idle = (wetEnabled && messEnabled) ? "idle_both" : (wetEnabled ? "idle_wet" : "idle_mess");
            drawAnim2(mc, "bubbles/" + idle, SPEED[0], bx, by, size);
        } else if (wPang > 0 && mPang > 0) {
            boolean urgent = wPang >= MAJOR || mPang >= MAJOR;
            double bSpeed = Math.max(SPEED[wPang], SPEED[mPang]);
            drawAnim2(mc, urgent ? "bubbles/base_split_urgent" : "bubbles/base_split", bSpeed, bx, by, size);
            drawAnim2(mc, "bubbles/wet_" + GLYPH_STATE[wPang], SPEED[wPang], bx - size * 0.25F, by, size);
            drawAnim2(mc, "bubbles/mess_" + GLYPH_STATE[mPang], SPEED[mPang], bx + size * 0.22F, by, size);
        } else if (wPang > 0) {
            boolean urgent = wPang >= MAJOR;
            drawAnim2(mc, urgent ? "bubbles/base_single_urgent" : "bubbles/base_single", SPEED[wPang], bx, by, size);
            drawAnim2(mc, "bubbles/wet_" + GLYPH_STATE[wPang], SPEED[wPang], bx, by, size);
        } else {
            boolean urgent = mPang >= MAJOR;
            drawAnim2(mc, urgent ? "bubbles/base_single_urgent" : "bubbles/base_single", SPEED[mPang], bx, by, size);
            drawAnim2(mc, "bubbles/mess_" + GLYPH_STATE[mPang], SPEED[mPang], bx, by, size);
        }
    }

    private static void drawProtectionBadge(Minecraft mc, int x0, int y0, int size, int kind, int seconds) {
        String itemIcon = kind == DiaperEffects.PROTECT_CREAM ? "rash_cream" : "baby_powder_tin";
        float bSize = Math.max(10.0F, size * 0.36F);
        float bx = x0 + size * 1.92F;
        float by = y0 + size * 0.00F;
        GL11.glColor4f(1F, 1F, 1F, 1F);
        drawQuad(
            mc,
            new ResourceLocation(LittleHorizonsMod.MODID, "textures/items/" + itemIcon + ".png"),
            bx,
            by,
            bSize);

        String label = seconds >= 60 ? ((seconds + 59) / 60) + "m" : seconds + "s";
        GL11.glPushMatrix();
        GL11.glScalef(0.5F, 0.5F, 1.0F);
        mc.fontRenderer.drawStringWithShadow(
            label,
            (int) ((bx + bSize + 1.0F) * 2.0F),
            (int) ((by + bSize * 0.32F) * 2.0F),
            kind == DiaperEffects.PROTECT_CREAM ? 0xFFE680 : 0x9EE8FF);
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static int clampPang(int pang) {
        return Math.max(0, Math.min(SPEED.length - 1, pang));
    }

    /** Two-frame animation (`<prefix>1.png`, `<prefix>2.png`) running at {@code speed} frames per second. */
    private static void drawAnim2(Minecraft mc, String prefix, double speed, float x, float y, float size) {
        int frame = ((int) ((long) (System.currentTimeMillis() * speed / 1000.0) & 1)) + 1;
        drawQuad(mc, tex(prefix + frame), x, y, size);
    }

    private static void drawQuad(Minecraft mc, ResourceLocation loc, float x, float y, float size) {
        mc.getTextureManager()
            .bindTexture(loc);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + size, 0, 0, 1);
        t.addVertexWithUV(x + size, y + size, 0, 1, 1);
        t.addVertexWithUV(x + size, y, 0, 1, 0);
        t.addVertexWithUV(x, y, 0, 0, 0);
        t.draw();
    }
}
