package com.littlehorizons.mod.integration;

import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.littlehorizons.mod.ItemLookup;
import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.PrintedDiaper;
import com.littlehorizons.mod.undergarment.Undergarment;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api.utils.NBTConverter;
import betterquesting.api.utils.NBTConverter.UuidValueType;
import betterquesting.api.utils.UuidConverter;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.handlers.NetChapterSync;
import betterquesting.network.handlers.NetQuestSync;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import cpw.mods.fml.common.FMLLog;

/**
 * The quest chapter "Little Horizons", read from {@code assets/littlehorizons/quests/quests.json} and put into Better
 * Questing's databases at every server start. It only ever touches its own quests, which are recognized by fixed ids
 * (made from the "id" in the file, so never rename one). Quests that exist already get the current texts and tasks and
 * keep everything the players have done.
 */
final class QuestChapter {

    private static final String FILE = "/assets/littlehorizons/quests/quests.json";
    private static final UUID LINE_ID = id("line");

    /** What this server uses, to put it back after a reload of the default quests. */
    private static final Map<UUID, IQuest> QUESTS = new LinkedHashMap<UUID, IQuest>();
    /** Checkbox quests and what completes them, see {@link Progress}. */
    private static final Map<UUID, String> GOALS = new LinkedHashMap<UUID, String>();
    private static IQuestLine line;

    private QuestChapter() {}

    private static UUID id(String key) {
        return UUID.nameUUIDFromBytes(("littlehorizons:quest/" + key).getBytes(StandardCharsets.UTF_8));
    }

    /** The id of an installed quest of this chapter, null if there is none. */
    static UUID questId(String key) {
        UUID id = id(key);
        return QUESTS.containsKey(id) ? id : null;
    }

    static void clear() {
        QUESTS.clear();
        GOALS.clear();
        line = null;
    }

    // ---- installing --------------------------------------------------------------------------------------------

    static void install() throws Exception {
        QUESTS.clear();
        GOALS.clear();
        line = null;
        JsonObject file;
        try (Reader reader = new InputStreamReader(
            QuestChapter.class.getResourceAsStream(FILE),
            StandardCharsets.UTF_8)) {
            file = new JsonParser().parse(reader)
                .getAsJsonObject();
        }

        // Read everything first: a mistake in the file must not leave half a chapter behind.
        Map<UUID, NBTTagCompound> definitions = new LinkedHashMap<UUID, NBTTagCompound>();
        Map<UUID, String> goals = new LinkedHashMap<UUID, String>();
        NBTTagList entries = new NBTTagList();
        for (JsonElement element : file.getAsJsonArray("quests")) {
            JsonObject json = element.getAsJsonObject();
            UUID id = id(string(json, "id"));
            NBTTagCompound quest = quest(json);
            if (quest == null) continue;
            definitions.put(id, quest);
            if (json.has("done")) goals.put(id, string(json, "done"));
            NBTTagCompound entry = UuidValueType.QUEST.writeId(id);
            entry.setInteger("x", integer(json, "x"));
            entry.setInteger("y", integer(json, "y"));
            entry.setInteger("sizeX", integer(json, "size"));
            entry.setInteger("sizeY", integer(json, "size"));
            entries.appendTag(entry);
        }

        boolean changed = false;
        Set<UUID> created = new HashSet<UUID>();
        for (Map.Entry<UUID, NBTTagCompound> definition : definitions.entrySet()) {
            UUID id = definition.getKey();
            IQuest quest = QuestDatabase.INSTANCE.get(id);
            if (quest == null) {
                quest = QuestDatabase.INSTANCE.createNew(id);
                created.add(id);
            }
            NBTTagCompound before = quest.writeToNBT(new NBTTagCompound());
            NBTTagCompound progress = quest.writeProgressToNBT(new NBTTagCompound(), null);
            quest.readFromNBT(definition.getValue()); // makes new tasks, which know nothing about the players
            quest.readProgressFromNBT(progress, false);
            changed |= !before.equals(quest.writeToNBT(new NBTTagCompound()));
            QUESTS.put(id, quest);
        }

        line = QuestLineDatabase.INSTANCE.get(LINE_ID);
        if (line == null) line = QuestLineDatabase.INSTANCE.createNew(LINE_ID);
        QuestLineDatabase.INSTANCE.getOrderIndex(LINE_ID); // a new chapter goes to the end of the list
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound properties = new NBTTagCompound();
        properties.setString("name", string(file, "name"));
        properties.setString("desc", string(file, "desc"));
        properties.setString("visibility", "NORMAL");
        NBTTagCompound lineIcon = item(string(file, "icon"));
        if (lineIcon != null) properties.setTag("icon", lineIcon);
        tag.setTag("properties", wrap(properties));
        tag.setTag("quests", entries);
        NBTTagCompound before = line.writeToNBT(new NBTTagCompound(), null);
        line.readFromNBT(tag, false);
        changed |= !before.equals(line.writeToNBT(new NBTTagCompound(), null));

        // Quests of older versions that no longer exist.
        if (file.has("removed")) {
            for (JsonElement element : file.getAsJsonArray("removed")) {
                changed |= QuestDatabase.INSTANCE.remove(id(element.getAsString())) != null;
            }
        }

        // Better Questing skips the progress of quests it does not know, e.g. after an update of the default quests.
        if (!created.isEmpty()) readProgress(created);
        if (changed) SaveLoadHandler.INSTANCE.markDirty();
        GOALS.putAll(goals);
        FMLLog.info("[LittleHorizons] Quest chapter: %d quests, %d of them new.", QUESTS.size(), created.size());
    }

