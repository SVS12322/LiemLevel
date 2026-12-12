package vn.liem.liemlevel.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

/**
 * Tao ItemStack tu chuoi cau hinh kieu:
 *   "STONE"
 *   "player_head texture:<base64>"
 * Ten/lore da duoc to mau truoc khi truyen vao.
 */
public final class ItemBuilder {

    private ItemBuilder() {
    }

    public static ItemStack build(String icon, String name, List<String> lore) {
        ItemStack item = parseIcon(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name == null ? "" : name);
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public static ItemStack parseIcon(String icon) {
        if (icon == null || icon.isBlank()) {
            return new ItemStack(Material.PAPER);
        }
        String raw = icon.trim();

        if (raw.toLowerCase().startsWith("player_head")) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            int idx = raw.indexOf("texture:");
            if (idx >= 0) {
                String texture = raw.substring(idx + "texture:".length()).trim();
                applyTexture(head, texture);
            }
            return head;
        }

        Material material = Material.matchMaterial(raw.toUpperCase().replace(' ', '_'));
        return new ItemStack(material == null ? Material.PAPER : material);
    }

    private static void applyTexture(ItemStack head, String texture) {
        ItemMeta meta = head.getItemMeta();
        if (!(meta instanceof SkullMeta skullMeta)) {
            return;
        }
        try {
            PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(texture.getBytes()));
            profile.setProperty(new ProfileProperty("textures", texture));
            skullMeta.setPlayerProfile(profile);
            head.setItemMeta(skullMeta);
        } catch (Throwable ignored) {
            // texture hong -> de skull mac dinh
        }
    }
}
