package dev.prismstudio.prismjail.command;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.jail.JailEntry;
import dev.prismstudio.prismjail.util.Maps;
import dev.prismstudio.prismjail.util.Messages;
import dev.prismstudio.prismjail.util.Texts;
import dev.prismstudio.prismjail.util.TimeText;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class JailInfoCommand implements CommandExecutor {
    private final PrismJail plugin;

    public JailInfoCommand(PrismJail plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            Texts.send(sender, CoreAccess.configs(plugin).message("only-player"));
            return true;
        }
        Player player = (Player) sender;
        JailEntry entry = CoreAccess.jails(plugin).get(player);
        if (entry == null || entry.expired(System.currentTimeMillis())) {
            Messages.send(plugin, player, "jailinfo-free");
            return true;
        }
        Messages.send(plugin, player, "jailinfo", Maps.of(
                "time", TimeText.format(entry.remaining(System.currentTimeMillis())),
                "reason", entry.reason()
        ));
        return true;
    }
}
