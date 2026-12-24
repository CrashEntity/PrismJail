package dev.prismstudio.prismjail.listener;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.jail.JailEntry;
import dev.prismstudio.prismjail.menu.JailListHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.UUID;

public final class JailListMenuListener implements Listener {
    private final PrismJail plugin;

    public JailListMenuListener(PrismJail plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getInventory().getHolder() instanceof JailListHolder)) return;
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        JailListHolder holder = (JailListHolder) event.getInventory().getHolder();
        int raw = event.getRawSlot();
        if (raw < 0 || raw >= event.getInventory().getSize()) {
            sync(player);
            return;
        }
        if (raw == CoreAccess.listMenu(plugin).previousSlot()) {
            if (CoreAccess.listMenu(plugin).hasAction("items.previous.actions", "[PREVIOUS_PAGE]")) CoreAccess.listMenu(plugin).open(player, Math.max(0, holder.page() - 1));
            return;
        }
        if (raw == CoreAccess.listMenu(plugin).refreshSlot()) {
            if (CoreAccess.listMenu(plugin).hasAction("items.refresh.actions", "[REFRESH]")) CoreAccess.listMenu(plugin).open(player, holder.page());
            return;
        }
        if (raw == CoreAccess.listMenu(plugin).nextSlot()) {
            if (CoreAccess.listMenu(plugin).hasAction("items.next.actions", "[NEXT_PAGE]")) CoreAccess.listMenu(plugin).open(player, holder.page() + 1);
            return;
        }
        UUID uuid = holder.uuid(raw);
        if (uuid == null) {
            sync(player);
            return;
        }
        JailEntry entry = null;
        for (JailEntry active : CoreAccess.jails(plugin).allActive()) {
            if (active.uuid().equals(uuid)) entry = active;
        }
        if (entry == null) {
            CoreAccess.listMenu(plugin).open(player, holder.page());
            return;
        }
        if (event.getClick() == ClickType.LEFT && CoreAccess.listMenu(plugin).hasAction("items.jail.actions", "[UNJAIL]")) {
            CoreAccess.jails(plugin).unjail(entry.name(), true, true);
            CoreAccess.listMenu(plugin).open(player, holder.page());
            return;
        }
        sync(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof JailListHolder)) return;
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player) sync((Player) event.getWhoClicked());
    }

    private void sync(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, player::updateInventory);
    }
}
