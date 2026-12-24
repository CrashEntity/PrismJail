package dev.prismstudio.prismjail;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bootstrap-класс плагина (как PrismBattlePass).
 * Логика живёт в {@link PrismJailCore}, при защите — в зашифрованном core.bin.
 */
public final class PrismJail extends JavaPlugin {
    private Object core;

    @Override
    public void onEnable() {
        core = LocalCoreLoader.enable(PrismJail.class, this);
        logPluginState(true);
    }

    @Override
    public void onDisable() {
        callCore("onDisable");
        logPluginState(false);
    }

    public void reloadPlugin() {
        callCore("reloadPlugin");
    }

    public Object configs() {
        return callCore("configs");
    }

    public Object jails() {
        return callCore("jails");
    }

    public Object listMenu() {
        return callCore("listMenu");
    }

    private Object callCore(String method) {
        if (core == null) {
            return null;
        }
        try {
            return core.getClass().getMethod(method).invoke(core);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot call PrismJail core method " + method, exception);
        }
    }

    private void logPluginState(boolean enabled) {
        String name = getDescription().getName();
        String version = getDescription().getVersion();
        console("&7[&e" + name + "&7]");
        console("&7[&e" + name + "&7] &f| &fПлагин: &e" + name + " v" + version);
        console("&7[&e" + name + "&7] &f| &fРазработчик: &9t.me/PrismDeveloper");
        console("&7[&e" + name + "&7] &f| &fСтатус: " + (enabled ? "&aвключен" : "&cвыключен"));
        console("&7[&e" + name + "&7]");
    }

    private void console(String message) {
        getServer().getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&', message));
    }
}
