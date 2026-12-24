package dev.prismstudio.prismjail.config;

import dev.prismstudio.prismjail.PrismJail;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public final class Configs {
    private final PrismJail plugin;
    private FileConfiguration listMenu;

    public Configs(PrismJail plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        saveResource("menu/jail_list.yml");
        plugin.reloadConfig();
        listMenu = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "menu/jail_list.yml"));
    }

    public FileConfiguration main() {
        return plugin.getConfig();
    }

    public FileConfiguration listMenu() {
        return listMenu;
    }

    public String message(String path) {
        return main().getString("messages." + path, "").replace("{prefix}", main().getString("messages.prefix", ""));
    }

    public String prefixed(String path) {
        return main().getString("messages.prefix", "") + message(path);
    }

    private void saveResource(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.exists()) plugin.saveResource(path, false);
    }
}
