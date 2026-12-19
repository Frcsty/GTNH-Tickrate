package com.frcsty.gtnhtick.util;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/**
 * Messages are translated on the server, so clients without the mod see text instead of raw keys.
 */
public final class Messages {

    private Messages() {}

    public static String translate(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("gtnhtick." + key, args);
    }

    /**
     * Escapes text that is passed where vanilla expects a translation key (command exceptions, admin broadcasts),
     * so a '%' in it is not read as a format specifier.
     */
    public static String asKey(String text) {
        return text.replace("%", "%%");
    }

    /** Sends the text to every online op, formatted like vanilla's admin broadcasts. */
    public static void broadcastToOps(String text) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        ServerConfigurationManager players = server.getConfigurationManager();
        if (players == null) {
            return;
        }
        ChatComponentTranslation message = new ChatComponentTranslation(
            "chat.type.admin",
            "Server",
            new ChatComponentText(text));
        message.getChatStyle()
            .setColor(EnumChatFormatting.GRAY);
        message.getChatStyle()
            .setItalic(Boolean.TRUE);
        @SuppressWarnings("unchecked")
        List<EntityPlayerMP> online = players.playerEntityList;
        for (EntityPlayerMP player : online) {
            if (players.func_152596_g(player.getGameProfile())) {
                player.addChatMessage(message);
            }
        }
    }
}
