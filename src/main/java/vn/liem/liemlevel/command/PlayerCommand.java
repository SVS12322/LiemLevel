package vn.liem.liemlevel.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.gui.UpgradeGui;
import vn.liem.liemlevel.util.Text;

/**
 * /ll - mo GUI nang chi so.
 */
public final class PlayerCommand implements CommandExecutor {

    private final LiemLevelPlugin plugin;

    public PlayerCommand(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.color(plugin.config().message("player-only")
                    .replace("%prefix%", plugin.config().prefix())));
            return true;
        }
        if (!player.hasPermission("liemlevel.use")) {
            player.sendMessage(Text.color(plugin.config().message("no-permission")
                    .replace("%prefix%", plugin.config().prefix())));
            return true;
        }
        UpgradeGui.open(plugin, player);
        return true;
    }
}
