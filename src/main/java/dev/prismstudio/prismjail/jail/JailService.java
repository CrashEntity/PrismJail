package dev.prismstudio.prismjail.jail;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.storage.JailStorage;
import dev.prismstudio.prismjail.util.ActionBars;
import dev.prismstudio.prismjail.util.Maps;
import dev.prismstudio.prismjail.util.Texts;
import dev.prismstudio.prismjail.util.TimeText;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class JailService {
    private final PrismJail plugin;
    private final JailStorage storage;
    private BukkitTask task;

    public JailService(PrismJail plugin, JailStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    public void start() {
        stop();
        long period = Math.max(1L, CoreAccess.configs(plugin).main().getLong("settings.actionbar-period-ticks", 20L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, period);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    public JailEntry jail(Player target, String reason, long durationMillis, String jailedBy) {
        if (jailLocation() == null) return null;
        JailEntry entry = new JailEntry(target.getUniqueId(), target.getName(), reason, jailedBy, System.currentTimeMillis(), System.currentTimeMillis() + durationMillis);
        storage.save(entry);
        teleportToJail(target);
        sendActionbar(target, entry);
        return entry;
    }

    @SuppressWarnings("deprecation")
    public JailEntry jailOffline(String name, String reason, long durationMillis, String jailedBy) {
        if (jailLocation() == null) return null;
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        UUID uuid = offline.getUniqueId();
        if (uuid == null) uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        JailEntry entry = new JailEntry(uuid, name, reason, jailedBy, System.currentTimeMillis(), System.currentTimeMillis() + durationMillis);
        storage.save(entry);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            teleportToJail(online);
            sendActionbar(online, entry);
        }
        return entry;
    }

    public boolean unjail(String name, boolean teleport, boolean notify) {
        JailEntry entry = storage.getByName(name);
        if (entry == null) return false;
        storage.delete(entry.uuid());
        Player player = Bukkit.getPlayer(entry.uuid());
        if (player != null) {
            if (teleport) teleportToRelease(player);
            if (notify) Texts.send(player, CoreAccess.configs(plugin).message("unjailed-target"));
        }
        return true;
    }

    public JailEntry get(Player player) {
        return storage.get(player.getUniqueId());
    }

    public JailEntry get(String name) {
        return storage.getByName(name);
    }

    public List<JailEntry> allActive() {
        long now = System.currentTimeMillis();
        List<JailEntry> active = new ArrayList<JailEntry>();
        for (JailEntry entry : storage.all()) {
            if (entry.expired(now)) {
                storage.delete(entry.uuid());
            } else {
                active.add(entry);
            }
        }
        return active;
    }

    public boolean isJailed(Player player) {
        JailEntry entry = get(player);
        if (entry == null) return false;
        if (entry.expired(System.currentTimeMillis())) {
            releaseExpired(entry, player);
            return false;
        }
        return true;
    }

    public void handleJoin(Player player) {
        JailEntry entry = get(player);
        if (entry == null) return;
        if (entry.expired(System.currentTimeMillis())) {
            releaseExpired(entry, player);
            return;
        }
        teleportToJail(player);
    }

    public void keepInside(Player player) {
        if (!isJailed(player)) return;
        Location jail = jailLocation();
        if (jail == null) return;
        Location current = player.getLocation();
        if (current.getWorld() == null || !current.getWorld().equals(jail.getWorld())) {
            player.teleport(jail);
        }
    }

    public void teleportToJail(Player player) {
        Location location = jailLocation();
        if (location != null) player.teleport(location);
    }

    private void teleportToRelease(Player player) {
        Location location = configuredLocation("release");
        if (location != null) player.teleport(location);
    }

    private Location jailLocation() {
        return configuredLocation("jail");
    }

    private Location configuredLocation(String section) {
        String worldName = CoreAccess.configs(plugin).main().getString(section + ".world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(
                world,
                CoreAccess.configs(plugin).main().getDouble(section + ".x", 0.5D),
                CoreAccess.configs(plugin).main().getDouble(section + ".y", 80.0D),
                CoreAccess.configs(plugin).main().getDouble(section + ".z", 0.5D),
                (float) CoreAccess.configs(plugin).main().getDouble(section + ".yaw", 0.0D),
                (float) CoreAccess.configs(plugin).main().getDouble(section + ".pitch", 0.0D)
        );
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (JailEntry entry : storage.all()) {
            Player player = Bukkit.getPlayer(entry.uuid());
            if (entry.expired(now)) {
                releaseExpired(entry, player);
                continue;
            }
            if (player != null && player.isOnline()) {
                sendActionbar(player, entry);
                keepInside(player);
            }
        }
    }

    private void releaseExpired(JailEntry entry, Player player) {
        storage.delete(entry.uuid());
        if (player != null && player.isOnline()) {
            teleportToRelease(player);
            Texts.send(player, CoreAccess.configs(plugin).message("released"));
        }
    }

    private void sendActionbar(Player player, JailEntry entry) {
        Map<String, String> placeholders = Maps.of("time", TimeText.format(entry.remaining(System.currentTimeMillis())));
        String message = Texts.color(Texts.apply(CoreAccess.configs(plugin).message("actionbar"), placeholders));
        ActionBars.send(plugin, player, message);
    }
}
