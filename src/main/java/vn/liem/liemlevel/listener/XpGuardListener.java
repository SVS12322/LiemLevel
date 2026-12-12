package vn.liem.liemlevel.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;

/**
 * Chan cac duong tieu hao / thay doi XP vanilla co the lam lech cap:
 * anvil, enchanting table, grindstone.
 *
 * <p>Khac voi {@link LevelGuardListener} (bat su kien level), lop nay chu dong
 * dong bo lai thanh XP sau moi thao tac trong cac inventory do.</p>
 */
public final class XpGuardListener implements Listener {

    private final LiemLevelPlugin plugin;

    public XpGuardListener(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilPrepare(PrepareAnvilEvent event) {
        if (!plugin.config().blockAnvil()) {
            return;
        }
        if (!(event.getView().getPlayer() instanceof Player)) {
            return;
        }
        // Chan hoan toan viec dat ten / sua do o anvil
        event.setResult(null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        InventoryType type = event.getInventory().getType();
        if (type == InventoryType.ANVIL
                || type == InventoryType.ENCHANTING
                || type == InventoryType.GRINDSTONE) {
            resync(player);
        }
    }

    private void resync(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            PlayerData data = plugin.levelManager().data(player);
            if (data != null) {
                plugin.levelManager().render(player, data);
            }
        });
    }
}
