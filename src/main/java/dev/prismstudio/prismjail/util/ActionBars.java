package dev.prismstudio.prismjail.util;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

public final class ActionBars {
    private static boolean warned;

    private ActionBars() {
    }

    public static void send(JavaPlugin plugin, Player player, String message) {
        if (sendSpigot(player, message)) return;
        if (sendPaperString(player, message)) return;
        if (!warned) {
            warned = true;
            plugin.getLogger().warning("Could not send actionbar on this server version. Jail still works, but actionbar timer is unavailable.");
        }
    }

    private static boolean sendSpigot(Player player, String message) {
        try {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean sendPaperString(Player player, String message) {
        try {
            Method method = player.getClass().getMethod("sendActionBar", String.class);
            method.invoke(player, message);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
