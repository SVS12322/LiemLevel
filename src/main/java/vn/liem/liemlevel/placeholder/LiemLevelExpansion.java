package vn.liem.liemlevel.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;

import java.util.Locale;

/**
 * PlaceholderAPI:
 *   %liemlevel_level%
 *   %liemlevel_points%
 *   %liemlevel_xp%
 *   %liemlevel_xp_required%
 *   %liemlevel_xp_progress%     (0-100)
 *   %liemlevel_bonus_<stat%>    (bonus da mua cho 1 stat)
 */
public final class LiemLevelExpansion extends PlaceholderExpansion {

    private final LiemLevelPlugin plugin;

    public LiemLevelExpansion(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "liemlevel";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Liem";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || !player.isOnline()) {
            Player online = player == null ? null : player.getPlayer();
            if (online == null) {
                return "";
            }
        }
        Player online = player.getPlayer();
        if (online == null) {
            return "";
        }
        PlayerData data = plugin.levelManager().data(online);
        if (data == null) {
            return "";
        }

        String key = params.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "level" -> String.valueOf(data.level());
            case "points" -> String.valueOf(data.points());
            case "xp" -> trim(data.xp());
            case "xp_required" -> trim(plugin.expFormula().requiredFor(data.level()));
            case "xp_progress" -> String.valueOf(progress(data));
            case "max_level" -> String.valueOf(plugin.config().maxLevel());
            default -> {
                if (key.startsWith("bonus_")) {
                    yield String.valueOf(data.bonus(key.substring("bonus_".length())));
                }
                yield null;
            }
        };
    }

    private int progress(PlayerData data) {
        double need = plugin.expFormula().requiredFor(data.level());
        if (need <= 0) {
            return 100;
        }
        return (int) Math.min(100, Math.round(data.xp() / need * 100));
    }

    private static String trim(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
