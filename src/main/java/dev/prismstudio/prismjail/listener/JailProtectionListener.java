package dev.prismstudio.prismjail.listener;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.util.Texts;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Locale;

public final class JailProtectionListener implements Listener {
    private final PrismJail plugin;

    public JailProtectionListener(PrismJail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> CoreAccess.jails(plugin).handleJoin(event.getPlayer()), 10L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!prevent("commands") || !CoreAccess.jails(plugin).isJailed(event.getPlayer())) return;
        String command = normalizeCommand(event.getMessage());
        for (String allowed : CoreAccess.configs(plugin).main().getStringList("settings.allowed-commands")) {
            String normalizedAllowed = normalizeCommand(allowed);
            if (command.equals(normalizedAllowed) || command.startsWith(normalizedAllowed + " ")) {
                return;
            }
        }
        event.setCancelled(true);
        Texts.send(event.getPlayer(), CoreAccess.configs(plugin).message("blocked-command"));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        cancel(event.getPlayer(), "block-break", event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        cancel(event.getPlayer(), "block-place", event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!prevent("interaction") || !CoreAccess.jails(plugin).isJailed(event.getPlayer())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        cancel(event.getPlayer(), "item-drop", event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!prevent("item-pickup") || !CoreAccess.jails(plugin).isJailed((Player) event.getEntity())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventory(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!prevent("inventory-click") || !CoreAccess.jails(plugin).isJailed((Player) event.getWhoClicked())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!prevent("damage") || !CoreAccess.jails(plugin).isJailed((Player) event.getEntity())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPvP(EntityDamageByEntityEvent event) {
        if (!prevent("pvp")) return;
        Player damager = player(event.getDamager());
        Player victim = player(event.getEntity());
        if ((damager != null && CoreAccess.jails(plugin).isJailed(damager)) || (victim != null && CoreAccess.jails(plugin).isJailed(victim))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!prevent("teleport") || !CoreAccess.jails(plugin).isJailed(event.getPlayer())) return;
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN) return;
        event.setCancelled(true);
        Texts.send(event.getPlayer(), CoreAccess.configs(plugin).message("blocked-action"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()
                && event.getFrom().getWorld() == event.getTo().getWorld()) return;
        CoreAccess.jails(plugin).keepInside(event.getPlayer());
    }

    private void cancel(Player player, String key, org.bukkit.event.Cancellable event) {
        if (!prevent(key) || !CoreAccess.jails(plugin).isJailed(player)) return;
        event.setCancelled(true);
        Texts.send(player, CoreAccess.configs(plugin).message("blocked-action"));
    }

    private boolean prevent(String key) {
        return CoreAccess.configs(plugin).main().getBoolean("settings.prevent." + key, true);
    }

    private Player player(Entity entity) {
        return entity instanceof Player ? (Player) entity : null;
    }

    private String normalizeCommand(String command) {
        String normalized = command == null ? "" : command.trim().toLowerCase(Locale.ROOT);
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }
}
