package dev.prismstudio.prismjail.command;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.jail.JailEntry;
import dev.prismstudio.prismjail.util.Maps;
import dev.prismstudio.prismjail.util.Texts;
import dev.prismstudio.prismjail.util.TimeText;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class JailCommand implements CommandExecutor, TabCompleter {
    private final PrismJail plugin;

    public JailCommand(PrismJail plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!has(sender, "prismjail.jail")) return true;
        if (args.length < 3) {
            usage(sender, "jail");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            Texts.send(sender, CoreAccess.configs(plugin).message("player-not-found"), Maps.of("player", args[0]));
            return true;
        }
        if (target.hasPermission("prismjail.bypass")) {
            Texts.send(sender, CoreAccess.configs(plugin).message("no-permission"));
            return true;
        }
        if (CoreAccess.jails(plugin).get(target) != null) {
            Texts.send(sender, CoreAccess.configs(plugin).message("already-jailed"), Maps.of("player", target.getName()));
            return true;
        }

        long duration = TimeText.parseMillis(args[1]);
        if (duration <= 0L) {
            Texts.send(sender, CoreAccess.configs(plugin).message("invalid-time"));
            return true;
        }
        String reason = join(args, 2);
        JailEntry entry = CoreAccess.jails(plugin).jail(target, reason, duration, sender.getName());
        if (entry == null) {
            Texts.send(sender, CoreAccess.configs(plugin).message("invalid-location"));
            return true;
        }
        Texts.send(sender, CoreAccess.configs(plugin).message("jailed-sender"), Maps.of(
                "player", entry.name(),
                "time", TimeText.format(duration),
                "reason", reason
        ));
        Texts.send(target, CoreAccess.configs(plugin).message("jailed-target"), Maps.of(
                "time", TimeText.format(duration),
                "reason", reason
        ));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("prismjail.jail") && !sender.hasPermission("prismjail.admin")) return Collections.emptyList();
        if (args.length == 1) {
            List<String> players = new ArrayList<String>();
            for (Player player : Bukkit.getOnlinePlayers()) players.add(player.getName());
            return filter(players, args[0]);
        }
        if (args.length == 2) return filter(list("30s", "10m", "60m", "24h", "7d"), args[1]);
        if (args.length == 3) return Collections.singletonList("<причина>");
        return Collections.emptyList();
    }

    private void usage(CommandSender sender, String path) {
        for (String line : CoreAccess.configs(plugin).main().getStringList("messages.usage." + path)) Texts.send(sender, line);
    }

    private boolean has(CommandSender sender, String permission) {
        if (sender.hasPermission(permission) || sender.hasPermission("prismjail.admin")) return true;
        Texts.send(sender, CoreAccess.configs(plugin).message("no-permission"));
        return false;
    }

    private String join(String[] args, int from) {
        StringBuilder builder = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (builder.length() > 0) builder.append(' ');
            builder.append(args[i]);
        }
        return builder.toString();
    }

    private List<String> list(String... values) {
        List<String> list = new ArrayList<String>();
        Collections.addAll(list, values);
        return list;
    }

    private List<String> filter(List<String> values, String token) {
        List<String> result = new ArrayList<String>();
        String lower = token == null ? "" : token.toLowerCase();
        for (String value : values) if (value.toLowerCase().startsWith(lower)) result.add(value);
        return result;
    }
}
