package dev.prismstudio.prismjail.menu;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.jail.JailEntry;
import dev.prismstudio.prismjail.util.Items;
import dev.prismstudio.prismjail.util.Maps;
import dev.prismstudio.prismjail.util.Texts;
import dev.prismstudio.prismjail.util.TimeText;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class JailListMenuService {
    private final PrismJail plugin;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm", new Locale("ru", "RU"));

    public JailListMenuService(PrismJail plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, int page) {
        int pages = pages();
        int safePage = Math.max(0, Math.min(page, pages - 1));
        JailListHolder holder = new JailListHolder(safePage);
        Inventory inventory = Bukkit.createInventory(holder, size(), Texts.color(title(safePage, pages)));
        holder.inventory(inventory);
        render(inventory, holder);
        player.openInventory(inventory);
    }

    public void render(Inventory inventory, JailListHolder holder) {
        inventory.clear();
        for (int slot : intList("items.filler.slots")) {
            inventory.setItem(slot, configured("items.filler", Maps.of()));
        }

        List<JailEntry> entries = CoreAccess.jails(plugin).allActive();
        List<Integer> slots = jailSlots();
        int start = holder.page() * slots.size();
        if (entries.isEmpty()) {
            inventory.setItem(CoreAccess.configs(plugin).listMenu().getInt("items.empty.slot", 22), configured("items.empty", Maps.of()));
        }
        for (int i = 0; i < slots.size(); i++) {
            int index = start + i;
            if (index >= entries.size()) break;
            JailEntry entry = entries.get(index);
            int slot = slots.get(i);
            holder.bind(slot, entry.uuid());
            inventory.setItem(slot, jailItem(entry));
        }

        inventory.setItem(previousSlot(), configured("items.previous", Maps.of()));
        inventory.setItem(refreshSlot(), configured("items.refresh", Maps.of()));
        inventory.setItem(nextSlot(), configured("items.next", Maps.of()));
    }

    public int previousSlot() {
        return CoreAccess.configs(plugin).listMenu().getInt("layout.previous-slot", 45);
    }

    public int refreshSlot() {
        return CoreAccess.configs(plugin).listMenu().getInt("layout.refresh-slot", 49);
    }

    public int nextSlot() {
        return CoreAccess.configs(plugin).listMenu().getInt("layout.next-slot", 53);
    }

    public boolean hasAction(String path, String action) {
        for (String value : CoreAccess.configs(plugin).listMenu().getStringList(path)) {
            if (value.equalsIgnoreCase(action)) return true;
        }
        return false;
    }

    private ItemStack jailItem(JailEntry entry) {
        Map<String, String> placeholders = Maps.of(
                "player", entry.name(),
                "uuid", entry.uuid().toString(),
                "time_left", TimeText.format(entry.remaining(System.currentTimeMillis())),
                "reason", entry.reason()
        );
        placeholders.put("jailed_by", entry.jailedBy());
        placeholders.put("jailed_at", dateFormat.format(new Date(entry.jailedAt())));
        placeholders.put("expires_at", dateFormat.format(new Date(entry.expiresAt())));
        ConfigurationSection section = CoreAccess.configs(plugin).listMenu().getConfigurationSection("items.jail");
        Material material = Material.matchMaterial(section == null ? "PLAYER_HEAD" : section.getString("material", "PLAYER_HEAD"));
        String name = CoreAccess.configs(plugin).listMenu().getString("items.jail.name", "&#FF7000{player}");
        List<String> lore = CoreAccess.configs(plugin).listMenu().getStringList("items.jail.lore");
        if (material != null && "PLAYER_HEAD".equals(material.name())) {
            return Items.playerHead(entry.name(), 1, name, lore, placeholders);
        }
        return Items.named(material == null ? Material.STONE : material, 1, name, lore, placeholders);
    }

    private ItemStack configured(String path, Map<String, String> placeholders) {
        ConfigurationSection section = CoreAccess.configs(plugin).listMenu().getConfigurationSection(path);
        if (section == null) return new ItemStack(Material.STONE);
        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) material = Material.STONE;
        return Items.named(material, section.getInt("amount", 1), section.getString("name", ""), section.getStringList("lore"), placeholders);
    }

    private List<Integer> jailSlots() {
        return intList("layout.jail-slots");
    }

    private int pages() {
        int perPage = Math.max(1, jailSlots().size());
        int total = CoreAccess.jails(plugin).allActive().size();
        return Math.max(1, (int) Math.ceil(total / (double) perPage));
    }

    private String title(int page, int pages) {
        return Texts.apply(CoreAccess.configs(plugin).listMenu().getString("title", "Джайл ({page}/{pages})"), Maps.of(
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages)
        ));
    }

    private int size() {
        int size = CoreAccess.configs(plugin).listMenu().getInt("size", 54);
        if (size < 9) return 9;
        if (size > 54) return 54;
        return size - size % 9;
    }

    private List<Integer> intList(String path) {
        List<Integer> out = new ArrayList<Integer>();
        for (Object value : CoreAccess.configs(plugin).listMenu().getList(path, new ArrayList<Object>())) {
            if (value instanceof Number) out.add(((Number) value).intValue());
        }
        return out;
    }
}
