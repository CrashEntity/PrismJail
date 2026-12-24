package dev.prismstudio.prismjail;

import dev.prismstudio.prismjail.command.JailCommand;
import dev.prismstudio.prismjail.command.JailInfoCommand;
import dev.prismstudio.prismjail.command.JailOfflineCommand;
import dev.prismstudio.prismjail.command.PrismJailCommand;
import dev.prismstudio.prismjail.command.UnjailCommand;
import dev.prismstudio.prismjail.config.Configs;
import dev.prismstudio.prismjail.jail.JailService;
import dev.prismstudio.prismjail.listener.JailListMenuListener;
import dev.prismstudio.prismjail.listener.JailProtectionListener;
import dev.prismstudio.prismjail.menu.JailListMenuService;
import dev.prismstudio.prismjail.storage.SqlJailStorage;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

/**
 * Основная логика плагина (core).
 * Загружается через {@link LocalCoreLoader} — как в PrismBattlePass.
 */
public final class PrismJailCore {
    private final PrismJail plugin;
    private Configs configs;
    private SqlJailStorage storage;
    private JailService jails;
    private JailListMenuService listMenu;

    public PrismJailCore(PrismJail plugin) {
        this.plugin = plugin;
    }

    public void onEnable() {
        configs = new Configs(plugin);
        storage = new SqlJailStorage(plugin);
        try {
            storage.open();
        } catch (RuntimeException e) {
            plugin.getLogger().severe(e.getMessage());
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }
        jails = new JailService(plugin, storage);
        listMenu = new JailListMenuService(plugin);
        jails.start();

        registerCommands();
        plugin.getServer().getPluginManager().registerEvents(new JailProtectionListener(plugin), plugin);
        plugin.getServer().getPluginManager().registerEvents(new JailListMenuListener(plugin), plugin);
    }

    public void onDisable() {
        if (jails != null) {
            jails.stop();
        }
        if (storage != null) {
            storage.close();
        }
    }

    public void reloadPlugin() {
        configs.reload();
        if (storage != null) {
            storage.close();
            storage.open();
        }
        if (jails != null) {
            jails.start();
        }
    }

    private void registerCommands() {
        JailCommand jailCommand = new JailCommand(plugin);
        register("jail", jailCommand, jailCommand);

        JailOfflineCommand offlineCommand = new JailOfflineCommand(plugin);
        register("jailoffline", offlineCommand, offlineCommand);

        register("jailinfo", new JailInfoCommand(plugin), null);

        UnjailCommand unjailCommand = new UnjailCommand(plugin);
        register("unjail", unjailCommand, unjailCommand);

        PrismJailCommand prismJailCommand = new PrismJailCommand(plugin);
        register("prismjail", prismJailCommand, prismJailCommand);
    }

    private void register(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = plugin.getCommand(name);
        if (command == null) {
            return;
        }
        command.setExecutor(executor);
        if (completer != null) {
            command.setTabCompleter(completer);
        }
    }

    public Configs configs() {
        return configs;
    }

    public JailService jails() {
        return jails;
    }

    public JailListMenuService listMenu() {
        return listMenu;
    }
}
