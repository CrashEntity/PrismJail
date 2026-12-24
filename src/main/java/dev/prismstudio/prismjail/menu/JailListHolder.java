package dev.prismstudio.prismjail.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class JailListHolder implements InventoryHolder {
    private final int page;
    private final Map<Integer, UUID> slots = new HashMap<Integer, UUID>();
    private Inventory inventory;

    public JailListHolder(int page) {
        this.page = page;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public int page() {
        return page;
    }

    public void bind(int slot, UUID uuid) {
        slots.put(slot, uuid);
    }

    public UUID uuid(int slot) {
        return slots.get(slot);
    }
}
