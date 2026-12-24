package com.littlehorizons.mod.metabolism;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;

/**
 * Tells the operators (chat) and the server log who changed which metabolism settings. A player's own changes are
 * collected for a moment, so dragging sliders gives one message with the difference.
 */
public final class SettingsNotice {

    private static final long QUIET_MS = 3000L;
    private static final long LONGEST_MS = 30000L;
    private static final long REJECTED_MS = 60000L;
    private static final String[] NAMES = { "", "control", "interval", "controlDecay", "intervalDecay", "intensity" };

    private static final class Pending {

        EntityPlayer player;
        final double[][] before;
        final long since = System.currentTimeMillis();
        long last = since;

        Pending(EntityPlayer player) {
            this.player = player;
            this.before = read(player);
        }
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<UUID, Pending>();
    /** When the operators last heard of a refused change of this player. */
    private static final Map<UUID, Long> REJECTED = new HashMap<UUID, Long>();

    private SettingsNotice() {}

    /** The server has stopped. */
    public static void clear() {
        PENDING.clear();
        REJECTED.clear();
    }

    /** Chat for all operators (permission level 2 or higher) and the server log. */
    public static void toAdmins(String text) {
        toAdmins(text, null);
    }

    /** @param own whose own change it is: alone in a single player world nobody has to be told */
    private static void toAdmins(String text, EntityPlayer own) {
        MinecraftServer server = MinecraftServer.getServer();
        ChatComponentText message = new ChatComponentText("[LittleHorizons] " + text);
        message.getChatStyle()
            .setColor(EnumChatFormatting.GRAY)
            .setItalic(true);
        server.addChatMessage(message);
        boolean alone = !server.isDedicatedServer() && server.getCurrentPlayerCount() <= 1;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP admin = (EntityPlayerMP) o;
            if (alone && own != null
                && admin.getUniqueID()
                    .equals(own.getUniqueID()))
                continue;
            if (admin.canCommandSenderUseCommand(2, "metabolism")) admin.addChatMessage(message);
        }
    }

    /** Call before a player's own change is saved. */
    public static void beforeChange(EntityPlayer player) {
        if (!LHConfig.notifyAdminsOfPlayerChanges) return;
        Pending pending = PENDING.get(player.getUniqueID());
        if (pending == null) {
            PENDING.put(player.getUniqueID(), new Pending(player));
        } else {
            pending.player = player; // a new entity after a respawn
            pending.last = System.currentTimeMillis();
        }
    }

    /** A change was refused because a preset is forced: tells the player, and the operators once per minute. */
    public static void rejected(EntityPlayer player, MetabolismPreset forced) {
        long now = System.currentTimeMillis();
        Chat.warn(player, "message.littlehorizons.preset.locked", forced.title());
        if (!LHConfig.notifyAdminsOfPlayerChanges) return;
        Long last = REJECTED.get(player.getUniqueID());
        if (last != null && now - last < REJECTED_MS) return;
        REJECTED.put(player.getUniqueID(), now);
        toAdmins(
            player.getCommandSenderName() + " tried to change their metabolism settings, but the preset "
                + forced.title()
                + " is forced.",
            player);
    }

    /** Every server tick. */
    public static void tick() {
        if (PENDING.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Pending p : new ArrayList<Pending>(PENDING.values())) {
            if (now - p.last >= QUIET_MS || now - p.since >= LONGEST_MS) flush(p.player);
        }
    }

    /** Sends the collected message of this player now. */
    public static void flush(EntityPlayer player) {
        Pending pending = PENDING.remove(player.getUniqueID());
        if (pending == null) return;
        double[][] after = read(player);
        List<String> changes = new ArrayList<String>();
        for (MetabolismType type : MetabolismType.values()) {
            double[] was = pending.before[type.ordinal()];
            double[] is = after[type.ordinal()];
            for (int i = 0; i < is.length; i++) {
                if (was[i] == is[i]) continue;
                changes.add(
                    type.key() + " "
                        + (i == 0 ? is[0] > 0 ? "ON" : "OFF"
                            : NAMES[i] + " " + number(was[i]) + " -> " + number(is[i])));
            }
        }
        if (changes.isEmpty()) return;
        String name = MetabolismPreset.nameOf(after);
        StringBuilder text = new StringBuilder(player.getCommandSenderName()).append(" changed their preset: ")
            .append(MetabolismPreset.nameOf(pending.before))
            .append(" -> ")
            .append(name);
        if (name.equals(MetabolismPreset.CUSTOM)) {
            text.append(" (");
            for (int i = 0; i < changes.size(); i++) text.append(i == 0 ? "" : ", ")
                .append(changes.get(i));
            text.append(")");
        }
        toAdmins(text.toString(), player);
    }

    public static void forget(EntityPlayer player) {
        flush(player);
        REJECTED.remove(player.getUniqueID());
    }

    private static String number(double value) {
        String text = String.format(java.util.Locale.ROOT, "%.5f", value);
        return text.replaceAll("\\.?0+$", "");
    }

    /** Rows like the ones of {@link MetabolismPreset}. */
    static double[][] read(EntityPlayer player) {
        double[][] rows = new double[MetabolismType.values().length][];
        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState s = MetabolismState.load(player, type);
            rows[type.ordinal()] = new double[] { s.enabled ? 1 : 0, s.control, s.interval, s.controlDecay,
                s.intervalDecay, s.intensity };
        }
        return rows;
    }
}
