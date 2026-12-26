package com.littlehorizons.mod.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerNotFoundException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.metabolism.ForcedPreset;
import com.littlehorizons.mod.metabolism.MetabolismPreset;
import com.littlehorizons.mod.metabolism.MetabolismSettings;
import com.littlehorizons.mod.metabolism.MetabolismState;
import com.littlehorizons.mod.metabolism.MetabolismType;
import com.littlehorizons.mod.metabolism.SettingsNotice;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.ToddlerLeash;
import com.littlehorizons.mod.undergarment.Undergarment;
import com.mojang.authlib.GameProfile;

/**
 * /metabolism (alias /met). Affects only the player running it, except for preset and unlock.
 *
 * <pre>
 * /met status
 * /met &lt;wet|mess|all&gt; &lt;on|off|reset&gt;
 * /met &lt;wet|mess&gt; &lt;control|interval|controlDecay|intervalDecay|intensity&gt; &lt;value&gt;
 * /met preset &lt;force &lt;preset&gt; [player]|release [player]|status&gt;   (operators only: see {@link ForcedPreset})
 * /met unlock &lt;player&gt;   (operators only: opens that player's Lockable Plastic Pants and takes off the Toddler Leash)
 * </pre>
 */
public class CommandMetabolism extends CommandBase {

    private static final String PRESET_USAGE = "preset <force <adult|teen|toddler|newborn> [player] | release [player] | status>";
    private static final String[] SETTINGS = { "control", "interval", "controlDecay", "intervalDecay", "intensity" };

