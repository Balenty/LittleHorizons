package com.littlehorizons.mod.client;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.littlehorizons.mod.client.gui.GuiMetabolism;
import com.littlehorizons.mod.client.model.ModelClothes;
import com.littlehorizons.mod.client.model.ModelOnesie;
import com.littlehorizons.mod.client.render.LeashRenderer;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.network.ClientState;
import com.littlehorizons.mod.network.LeashClient;
import com.littlehorizons.mod.network.LyingClient;
import com.littlehorizons.mod.network.MessageLeashPull;
import com.littlehorizons.mod.network.MessageRelease;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.network.SizeClient;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client side: the key that opens the metabolism window, and the lying pose on the changing table. */
@SideOnly(Side.CLIENT)
public class ClientEvents {

    public static final KeyBinding KEY_OPEN = new KeyBinding(
        "key.littlehorizons.metabolism",
        Keyboard.KEY_K,
        "key.categories.littlehorizons");

    /** Shows or hides the HUD. Not bound by default, bind it under Controls. */
    public static final KeyBinding KEY_HUD = new KeyBinding(
        "key.littlehorizons.hud",
        Keyboard.KEY_NONE,
        "key.categories.littlehorizons");

    /** Lets go on purpose during an urge: Wetness, with Sneak Messiness. Not bound by default. */
    public static final KeyBinding KEY_RELEASE = new KeyBinding(
        "key.littlehorizons.release",
        Keyboard.KEY_NONE,
        "key.categories.littlehorizons");

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 0 && com.littlehorizons.mod.items.LHItems.ACRYLIC_ACID != null) {
            net.minecraft.util.IIcon still = event.map.registerIcon("littlehorizons:acrylic_acid_still");
            net.minecraft.util.IIcon flow = event.map.registerIcon("littlehorizons:acrylic_acid_flow");
            com.littlehorizons.mod.items.LHItems.ACRYLIC_ACID.setIcons(still, flow);
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (KEY_HUD.isPressed()) ClientHud.visible = !ClientHud.visible;
        Minecraft mc = Minecraft.getMinecraft();
        if (KEY_RELEASE.isPressed() && mc.currentScreen == null && mc.thePlayer != null) {
            NetworkHandler.CHANNEL.sendToServer(new MessageRelease(mc.thePlayer.isSneaking()));
        }
        if (!KEY_OPEN.isPressed()) return;
        if (mc.currentScreen == null && mc.thePlayer != null) {
            mc.displayGuiScreen(new GuiMetabolism());
        }
    }

    /** Taut Toddler Leash: the server sends the pull, it is applied here because each client moves its own player. */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null) {
            // No world is open: drop all per-world client state.
            VoidFlash.clear();
            LeashClient.clear();
            LyingClient.clear();
            ClientState.clear();
            SizeClient.clear();
            return;
        }
        LeashClient.clearPullIfUnleashed(p.getEntityId());
        MessageLeashPull pull = LeashClient.currentPull();
        if (pull == null || p.isRiding()) return;
        p.motionX = pull.motionX;
        p.motionZ = pull.motionZ;
        if (pull.hop && p.onGround) p.motionY = 0.42D;
    }

    // ---- lying pose ------------------------------------------------------------------------------------------

    /** Direction the head points to for each facing 0-3: south, west, north, east. */
    private static final float[] HEAD_X = { 0F, -1F, 0F, 1F };
    private static final float[] HEAD_Z = { 1F, 0F, -1F, 0F };

    /** Half of the player's height: the body is centred on the table, so the pivot (feet) moves back by this. */
    private static final double FEET_OFFSET = 0.9;
    /** The model rotates around the feet, so half of the body thickness would sink into the pad without a lift. */
    private static final double LIFT = 0.2;

    private static final class LyingRenderFrame {

        final boolean applied;
        final float savedBody;
        final float savedPrevBody;

        LyingRenderFrame(boolean applied, float savedBody, float savedPrevBody) {
            this.applied = applied;
            this.savedBody = savedBody;
            this.savedPrevBody = savedPrevBody;
        }
    }

    private final Deque<LyingRenderFrame> renderStack = new ArrayDeque<LyingRenderFrame>();

    /**
     * Tips the player over: the body is turned to face away from the head direction, then the whole render is
     * rotated 90 degrees about the horizontal axis, so the player lies on the back with the head at the pillow end.
     * LOWEST priority, so that we only push a matrix if no other handler cancelled the render (we would never get
     * the Post event then).
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPre(RenderPlayerEvent.Pre event) {
        EntityPlayer player = event.entityPlayer;
        int facing = LyingClient.facingOf(player.getEntityId());
        if (facing < 0) {
            renderStack.push(new LyingRenderFrame(false, 0F, 0F));
            return;
        }

        float dx = HEAD_X[facing];
        float dz = HEAD_Z[facing];
        double pt = event.partialRenderTick;
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt - RenderManager.renderPosX;
        // The local player's posY is at eye level (yOffset 1.62, other players 0); RenderPlayer subtracts it, too.
        // The pivot must be the feet, otherwise the body is swung around a point 1.6 blocks too high.
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt
            - RenderManager.renderPosY
            - player.yOffset;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt - RenderManager.renderPosZ;

        float savedBody = player.renderYawOffset;
        float savedPrevBody = player.prevRenderYawOffset;
        float yaw = (float) Math.toDegrees(Math.atan2(dx, -dz)); // faces away from the head direction
        player.renderYawOffset = yaw;
        player.prevRenderYawOffset = yaw;

        GL11.glPushMatrix();
        if (cameraShifted && player == Minecraft.getMinecraft().thePlayer) {
            // the player was moved for the camera: put the body back where it really is
            GL11.glTranslated(-shiftX, -shiftY, -shiftZ);
        }
        GL11.glTranslated(x, y, z);
        float size = SizeClient.scaleOf(player.getEntityId()); // keeps the body centred and on the pad
        GL11.glTranslated(-FEET_OFFSET * size * dx, LIFT * size, -FEET_OFFSET * size * dz);
        GL11.glRotatef(90F, dz, 0F, -dx); // head (up) swings towards the head direction
        GL11.glTranslated(-x, -y, -z);
        renderStack.push(new LyingRenderFrame(true, savedBody, savedPrevBody));
    }

    @SubscribeEvent
    public void onRenderPost(RenderPlayerEvent.Post event) {
        if (renderStack.isEmpty()) return;
        LyingRenderFrame frame = renderStack.pop();
        if (!frame.applied) return;
        GL11.glPopMatrix();
        event.entityPlayer.renderYawOffset = frame.savedBody;
        event.entityPlayer.prevRenderYawOffset = frame.savedPrevBody;
    }

    // ---- Potion of Shrinking / Growth ------------------------------------------------------------------------

    /** Where the bottom of a sitting player is, above the position of the player. */
    private static final double SIT_HEIGHT = 0.586;
    /** Half of the body thickness: in a bed the model turns around the middle of the body. */
    private static final double SLEEP_HEIGHT = 0.175;

    /** One entry per player that is being drawn: was a matrix pushed for it? */
    private final Deque<Boolean> sizeStack = new ArrayDeque<Boolean>();

    /**
     * Draws the whole player evenly smaller or bigger, standing on the same spot. LOWEST for the same reason as in
     * onRenderPre. The coordinates of this event are the feet, also in the inventory window.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderSizePre(RenderLivingEvent.Pre event) {
        if (!(event.entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entity;
        float size = SizeClient.scaleOf(player.getEntityId());
        sizeStack.push(size != 1F);
        if (size == 1F) return;
        double x = event.x;
        double y = event.y;
        double z = event.z;
        if (player.isPlayerSleeping()) {
            // The model is moved from the head end to the feet by this vector, so its half is the middle of the body.
            x += player.field_71079_bU * 0.5D;
            y += player.field_71082_cx - SLEEP_HEIGHT;
            z += player.field_71089_bV * 0.5D;
        } else if (player.isRiding()) {
            y += SIT_HEIGHT;
        }
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glScalef(size, size, size);
        GL11.glTranslated(-x, -y, -z);
    }

    @SubscribeEvent
    public void onRenderSizePost(RenderLivingEvent.Post event) {
        if (event.entity instanceof EntityPlayer && !sizeStack.isEmpty() && sizeStack.pop()) GL11.glPopMatrix();
    }

    // ---- first person view while lying ---------------------------------------------------------------------------

    /** How far from the middle of the table (towards the pillow) the eyes are, in blocks. */
    private static final double CAMERA_FORWARD = 0.62;
    /** Eye height above the pad. */
    private static final double CAMERA_HEIGHT = 0.65;

    private static int firstPersonLyingFacing() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.thirdPersonView != 0 || mc.renderViewEntity != mc.thePlayer) {
            return -1;
        }
        return LyingClient.facingOf(mc.thePlayer.getEntityId());
    }

    private boolean cameraShifted;
    private double shiftX;
    private double shiftY;
    private double shiftZ;

    /**
     * Moves the camera from the middle of the table (where the player really stands, eyes 1.62 up) to where the
     * eyes of the lying body are: at the pillow end, just above the pad. Forge 1.7.10 has no camera event, so the
     * client player is moved for the duration of one frame (start of the render tick) and put back at its end. The
     * body is moved back by the same amount when it is drawn (see onRenderPre).
     */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (event.phase == TickEvent.Phase.START) {
            cameraShifted = false;
            SizeCamera.pop(); // only if the last frame was cut short
            int facing = firstPersonLyingFacing();
            if (facing < 0) SizeCamera.push(event.renderTickTime);
            if (facing < 0 || p == null) return;
            shiftX = CAMERA_FORWARD * HEAD_X[facing];
            shiftY = CAMERA_HEIGHT - 1.62;
            shiftZ = CAMERA_FORWARD * HEAD_Z[facing];
            move(p, shiftX, shiftY, shiftZ);
            cameraShifted = true;
        } else {
            SizeCamera.pop();
            if (!cameraShifted) return;
            cameraShifted = false;
            if (p != null) move(p, -shiftX, -shiftY, -shiftZ);
        }
    }

    private static void move(EntityPlayer p, double dx, double dy, double dz) {
        p.posX += dx;
        p.lastTickPosX += dx;
        p.prevPosX += dx;
        p.posY += dy;
        p.lastTickPosY += dy;
        p.prevPosY += dy;
        p.posZ += dz;
        p.lastTickPosZ += dz;
        p.prevPosZ += dz;
    }

    /** The vanilla first person hand would show up a second time next to the arm of the lying body. */
    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (firstPersonLyingFacing() >= 0) event.setCanceled(true);
    }

    /** Vanilla does not draw the player it looks through (except when sleeping), so draw the lying body ourselves. */
    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        LeashRenderer.renderAll(event.partialTicks);
        if (firstPersonLyingFacing() < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        mc.entityRenderer.enableLightmap(event.partialTicks);
        RenderHelper.enableStandardItemLighting();
        RenderManager.instance.renderEntitySimple(mc.thePlayer, event.partialTicks);
        RenderHelper.disableStandardItemLighting();
        mc.entityRenderer.disableLightmap(event.partialTicks);
    }

    /** Draws the worn onesie over the diaper (the armor is already drawn here). */
    @SubscribeEvent
    public void onRenderOnesie(RenderPlayerEvent.Specials.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (player == null || player.isInvisible()) return;
        int design = BaublesIntegration.getWornOnesieMeta(player);
        if (design >= 0) ModelOnesie.render(player, event.renderer.modelBipedMain, design);
    }

    /**
     * Draws worn Mittens and Bonnet. A visible helmet covers the Bonnet. Cosmetic Armor Reworked puts what it shows
     * into
     * the armor slots while the player is drawn, so a helmet that it hides does not count here.
     */
    @SubscribeEvent
    public void onRenderBabyWear(RenderPlayerEvent.Specials.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (player == null || player.isInvisible()) return;
        int mittens = BaublesIntegration.getWornMeta(player, LHItems.MITTENS);
        if (mittens >= 0) ModelClothes.renderMittens(event.renderer.modelBipedMain, mittens);
        if (player.getCurrentArmor(3) != null) return;
        int bonnet = BaublesIntegration.getWornMeta(player, LHItems.BONNET);
        if (bonnet >= 0) ModelClothes.renderBonnet(event.renderer.modelBipedMain, bonnet);
    }

    /** Renders a small 3D pacifier on the player's mouth while a Pacifier is equipped in a Baubles slot. */
    @SubscribeEvent
    public void onRenderPlayerSpecials(RenderPlayerEvent.Specials.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (player == null || player.isInvisible()) return;
        int colorMeta = BaublesIntegration.getWornPacifierMeta(player);
        if (colorMeta < 0) return;

        int rgb = com.littlehorizons.mod.items.ItemPacifier.colorOf(colorMeta);
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        // Slightly lighter shade for the hanging ring handle
        float lr = Math.min(1.0F, r + 0.18F);
        float lg = Math.min(1.0F, g + 0.18F);
        float lb = Math.min(1.0F, b + 0.18F);

        GL11.glPushMatrix();
        event.renderer.modelBipedMain.bipedHead.postRender(0.0625F);
        GL11.glTranslatef(0.0F, 0.025F, 0.0F);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);

        // Head spans y=[-0.5..0.0] (top to chin), z=[-0.25..0.25] (front face at z=-0.25).
        // Mouth sits near the bottom of the face: y ~ -0.105 .. -0.025.
        // 1) Butterfly/curved shield: central plate + slightly recessed side wings
        drawBox(-0.055, -0.095, -0.278, 0.055, -0.035, -0.250, r, g, b);
        drawBox(-0.105, -0.105, -0.272, -0.055, -0.025, -0.250, r, g, b);
        drawBox(0.055, -0.105, -0.272, 0.105, -0.025, -0.250, r, g, b);

        // 2) Raised white center button on front of the shield
        drawBox(-0.036, -0.088, -0.308, 0.036, -0.042, -0.278, 0.96F, 0.96F, 0.98F);

        // 3) Hanging open ring handle below the button (left bar, right bar, bottom bar, open hole in middle)
        drawBox(-0.050, -0.050, -0.312, -0.034, 0.015, -0.294, lr, lg, lb);
        drawBox(0.034, -0.050, -0.312, 0.050, 0.015, -0.294, lr, lg, lb);
        drawBox(-0.050, 0.000, -0.312, 0.050, 0.018, -0.294, lr, lg, lb);

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private static void drawBox(double x0, double y0, double z0, double x1, double y1, double z1, float r, float g,
        float b) {
        GL11.glColor4f(r, g, b, 1.0F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // front (-Z)
        t.setNormal(0.0F, 0.0F, -1.0F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x1, y0, z0);
        t.addVertex(x1, y1, z0);
        t.addVertex(x0, y1, z0);
        // back (+Z)
        t.setNormal(0.0F, 0.0F, 1.0F);
        t.addVertex(x0, y0, z1);
        t.addVertex(x0, y1, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y0, z1);
        // top (-Y in model space)
        t.setNormal(0.0F, -1.0F, 0.0F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x0, y0, z1);
        t.addVertex(x1, y0, z1);
        t.addVertex(x1, y0, z0);
        // bottom (+Y in model space)
        t.setNormal(0.0F, 1.0F, 0.0F);
        t.addVertex(x0, y1, z0);
        t.addVertex(x1, y1, z0);
        t.addVertex(x1, y1, z1);
        t.addVertex(x0, y1, z1);
        // left (-X)
        t.setNormal(-1.0F, 0.0F, 0.0F);
        t.addVertex(x0, y0, z0);
        t.addVertex(x0, y1, z0);
        t.addVertex(x0, y1, z1);
        t.addVertex(x0, y0, z1);
        // right (+X)
        t.setNormal(1.0F, 0.0F, 0.0F);
        t.addVertex(x1, y0, z0);
        t.addVertex(x1, y0, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y1, z0);
        t.draw();
    }
}
