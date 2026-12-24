package dev.prismstudio.prismjail.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.Map;

public final class Items {
    private Items() {
    }

    public static ItemStack named(Material material, int amount, String name, List<String> lore, Map<String, String> placeholders) {
        ItemStack item = new ItemStack(material == null ? Material.STONE : material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Texts.color(Texts.apply(name, placeholders)));
            meta.setLore(Texts.color(Texts.apply(lore, placeholders)));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    @SuppressWarnings("deprecation")
    public static ItemStack playerHead(String owner, int amount, String name, List<String> lore, Map<String, String> placeholders) {
        Material material = Material.matchMaterial("PLAYER_HEAD");
        if (material == null) material = Material.matchMaterial("SKULL_ITEM");
        ItemStack item = new ItemStack(material == null ? Material.STONE : material, Math.max(1, amount), (short) 3);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Texts.color(Texts.apply(name, placeholders)));
            meta.setLore(Texts.color(Texts.apply(lore, placeholders)));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            if (meta instanceof SkullMeta) {
                ((SkullMeta) meta).setOwner(owner);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