    @Override
    public String getCommandName() {
        return "metabolism";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public List getCommandAliases() {
        return Arrays.asList("met");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0; // everyone, it only affects yourself
    }

    /**
     * Vanilla lets only operators use a command, even with level 0. {@code preset} and {@code unlock} check themselves.
     */
    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/metabolism status | <wet|mess|all> <on|off|reset> | <wet|mess> <setting> <value> | unlock <player> | "
            + PRESET_USAGE;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("unlock")) {
            unlock(sender, args);
            return;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("preset")) {
            preset(sender, args);
            return;
        }
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            status(player);
            return;
        }
        if (args.length < 2) throw new WrongUsageException(getCommandUsage(sender));

        List<MetabolismType> types = new ArrayList<MetabolismType>();
        if (args[0].equalsIgnoreCase("all")) {
            types.addAll(Arrays.asList(MetabolismType.values()));
        } else {
            MetabolismType t = MetabolismType.fromKey(args[0]);
            if (t == null) throw new WrongUsageException(getCommandUsage(sender));
            types.add(t);
        }

        MetabolismPreset forced = ForcedPreset.appliedTo(player);
        if (forced != null) {
            SettingsNotice.rejected(player, forced);
            return;
        }
        SettingsNotice.beforeChange(player);
        String action = args[1];
        for (MetabolismType type : types) {
            MetabolismState s = MetabolismState.load(player, type);
            if (action.equalsIgnoreCase("on") || action.equalsIgnoreCase("enable")) {
                s.enabled = true;
                s.resetState();
                reply(player, type.key() + " metabolism enabled.");
            } else if (action.equalsIgnoreCase("off") || action.equalsIgnoreCase("disable")) {
                s.enabled = false;
                s.resetState();
                reply(player, type.key() + " metabolism disabled.");
            } else if (action.equalsIgnoreCase("reset")) {
                s.resetAll();
                reply(player, type.key() + " metabolism reset to defaults (disabled).");
            } else {
                if (types.size() != 1 || args.length < 3) throw new WrongUsageException(getCommandUsage(sender));
                setSetting(player, type, s, action, args[2]);
            }
            s.save(player);
            Progress.mark(player, Progress.METABOLISM_SETTINGS);
        }
    }

    // ---- forced presets -----------------------------------------------------------------------------------------

    /** Also usable from the server console. */
    private void preset(ICommandSender sender, String[] args) {
        if (!sender.canCommandSenderUseCommand(2, getCommandName())) {
            throw new CommandException("commands.generic.permission");
        }
        String action = args.length > 1 ? args[1] : "status";
        if (action.equalsIgnoreCase("force") && (args.length == 3 || args.length == 4)) {
            MetabolismPreset preset = MetabolismPreset.byKey(args[2]);
            if (preset == null) throw new WrongUsageException("/metabolism " + PRESET_USAGE);
            if (args.length == 3) {
                setForEveryone(sender, preset);
            } else {
                setForPlayer(sender, args[3], preset);
            }
        } else if (action.equalsIgnoreCase("release") && (args.length == 2 || args.length == 3)) {
            if (args.length == 2) {
                setForEveryone(sender, null);
            } else {
                setForPlayer(sender, args[2], null);
            }
        } else if (action.equalsIgnoreCase("status") && args.length <= 2) {
            presetStatus(sender);
        } else {
            throw new WrongUsageException("/metabolism " + PRESET_USAGE);
        }
    }

    private void setForEveryone(ICommandSender sender, MetabolismPreset preset) {
        ForcedPreset rules = ForcedPreset.get();
        MetabolismPreset before = rules.forEveryone();
        if (preset == null && before == null) throw new CommandException("No preset is forced on everyone.");
        rules.setForEveryone(preset);
        announce(sender, preset, before == null ? "own settings" : before.title(), "everyone");
        if (!rules.playerRules()
            .isEmpty()) {
            say(
                sender,
                "Players with a rule of their own keep it: " + rules.playerRules()
                    .size() + " (see /met preset status).");
        }
        for (Object o : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            ForcedPreset.sync((EntityPlayerMP) o);
        }
    }

    private void setForPlayer(ICommandSender sender, String name, MetabolismPreset preset) {
        ForcedPreset rules = ForcedPreset.get();
        EntityPlayerMP online = null;
        try {
            online = getPlayer(sender, name);
        } catch (PlayerNotFoundException e) {
            // offline, see below
        }
        UUID id;
        if (online != null) {
            id = online.getUniqueID();
            name = online.getCommandSenderName();
        } else {
            if (name.startsWith("@")) throw new PlayerNotFoundException();
            GameProfile profile = offlineProfile(rules, name);
            if (profile == null) throw new PlayerNotFoundException();
            id = profile.getId();
            name = profile.getName();
        }
        ForcedPreset.Rule rule = rules.playerRules()
            .get(id);
        MetabolismPreset everyone = rules.forEveryone();
        if (preset == null && rule == null) {
            throw new CommandException(
                "There is no rule for " + name
                    + "."
                    + (everyone == null ? "" : " The preset is forced on everyone, use /met preset release."));
        }
        MetabolismPreset forced = rules.of(id);
        String before = online != null ? MetabolismPreset.nameOf(online)
            : forced != null ? forced.title() : "own settings";
        rules.setForPlayer(id, name, preset);
        announce(sender, preset, before, name);
        if (preset == null && everyone != null) {
            say(sender, "The preset " + everyone.title() + " is still forced on everyone, also on " + name + ".");
        }
        if (online != null) {
            ForcedPreset.sync(online);
        } else {
            say(sender, name + " is not online, it takes effect at the next login.");
        }
    }

    /** A player who is not online, by the name in the rules, else like the server's own commands do it. */
    private static GameProfile offlineProfile(ForcedPreset rules, String name) {
        for (Map.Entry<UUID, ForcedPreset.Rule> entry : rules.playerRules()
            .entrySet()) {
            if (entry.getValue().playerName.equalsIgnoreCase(name)) {
                return new GameProfile(entry.getKey(), entry.getValue().playerName);
            }
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (!server.isServerInOnlineMode()) {
            // Without online mode the id depends on nothing but the name.
            return new GameProfile(EntityPlayer.func_146094_a(new GameProfile((UUID) null, name)), name);
        }
        return server.func_152358_ax()
            .func_152655_a(name);
    }

    /** Tells all operators and the log; whoever ran the command always gets an answer. */
    private static void announce(ICommandSender sender, MetabolismPreset preset, String before, String target) {
        String text = sender.getCommandSenderName()
            + (preset != null ? " forced the preset " + preset.title() + " on " + target
                : " released " + target + " from the forced preset")
            + " (before: "
            + before
            + ").";
        SettingsNotice.toAdmins(text);
        // Operators and the console have it already, a command block or a remote console has not.
        if (!(sender instanceof EntityPlayerMP) && sender != MinecraftServer.getServer()) say(sender, text);
    }

    private static void presetStatus(ICommandSender sender) {
        ForcedPreset rules = ForcedPreset.get();
        MetabolismPreset everyone = rules.forEveryone();
        say(
            sender,
            "Forced on everyone: " + (everyone == null ? "nothing"
                : everyone.title() + (rules.isFromConfig() ? " (from the config)" : "")));
        if (rules.playerRules()
            .isEmpty()) say(sender, "Rules for single players: none");
        for (ForcedPreset.Rule rule : rules.playerRules()
            .values()) {
            say(sender, "Forced on " + rule.playerName + ": " + rule.preset.title());
        }
    }

    private static void say(ICommandSender sender, String text) {
        ChatComponentText message = new ChatComponentText(text);
        message.getChatStyle()
            .setColor(EnumChatFormatting.GRAY);
        sender.addChatMessage(message);
    }

    /** Emergency exit, also usable from the server console. */
    private void unlock(ICommandSender sender, String[] args) {
        if (!sender.canCommandSenderUseCommand(2, getCommandName())) {
            throw new CommandException("commands.generic.permission");
        }
        if (args.length < 2) throw new WrongUsageException("/metabolism unlock <player>");
        EntityPlayerMP target = getPlayer(sender, args[1]);
        boolean unleashed = ToddlerLeash.release(target);
        if (unleashed) {
            sender.addChatMessage(
                new ChatComponentTranslation("message.littlehorizons.leash.admin", target.getCommandSenderName()));
            if (sender != target) Chat.flavor(target, "message.littlehorizons.leash.admin.wearer");
        }
        boolean released = LockedPants.release(target, target);
        if (unleashed && !released) return;
        sender.addChatMessage(
            new ChatComponentTranslation(
                released ? "message.littlehorizons.lockable_pants.admin"
                    : "message.littlehorizons.lockable_pants.admin.none",
                target.getCommandSenderName()));
        if (released && sender != target) Chat.flavor(target, "message.littlehorizons.lockable_pants.admin.wearer");
    }

    private void setSetting(EntityPlayerMP player, MetabolismType type, MetabolismState s, String name, String raw) {
        try {
            if (name.equalsIgnoreCase("interval")) {
                int v = Integer.parseInt(raw);
                range(name, v, MetabolismSettings.MIN_INTERVAL, MetabolismSettings.MAX_INTERVAL);
                s.interval = v;
            } else if (name.equalsIgnoreCase("control")) {
                s.control = parse(name, raw, 0.0, 1.0);
            } else if (name.equalsIgnoreCase("controlDecay")) {
                s.controlDecay = parse(name, raw, -0.01, 0.0);
            } else if (name.equalsIgnoreCase("intervalDecay")) {
                s.intervalDecay = parse(name, raw, 0.0, 1.0);
            } else if (name.equalsIgnoreCase("intensity")) {
                s.intensity = parse(name, raw, 0.0, 1.0);
            } else {
                throw new WrongUsageException(getCommandUsage(player));
            }
        } catch (NumberFormatException e) {
            throw new WrongUsageException("'" + raw + "' is not a valid number for " + name + ".");
        }
        s.resetState(); // restart the state machine with the new settings
        reply(player, type.key() + " " + name + " set to " + raw + ".");
    }

    private static double parse(String name, String raw, double min, double max) {
        double v = Double.parseDouble(raw);
        // Written this way round so that NaN is refused as well.
        if (!(v >= min && v <= max)) {
            throw new WrongUsageException(name + " must be between " + min + " and " + max + ".");
        }
        return v;
    }

    private static void range(String name, int v, int min, int max) {
        if (v < min || v > max) throw new WrongUsageException(name + " must be between " + min + " and " + max + ".");
    }

    private void status(EntityPlayerMP player) {
        MetabolismPreset forced = ForcedPreset.appliedTo(player);
        if (forced != null) reply(player, "Preset " + forced.title() + ": set by the server admin.");
        for (MetabolismType type : MetabolismType.values()) {
            MetabolismState s = MetabolismState.load(player, type);
            reply(
                player,
                String.format(
                    "%s: %s | control %.3f | interval %d | controlDecay %.5f | intervalDecay %.3f | intensity %.3f",
                    type.key(),
                    s.enabled ? "ON" : "off",
                    s.control,
                    s.interval,
                    s.controlDecay,
                    s.intervalDecay,
                    s.intensity));
            if (s.enabled) {
                reply(
                    player,
                    String.format(
                        "  now: %s (%ds) | current control %.3f | current interval %.0f | food pressure %.2f",
                        s.pang,
                        s.pangDuration,
                        s.currentControl,
                        s.currentInterval,
                        s.pressure));
            }
        }
        Undergarment u = Undergarment.worn(player);
        if (u != null) {
            reply(
                player,
                u.isUnlimited() ? String.format("Diaper: wet %d/\u221e, messy %d/\u221e", u.getLiquids(), u.getSolids())
                    : String.format(
                        "Diaper: wet %d/%d, messy %d/%d",
                        u.getLiquids(),
                        u.getMaxLiquids(),
                        u.getSolids(),
                        u.getMaxSolids()));
        }
    }

    private static void reply(EntityPlayerMP player, String text) {
        say(player, text);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1)
            return getListOfStringsMatchingLastWord(args, "status", "wet", "mess", "all", "preset", "unlock");
        if (args[0].equalsIgnoreCase("preset")) {
            if (args.length == 2) return getListOfStringsMatchingLastWord(args, "force", "release", "status");
            boolean force = args[1].equalsIgnoreCase("force");
            if (args.length == 3 && force) {
                List<String> keys = new ArrayList<String>();
                for (MetabolismPreset preset : MetabolismPreset.values()) keys.add(preset.key);
                return getListOfStringsMatchingLastWord(args, keys.toArray(new String[0]));
            }
            if (args.length == (force ? 4 : 3) && (force || args[1].equalsIgnoreCase("release"))) {
                Set<String> names = new TreeSet<String>(
                    Arrays.asList(
                        MinecraftServer.getServer()
                            .getAllUsernames()));
                if (sender.canCommandSenderUseCommand(2, getCommandName())) {
                    for (ForcedPreset.Rule rule : ForcedPreset.get()
                        .playerRules()
                        .values()) names.add(rule.playerName);
                }
                return getListOfStringsMatchingLastWord(args, names.toArray(new String[0]));
            }
            return null;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("unlock")) {
            return getListOfStringsMatchingLastWord(
                args,
                MinecraftServer.getServer()
                    .getAllUsernames());
        }
        if (args.length == 2) {
            List<String> opts = new ArrayList<String>(Arrays.asList("on", "off", "reset"));
            if (!args[0].equalsIgnoreCase("all")) opts.addAll(Arrays.asList(SETTINGS));
            return getListOfStringsMatchingLastWord(args, opts.toArray(new String[0]));
        }
        return null;
    }
}
