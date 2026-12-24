package dev.prismstudio.prismjail.util;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;

public final class Messages {
    private Messages() {
    }

    public static void send(PrismJail plugin, CommandSender sender, String path) {
        send(plugin, sender, path, Maps.of());
    }

    public static void send(PrismJail plugin, CommandSender sender, String path, Map<String, String> placeholders) {
        placeholders.put("prefix", CoreAccess.configs(plugin).main().getString("messages.prefix", ""));
        String fullPath = "messages." + path;
        if (CoreAccess.configs(plugin).main().isList(fullPath)) {
            List<String> lines = CoreAccess.configs(plugin).main().getStringList(fullPath);
            for (String line : lines) {
                Texts.send(sender, line, placeholders);
            }
            return;
        }
        Texts.send(sender, CoreAccess.configs(plugin).main().getString(fullPath, ""), placeholders);
    }
}
