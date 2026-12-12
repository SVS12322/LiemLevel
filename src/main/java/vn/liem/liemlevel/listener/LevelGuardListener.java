package vn.liem.liemlevel.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLevelChangeEvent;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;

/**
 * Bao ve cap do: bat moi thay doi level vanilla khong xuat phat tu LiemLevel
 * (anvil, /xp, plugin khac...) va keo ve dung du lieu da luu.
 *
 * <p>Day la lop chan dupe thu 2, sau {@link ExpListener}. Cap duoc dua ve o
 * tick ke tiep de server kip xu ly xong thay doi goc.</p>
 */
public final class LevelGuardListener implements Listener {

    private final LiemLevelPlugin plugin;

    public LevelGuardListener(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevelChange(PlayerLevelChangeEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.levelManager().data(player);
        if (data == null) {
            return;
        }
        // LiemLevel luon dat level = data.level(); chi ve lai khi lech
        if (event.getNewLevel() != data.level()) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                PlayerData latest = plugin.levelManager().data(player);
                if (latest != null && player.isOnline()) {
                    plugin.levelManager().render(player, latest);
                }
            });
        }
    }
}
