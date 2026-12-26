package com.littlehorizons.mod.integration;

import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.FMLLog;

/**
 * Our offers in GTNH's Vending Machine, read from {@code assets/littlehorizons/quests/trades.json}. Each one unlocks
 * with a quest of {@link QuestChapter}. The Vending Machine reads its own offers from a config file at every server
 * start; ours are only added in memory afterwards. It is a soft dependency without compile access, so all calls go
 * through reflection.
 */
final class VendingTrades {

    private static final String FILE = "/assets/littlehorizons/quests/trades.json";
    private static final String PACKAGE = "com.cubefury.vendingmachine.";

    /** Offer id to its definition, to put them back after {@code /vending reload database}. */
    private static final Map<UUID, NBTTagCompound> TRADES = new LinkedHashMap<UUID, NBTTagCompound>();

    private VendingTrades() {}

    static void clear() {
        TRADES.clear();
    }

    static void install() throws Exception {
        TRADES.clear();
        JsonObject file;
        try (Reader reader = new InputStreamReader(
            VendingTrades.class.getResourceAsStream(FILE),
            StandardCharsets.UTF_8)) {
            file = new JsonParser().parse(reader)
                .getAsJsonObject();
        }
        Map<UUID, NBTTagCompound> trades = new LinkedHashMap<UUID, NBTTagCompound>();
        for (JsonElement element : file.getAsJsonArray("trades")) {
            JsonObject json = element.getAsJsonObject();
            // Fixed ids: the Vending Machine saves the waiting time of every offer under them.
            UUID id = UUID.nameUUIDFromBytes(
                ("littlehorizons:trade/" + json.get("id")
                    .getAsString()).getBytes(StandardCharsets.UTF_8));
            NBTTagCompound trade = trade(id, json);
            if (trade != null) trades.put(id, trade);
        }
        add(trades);
        TRADES.putAll(trades);
        FMLLog.info("[LittleHorizons] Vending Machine: %d offers added.", TRADES.size());
    }

    static void restoreIfMissing() throws Exception {
        if (TRADES.isEmpty()) return;
        Map<?, ?> groups = groups(database());
        if (groups.keySet()
            .containsAll(TRADES.keySet())) return;
        add(TRADES);
        Class.forName(PACKAGE + "network.handlers.NetTradeDbSync")
            .getMethod("sendDatabase", EntityPlayerMP.class, boolean.class)
            .invoke(null, null, false);
        FMLLog.info("[LittleHorizons] Vending Machine: offers restored.");
    }

    private static NBTTagCompound trade(UUID id, JsonObject json) {
        NBTTagCompound goods = QuestChapter.item(
            json.get("goods")
                .getAsString());
        UUID quest = QuestChapter.questId(
            json.get("quest")
                .getAsString());
        // Without its quest the offer could never be unlocked.
        if (goods == null || quest == null) return null;

        NBTTagCompound price = new NBTTagCompound();
        price.setString(
            "type",
            json.get("coin")
                .getAsString());
        price.setInteger(
            "value",
            json.get("price")
                .getAsInt());
        NBTTagCompound trade = new NBTTagCompound();
        trade.setTag("fromCurrency", listOf(price));
        trade.setTag("toItems", listOf(goods));

        NBTTagCompound requirement = new NBTTagCompound();
        requirement.setString("name", "betterquesting");
        requirement.setTag("quest", uuid("questID", quest));

        NBTTagCompound group = new NBTTagCompound();
        group.setTag("id", uuid("tradeGroupID", id));
        group.setString(
            "category",
            json.get("category")
                .getAsString());
        group.setInteger(
            "cooldown",
            json.get("cooldown")
                .getAsInt());
        group.setInteger("maxTrades", -1);
        group.setTag("trades", listOf(trade));
        group.setTag("requirements", listOf(requirement));
        return group;
    }

    private static void add(Map<UUID, NBTTagCompound> trades) throws Exception {
        Object database = database();
        Class<?> type = database.getClass();
        // An operator command can write our offers to the config file. The ones from there may be outdated.
        groups(database).keySet()
            .removeAll(trades.keySet());
        Method byCategory = null;
        for (Method method : type.getMethods()) {
            if (method.getName()
                .equals("getTradeGroupsFromCategory")) byCategory = method;
        }
        if (byCategory != null) {
            Collection<?> categories = (Collection<?>) type.getMethod("getTradeCategories")
                .invoke(database);
            if (categories != null) {
                for (Object category : categories) {
                    Collection<?> inCategory = (Collection<?>) byCategory.invoke(database, category);
                    if (inCategory != null) inCategory.removeAll(trades.keySet());
                }
            }
        }

        NBTTagList groups = new NBTTagList();
        for (NBTTagCompound trade : trades.values()) groups.appendTag(trade.copy());
        NBTTagCompound tag = new NBTTagCompound();
        // Reading overwrites the version of the whole list, so it has to stay the same.
        tag.setInteger(
            "version",
            type.getField("version")
                .getInt(database));
        tag.setTag("tradeGroups", groups);
        type.getMethod("readFromNBT", NBTTagCompound.class, boolean.class, boolean.class)
            .invoke(database, tag, true, false);
    }

    private static Object database() throws Exception {
        return Class.forName(PACKAGE + "trade.TradeDatabase")
            .getField("INSTANCE")
            .get(null);
    }

    private static Map<?, ?> groups(Object database) throws Exception {
        return (Map<?, ?>) database.getClass()
            .getMethod("getTradeGroups")
            .invoke(database);
    }

    private static NBTTagCompound uuid(String name, UUID id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong(name + "High", id.getMostSignificantBits());
        tag.setLong(name + "Low", id.getLeastSignificantBits());
        return tag;
    }

    private static NBTTagList listOf(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        list.appendTag(tag);
        return list;
    }
}
