package com.littlehorizons.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

/**
 * Coloured chat messages. Green for flavour texts (the nice, caring ones), yellow for warnings and accidents (also
 * for "you need X" refusals, they warn about a missing thing).
 */
public final class Chat {

    private Chat() {}

    public static void flavor(EntityPlayer player, String key, Object... args) {
        send(player, EnumChatFormatting.GREEN, key, args);
    }

    public static void warn(EntityPlayer player, String key, Object... args) {
        send(player, EnumChatFormatting.YELLOW, key, args);
    }

    private static void send(EntityPlayer player, EnumChatFormatting color, String key, Object[] args) {
        ChatComponentTranslation message = new ChatComponentTranslation(key, args);
        message.getChatStyle()
            .setColor(color);
        player.addChatMessage(message);
    }
}
