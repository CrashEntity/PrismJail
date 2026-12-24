package dev.prismstudio.prismjail.command;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.util.Messages;
import dev.prismstudio.prismjail.util.Maps;
import dev.prismstudio.prismjail.util.Texts;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class UnjailCommand implements CommandExecutor, TabCompleter {
    private final PrismJail plugin;

    public UnjailCommand(PrismJail plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!has(sender, "prismjail.unjail")) return true;
        if (args.length < 1) {
            Messages.send(plugin, sender, "usage.unjail");
            return true;
        }
        if (!CoreAccess.jails(plugin).unjail(args[0], true, true)) {
            Texts.send(sender, CoreAccess.configs(plugin).message("not-jailed"), Maps.of("player", args[0]));
            return true;
        }
        Texts.send(sender, CoreAccess.configs(plugin).message("unjailed-sender"), Maps.of("player", args[0]));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("prismjail.unjail") && !sender.hasPermission("prismjail.admin")) return Collections.emptyList();
        if (args.length == 1) {
            List<String> names = new ArrayList<String>();
            CoreAccess.jails(plugin).allActive().forEach(entry -> names.add(entry.name()));
            return filter(names, args[0]);
        }
        return Collections.emptyList();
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
