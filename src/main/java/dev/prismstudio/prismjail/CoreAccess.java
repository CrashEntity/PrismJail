package dev.prismstudio.prismjail;

import dev.prismstudio.prismjail.config.Configs;
import dev.prismstudio.prismjail.jail.JailService;
import dev.prismstudio.prismjail.menu.JailListMenuService;

/**
 * Типизированный доступ к core (как в PrismBattlePass).
 * Во время onEnable() используется BOOT_CORE, после — plugin.core через reflection.
 */
public final class CoreAccess {
    private static final ThreadLocal<PrismJailCore> BOOT_CORE = new ThreadLocal<PrismJailCore>();

    private CoreAccess() {
    }

    public static void attachBootCore(PrismJailCore core) {
        BOOT_CORE.set(core);
    }

    public static void detachBootCore() {
        BOOT_CORE.remove();
    }

    public static Configs configs(PrismJail plugin) {
        PrismJailCore core = BOOT_CORE.get();
        return core == null ? (Configs) plugin.configs() : core.configs();
    }

    public static JailService jails(PrismJail plugin) {
        PrismJailCore core = BOOT_CORE.get();
        return core == null ? (JailService) plugin.jails() : core.jails();
    }

    public static JailListMenuService listMenu(PrismJail plugin) {
        PrismJailCore core = BOOT_CORE.get();
        return core == null ? (JailListMenuService) plugin.listMenu() : core.listMenu();
    }
}
