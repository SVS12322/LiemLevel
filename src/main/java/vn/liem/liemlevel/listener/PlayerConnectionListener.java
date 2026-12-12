package vn.liem.liemlevel.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import vn.liem.liemlevel.LiemLevelPlugin;

/**
 * Nap du lieu khi join, luu khi quit.
 */
public final class PlayerConnectionListener implements Listener {

    private final LiemLevelPlugin plugin;

    public PlayerConnectionListener(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.levelManager().handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.levelManager().handleQuit(event.getPlayer());
    }
}
