package com.littlehorizons.mod.metabolism;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.FakePlayer;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.undergarment.LockedPants;

/**
 * Metabolism preset that an operator forces on a player or on everyone, saved with the world. A rule for the player
 * beats the one for everyone, and that one beats the config option {@code forcedPreset}. While a preset is forced,
 * nobody can change the metabolism settings of the player; the own settings are kept and come back afterwards.
 */
public class ForcedPreset extends WorldSavedData {

    private static final String NAME = "littlehorizons_forced_preset";
    /** Stored for everyone when the preset of the config was released by command. */
    private static final String RELEASED = "none";

    // Player data: key of the preset in force, and the player's own settings meanwhile.
    private static final String NBT_APPLIED = "forcedPreset";
    private static final String NBT_OWN = "ownSettings";

    /** Rule for one player. */
    public static final class Rule {

        public final String playerName;
        public final MetabolismPreset preset;

        Rule(String playerName, MetabolismPreset preset) {
            this.playerName = playerName;
            this.preset = preset;
        }
    }

    /** Key of a preset, {@link #RELEASED}, or empty for the config option. */
    private String everyone = "";
    private final Map<UUID, Rule> players = new LinkedHashMap<UUID, Rule>();

    /** Also called by {@link MapStorage} when it loads the data. */
    public ForcedPreset(String name) {
        super(name);
    }

    public static ForcedPreset get() {
        MapStorage storage = MinecraftServer.getServer()
            .worldServerForDimension(0).mapStorage;
        ForcedPreset data = (ForcedPreset) storage.loadData(ForcedPreset.class, NAME);
        if (data == null) {
            data = new ForcedPreset(NAME);
            storage.setData(NAME, data);
        }
        return data;
    }

    // ---- rules --------------------------------------------------------------------------------------------------

    /** The preset for everyone without an own rule, or null. */
    public MetabolismPreset forEveryone() {
        return everyone.isEmpty() ? MetabolismPreset.byKey(LHConfig.forcedPreset) : MetabolismPreset.byKey(everyone);
    }

    /** True if {@link #forEveryone} comes from the config and not from a command. */
    public boolean isFromConfig() {
        return everyone.isEmpty() && forEveryone() != null;
    }

    public Map<UUID, Rule> playerRules() {
        return players;
    }

    /** The preset in force for a player, or null. */
    public MetabolismPreset of(UUID player) {
        Rule rule = players.get(player);
        return rule != null ? rule.preset : forEveryone();
    }

    /** Null releases everyone, also from the preset of the config. */
    public void setForEveryone(MetabolismPreset preset) {
        if (preset != null) {
            everyone = preset.key;
        } else {
            everyone = MetabolismPreset.byKey(LHConfig.forcedPreset) != null ? RELEASED : "";
        }
        markDirty();
    }

    /** Null removes the rule of the player; the one for everyone still counts. */
    public void setForPlayer(UUID player, String name, MetabolismPreset preset) {
        if (preset != null) {
            players.put(player, new Rule(name, preset));
        } else {
            players.remove(player);
        }
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        everyone = nbt.getString("everyone");
        players.clear();
        NBTTagList list = nbt.getTagList("players", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            MetabolismPreset preset = MetabolismPreset.byKey(tag.getString("preset"));
            if (preset == null) continue;
            players
                .put(new UUID(tag.getLong("idMost"), tag.getLong("idLeast")), new Rule(tag.getString("name"), preset));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("everyone", everyone);
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, Rule> entry : players.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong(
                "idMost",
                entry.getKey()
                    .getMostSignificantBits());
            tag.setLong(
                "idLeast",
                entry.getKey()
                    .getLeastSignificantBits());
            tag.setString("name", entry.getValue().playerName);
            tag.setString("preset", entry.getValue().preset.key);
            list.appendTag(tag);
        }
        nbt.setTag("players", list);
    }

    // ---- applying them to a player ------------------------------------------------------------------------------

    /** The preset currently forced on this player, or null. Server side. */
    public static MetabolismPreset appliedTo(EntityPlayer player) {
        NBTTagCompound data = LockedPants.data(player, false);
        return data == null ? null : MetabolismPreset.byKey(data.getString(NBT_APPLIED));
    }

    /**
     * Brings the player in line with the rules. Called at login, once per second and after a command, so a rule also
     * reaches players who were offline, dead or in another dimension.
     */
    public static void sync(EntityPlayer entity) {
        if (!(entity instanceof EntityPlayerMP) || entity instanceof FakePlayer) return;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        MetabolismPreset wanted = get().of(player.getUniqueID());
        MetabolismPreset applied = appliedTo(player);
        if (wanted == applied && (wanted == null || wanted.matches(player))) return;
        SettingsNotice.flush(player); // the player's own last change, before it is replaced
        if (wanted == null) {
            restoreOwn(player);
            Chat.flavor(player, "message.littlehorizons.preset.released");
        } else {
            NBTTagCompound data = LockedPants.data(player, true);
            if (applied == null) keepOwn(data);
            data.setString(NBT_APPLIED, wanted.key);
            wanted.applyTo(player);
            if (applied != wanted) Chat.warn(player, "message.littlehorizons.preset.forced", wanted.title());
        }
        NetworkHandler.sendState(player);
    }

    private static void keepOwn(NBTTagCompound data) {
        NBTTagCompound own = new NBTTagCompound();
        for (MetabolismType type : MetabolismType.values()) {
            if (data.hasKey(type.key(), 10)) {
                own.setTag(
                    type.key(),
                    data.getCompoundTag(type.key())
                        .copy());
            }
        }
        data.setTag(NBT_OWN, own);
    }

    private static void restoreOwn(EntityPlayer player) {
        NBTTagCompound data = LockedPants.data(player, true);
        NBTTagCompound own = data.getCompoundTag(NBT_OWN);
        data.removeTag(NBT_OWN);
        data.removeTag(NBT_APPLIED);
        for (MetabolismType type : MetabolismType.values()) {
            if (own.hasKey(type.key(), 10)) {
                data.setTag(type.key(), own.getCompoundTag(type.key()));
            } else {
                data.removeTag(type.key());
            }
            MetabolismState state = MetabolismState.load(player, type);
            state.resetState();
            state.save(player);
        }
    }
}
