package dev.prismstudio.prismjail.command;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.util.Texts;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;

public final class PrismJailCommand implements CommandExecutor, TabCompleter {
    private final PrismJail plugin;

    public PrismJailCommand(PrismJail plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase();
        if ("reload".equals(sub)) {
            if (!has(sender, "prismjail.reload")) return true;
            plugin.reloadPlugin();
            Texts.send(sender, CoreAccess.configs(plugin).message("reload"));
            return true;
        }
        if ("list".equals(sub)) {
            if (!has(sender, "prismjail.list")) return true;
            if (!(sender instanceof Player)) {
                Texts.send(sender, CoreAccess.configs(plugin).message("only-player"));
                return true;
            }
            CoreAccess.listMenu(plugin).open((Player) sender, 0);
            return true;
        }
        help(sender);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("prismjail.admin") && !sender.hasPermission("prismjail.reload") && !sender.hasPermission("prismjail.list")) return Collections.emptyList();
        if (args.length == 1) return filter(Arrays.asList("reload", "list"), args[0]);
        return Collections.emptyList();
    }

    private void help(CommandSender sender) {
        for (String line : CoreAccess.configs(plugin).main().getStringList("messages.usage.prismjail")) Texts.send(sender, line);
    }

    private boolean has(CommandSender sender, String permission) {
        if (sender.hasPermission(permission) || sender.hasPermission("prismjail.admin")) return true;
        Texts.send(sender, CoreAccess.configs(plugin).message("no-permission"));
        return false;
    }

    private List<String> filter(List<String> values, String token) {
        List<String> result = new ArrayList<String>();
        String lower = token == null ? "" : token.toLowerCase();
        for (String value : values) if (value.toLowerCase().startsWith(lower)) result.add(value);
        return result;
    }
}
