package com.littlehorizons.mod.integration;

import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * Soft dependency on Better Questing: everything that touches its classes is in {@link QuestChapter}, which is only
 * loaded when the mod is installed. If something in Better Questing changed, the chapter is switched off with a log
 * line and the game goes on without it.
 */
public final class QuestIntegration {

    private static boolean active;
    private static boolean trading;
    private static int timer;

    private QuestIntegration() {}

    /** Better Questing has read its quests and all progress by now, and no player is logged in yet. */
    public static void serverStarted() {
        active = false;
        trading = false;
        if (!Loader.isModLoaded("betterquesting")) return;
        try {
            QuestChapter.install();
            active = true;
        } catch (Throwable t) {
            failed(t);
            return;
        }
        if (!Loader.isModLoaded("vendingmachine")) return;
        try {
            VendingTrades.install();
            trading = true;
        } catch (Throwable t) {
            tradesFailed(t);
        }
    }

    /** Once per second: brings chapter and offers back if an operator has reloaded the default quests or trades. */
    public static void serverTick() {
        if (!active || ++timer < 20) return;
        timer = 0;
        try {
            QuestChapter.restoreIfMissing();
        } catch (Throwable t) {
            failed(t);
        }
        if (!trading) return;
        try {
            VendingTrades.restoreIfMissing();
        } catch (Throwable t) {
            tradesFailed(t);
        }
    }

    /** Once per second and player: completes the checkbox quests of things the player has done. */
    public static void checkPlayer(EntityPlayer player) {
        if (!active) return;
        try {
            QuestChapter.checkPlayer(player);
        } catch (Throwable t) {
            failed(t);
        }
    }

    /** The server has stopped: drop references to the closed world's quest and trade databases. */
    public static void clear() {
        active = false;
        trading = false;
        timer = 0;
        if (Loader.isModLoaded("betterquesting")) {
            try {
                QuestChapter.clear();
            } catch (Throwable ignored) {
                // nothing to clean up if Better Questing was never active
            }
        }
        VendingTrades.clear();
    }

    private static void tradesFailed(Throwable t) {
        trading = false;
        FMLLog.warning("[LittleHorizons] No offers in the Vending Machine, it did not cooperate: %s", t);
        t.printStackTrace();
    }

    private static void failed(Throwable t) {
        active = false;
        FMLLog.warning("[LittleHorizons] The quest chapter is switched off, Better Questing did not cooperate: %s", t);
        t.printStackTrace();
    }
}