    /** {@code /bq_admin default load} replaces all quests while the server is running. */
    static void restoreIfMissing() {
        if (line == null || QUESTS.isEmpty()) return;
        boolean missing = !QuestLineDatabase.INSTANCE.containsKey(LINE_ID);
        for (UUID id : QUESTS.keySet()) {
            if (missing) break;
            missing = !QuestDatabase.INSTANCE.containsKey(id);
        }
        if (!missing) return;
        for (Map.Entry<UUID, IQuest> entry : QUESTS.entrySet()) {
            if (!QuestDatabase.INSTANCE.containsKey(entry.getKey())) {
                QuestDatabase.INSTANCE.put(entry.getKey(), entry.getValue());
            }
        }
        if (!QuestLineDatabase.INSTANCE.containsKey(LINE_ID)) QuestLineDatabase.INSTANCE.put(LINE_ID, line);
        QuestLineDatabase.INSTANCE.getOrderIndex(LINE_ID);
        SaveLoadHandler.INSTANCE.markDirty();
        NetQuestSync.quickSync(null, true, true);
        NetChapterSync.sendSync(null, null);
        FMLLog.info("[LittleHorizons] Quest chapter restored.");
    }

    private static void readProgress(Set<UUID> ids) {
        File[] files = new File(BQ_Settings.curWorldDir, "QuestProgress").listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!file.getName()
                .endsWith(".json")) continue;
            NBTTagCompound tag = NBTConverter
                .JSONtoNBT_Object(JsonHelper.ReadFromFile(file), new NBTTagCompound(), true);
            NBTTagList all = tag.getTagList("questProgress", 10);
            for (int i = 0; i < all.tagCount(); i++) {
                NBTTagCompound progress = all.getCompoundTagAt(i);
                UUID id = UuidValueType.QUEST.tryReadId(progress)
                    .orElse(null);
                if (ids.contains(id)) {
                    QuestDatabase.INSTANCE.get(id)
                        .readProgressFromNBT(progress, true);
                }
            }
        }
    }

    // ---- checkbox quests ---------------------------------------------------------------------------------------

    /** Ticks the box; Better Questing completes the quest and tells the player itself. */
    static void checkPlayer(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer) return;
        ParticipantInfo participant = null;
        for (Map.Entry<UUID, String> goal : GOALS.entrySet()) {
            if (!Progress.isMarked(player, goal.getValue())) continue;
            if (participant == null) participant = new ParticipantInfo(player);
            IQuest quest = QUESTS.get(goal.getKey());
            if (quest.isComplete(participant.UUID) || !quest.isUnlocked(participant.UUID)) continue;
            for (DBEntry<ITask> task : quest.getTasks()
                .getEntries()) {
                if (task.getValue()
                    .isComplete(participant.UUID)) continue;
                // Like a click on the box: it counts for the whole party.
                for (UUID member : participant.ALL_UUIDS) {
                    task.getValue()
                        .setComplete(member);
                    SaveLoadHandler.INSTANCE.addDirtyPlayers(member);
                }
                participant.markDirtyParty(goal.getKey());
            }
        }
    }

    // ---- file to Better Questing's NBT -------------------------------------------------------------------------

    /**
     * "consume": the items are taken away when the player hands them in. "repeat": the quest starts over that many
     * ticks
     * after the reward was claimed. "also": prerequisites whose line only shows up while the mouse is over the quest.
     *
     * @return null for a quest with "consume" if an item is missing in this pack: it must never give something for free
     */
    private static NBTTagCompound quest(JsonObject json) {
        boolean consume = json.has("consume");
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound properties = new NBTTagCompound();
        properties.setString("name", string(json, "title"));
        properties.setString("desc", string(json, "desc"));
        properties.setString("visibility", "NORMAL");
        properties.setBoolean("isMain", false);
        if (json.has("repeat")) properties.setInteger("repeatTime", integer(json, "repeat"));

        NBTTagList tasks = new NBTTagList();
        NBTTagCompound icon = json.has("icon") ? item(string(json, "icon")) : null;
        if (json.has("items")) {
            // One task per item, so they do not have to be in the inventory at the same time.
            for (JsonElement element : json.getAsJsonArray("items")) {
                NBTTagCompound item = item(element.getAsString());
                if (item == null) {
                    if (consume) return null;
                    continue;
                }
                NBTTagList required = new NBTTagList();
                required.appendTag(item);
                addRetrieval(tasks, required, false, consume);
                if (icon == null) icon = item;
            }
        }
        if (json.has("anyOf")) {
            NBTTagList required = items(json.getAsJsonArray("anyOf"));
            if (required.tagCount() > 0) {
                addRetrieval(tasks, required, true, false);
                if (icon == null) icon = required.getCompoundTagAt(0);
            }
        }
        if (json.has("fluid")) {
            String[] parts = string(json, "fluid").split(" x");
            if (FluidRegistry.isFluidRegistered(parts[0])) {
                NBTTagCompound fluid = new NBTTagCompound();
                fluid.setString("FluidName", parts[0]);
                fluid.setInteger("Amount", Integer.parseInt(parts[1]));
                NBTTagList required = new NBTTagList();
                required.appendTag(fluid);
                NBTTagCompound task = task("bq_standard:fluid", tasks);
                task.setTag("requiredFluids", required);
                task.setBoolean("ignoreNBT", true);
                task.setBoolean("consume", false);
            } else {
                FMLLog.warning("[LittleHorizons] Quest chapter: fluid '%s' not found.", parts[0]);
            }
        }
        // Checkbox quests, and non-consume quests whose items are all missing in this pack.
        if (consume && tasks.tagCount() == 0) return null;
        if (tasks.tagCount() == 0) task("bq_standard:checkbox", tasks);
        if (icon != null) {
            icon = (NBTTagCompound) icon.copy();
            icon.setInteger("Count", 1);
            if (icon.getShort("Damage") == OreDictionary.WILDCARD_VALUE) icon.setShort("Damage", (short) 0);
            properties.setTag("icon", icon);
        }

        NBTTagList rewards = new NBTTagList();
        // One reward with all items, so the quest book shows the heading "Item Reward" only once.
        NBTTagList rewardItems = items(json.getAsJsonArray("rewards"));
        // Nobody should pay for a reward that does not exist.
        if (consume && rewardItems.tagCount() == 0) return null;
        for (int i = 0; i < rewardItems.tagCount(); i++) completeDiaper(rewardItems.getCompoundTagAt(i));
        if (rewardItems.tagCount() > 0) reward("bq_standard:item", rewards).setTag("rewards", rewardItems);
        if (json.has("choice")) {
            NBTTagList choices = items(json.getAsJsonArray("choice"));
            for (int i = 0; i < choices.tagCount(); i++) completeDiaper(choices.getCompoundTagAt(i));
            if (choices.tagCount() > 0) reward("bq_standard:choice", rewards).setTag("choices", choices);
        }

        NBTTagList required = new NBTTagList();
        for (JsonElement element : json.getAsJsonArray("pre")) {
            required.appendTag(UuidValueType.QUEST.writeId(id(element.getAsString())));
        }
        if (json.has("also")) {
            for (JsonElement element : json.getAsJsonArray("also")) {
                NBTTagCompound also = UuidValueType.QUEST.writeId(id(element.getAsString()));
                also.setByte("type", IQuest.RequirementType.IMPLICIT.id());
                required.appendTag(also);
            }
        }
        if (json.has("gtnh")) {
            for (JsonElement element : json.getAsJsonArray("gtnh")) {
                UUID id = UuidConverter.convertLegacyId(element.getAsInt());
                // A quest that no longer exists would lock ours forever.
                if (QuestDatabase.INSTANCE.containsKey(id)) {
                    required.appendTag(UuidValueType.QUEST.writeId(id));
                } else {
                    FMLLog.warning("[LittleHorizons] Quest chapter: GTNH quest %d not found.", element.getAsInt());
                }
            }
        }
        tag.setTag("properties", wrap(properties));
        tag.setTag("tasks", tasks);
        tag.setTag("rewards", rewards);
        tag.setTag("preRequisites", required);
        return tag;
    }

    private static NBTTagCompound wrap(NBTTagCompound properties) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("betterquesting", properties);
        return tag;
    }

    private static NBTTagCompound task(String type, NBTTagList tasks) {
        NBTTagCompound task = new NBTTagCompound();
        task.setString("taskID", type);
        task.setInteger("index", tasks.tagCount());
        tasks.appendTag(task);
        return task;
    }

    private static NBTTagCompound reward(String type, NBTTagList rewards) {
        NBTTagCompound reward = new NBTTagCompound();
        reward.setString("rewardID", type);
        reward.setInteger("index", rewards.tagCount());
        rewards.appendTag(reward);
        return reward;
    }

    private static void addRetrieval(NBTTagList tasks, NBTTagList items, boolean onlyOne, boolean consume) {
        NBTTagCompound task = task("bq_standard:retrieval", tasks);
        task.setTag("requiredItems", items);
        task.setBoolean("consume", consume);
        task.setBoolean("autoConsume", false);
        task.setBoolean("groupDetect", false);
        task.setBoolean("ignoreNBT", true);
        task.setBoolean("partialMatch", true);
        task.setBoolean("requireOnlyOneItem", onlyOne);
    }

    private static NBTTagList items(JsonArray array) {
        NBTTagList list = new NBTTagList();
        for (JsonElement element : array) {
            NBTTagCompound item = item(element.getAsString());
            if (item != null) list.appendTag(item);
        }
        return list;
    }

    /**
     * A diaper that is given to the player needs its complete NBT, or GregTech and stacking treat it as another item.
     */
    private static void completeDiaper(NBTTagCompound item) {
        Item diaper = (Item) Item.itemRegistry.getObject(item.getString("id"));
        if (!(diaper instanceof ItemDiaper)) return;
        ItemStack clean = Undergarment.createClean(
            Undergarment.typeOf(new ItemStack(diaper, 1, item.getShort("Damage"))),
            DiaperDesign.byIndex(0));
        item.setTag("tag", clean.getTagCompound());
    }

    /**
     * "modid:name:damage x3" (damage * = any), "@special x3" or "ore:name x3" (any item with that ore dictionary name);
     * "printed:cloth" / "printed:plastic" is any diaper with a design, "filled:bowl" any Baby Bowl with food; null and
     * a log line if the pack does not have
     * it.
     */
    static NBTTagCompound item(String spec) {
        String[] parts = spec.split(" x");
        int count = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
        ItemStack stack;
        String ore = parts[0].startsWith("ore:") ? parts[0].substring(4) : "";
        if (!ore.isEmpty()) {
            List<ItemStack> ores = OreDictionary.getOres(ore);
            stack = ores.isEmpty() ? null : ores.get(0);
        } else if (parts[0].startsWith("printed:")) {
            stack = PrintedDiaper.any(parts[0].endsWith(":plastic"));
        } else if (parts[0].equals("filled:bowl")) {
            stack = ItemBabyBowl.anyFilled();
        } else if (parts[0].startsWith("@")) {
            stack = GregTechIntegration.questItem(parts[0].substring(1));
        } else {
            boolean any = parts[0].endsWith(":*");
            stack = ItemLookup.find(any ? parts[0].substring(0, parts[0].length() - 2) : parts[0], 1);
            // Better Questing accepts every damage value of a tool-like item anyway (but see MixinItemComparison).
            if (stack != null && any && !stack.isItemStackDamageable()) {
                stack.setItemDamage(OreDictionary.WILDCARD_VALUE);
            }
        }
        if (stack == null || stack.getItem() == null) {
            FMLLog.warning("[LittleHorizons] Quest chapter: item '%s' not found.", parts[0]);
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", Item.itemRegistry.getNameForObject(stack.getItem()));
        tag.setInteger("Count", count);
        tag.setShort("Damage", (short) stack.getItemDamage());
        tag.setString("OreDict", ore);
        if (PrintedDiaper.isAny(stack) || stack.getItem() instanceof ItemBabyBowl && stack.hasTagCompound())
            tag.setTag("tag", stack.getTagCompound());
        return tag;
    }

    private static String string(JsonObject json, String key) {
        return json.get(key)
            .getAsString();
    }

    private static int integer(JsonObject json, String key) {
        return json.get(key)
            .getAsInt();
    }
}
