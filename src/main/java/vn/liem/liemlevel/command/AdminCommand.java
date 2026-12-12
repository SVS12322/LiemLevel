package vn.liem.liemlevel.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;
import vn.liem.liemlevel.util.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * /lladmin setlevel|reset|givepoints|reload
 */
public final class AdminCommand implements CommandExecutor, TabCompleter {

    private final LiemLevelPlugin plugin;

    public AdminCommand(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("liemlevel.admin")) {
            sender.sendMessage(Text.color(plugin.config().message("no-permission")
                    .replace("%prefix%", plugin.config().prefix())));
            return true;
        }
        if (args.length == 0) {
            help(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "setlevel" -> handleSetLevel(sender, args);
            case "reset" -> handleReset(sender, args);
            case "givepoints" -> handleGivePoints(sender, args);
            case "reload" -> {
                plugin.reload();
                sender.sendMessage(Text.color(plugin.config().message("reloaded")
                        .replace("%prefix%", plugin.config().prefix())));
            }
            case "info" -> handleInfo(sender, args);
            case "addxp" -> handleAddXp(sender, args);
            default -> help(sender);
        }
        return true;
    }

    private void handleSetLevel(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Text.color(plugin.config().prefix() + "&c/lladmin setlevel <player> <level>"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Text.color(plugin.config().message("player-not-found")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%player%", args[1])));
            return;
        }
        Integer level = parseInt(sender, args[2]);
        if (level == null) {
            return;
        }
        plugin.levelManager().setLevel(target, level);
        sender.sendMessage(Text.color(plugin.config().message("setlevel-done")
                .replace("%prefix%", plugin.config().prefix())
                .replace("%player%", target.getName())
                .replace("%level%", String.valueOf(level))));
    }

    private void handleReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Text.color(plugin.config().prefix() + "&c/lladmin reset <player>"));
            return;
        }
        Player online = Bukkit.getPlayerExact(args[1]);
        if (online != null) {
            plugin.levelManager().reset(online);
            sender.sendMessage(Text.color(plugin.config().message("reset-done")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%player%", online.getName())
                    .replace("%level%", String.valueOf(plugin.config().startLevel()))));
            return;
        }
        // offline: chi xoa du lieu, khong go duoc modifier (player khong online)
        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(args[1]);
        if (offline == null || offline.getUniqueId() == null) {
            sender.sendMessage(Text.color(plugin.config().message("player-not-found")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%player%", args[1])));
            return;
        }
        plugin.database().delete(offline.getUniqueId()).thenRun(() ->
                sender.sendMessage(Text.color(plugin.config().prefix() + "&aĐã xoá dữ liệu offline của &e" + args[1])));
    }

    private void handleGivePoints(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Text.color(plugin.config().prefix() + "&c/lladmin givepoints <player> <amount>"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Text.color(plugin.config().message("player-not-found")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%player%", args[1])));
            return;
        }
        Integer amount = parseInt(sender, args[2]);
        if (amount == null) {
            return;
        }
        plugin.levelManager().givePoints(target, amount);
        sender.sendMessage(Text.color(plugin.config().message("givepoints-done")
                .replace("%prefix%", plugin.config().prefix())
                .replace("%player%", target.getName())
                .replace("%amount%", String.valueOf(amount))));
    }

    private void handleAddXp(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Text.color(plugin.config().prefix() + "&c/lladmin addxp <player> <amount>"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Text.color(plugin.config().message("player-not-found")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%player%", args[1])));
            return;
        }
        try {
            double amount = Double.parseDouble(args[2]);
            plugin.levelManager().addXp(target, amount);
            sender.sendMessage(Text.color(plugin.config().prefix() + "&aDa cong &e" + (long) amount
                    + " XP &acho &e" + target.getName() + "&a."));
        } catch (NumberFormatException ex) {
            sender.sendMessage(Text.color(plugin.config().message("invalid-number")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%input%", args[2])));
        }
    }

    /** /lladmin info [player] - chan doan toan bo trang thai. */
    private void handleInfo(CommandSender sender, String[] args) {
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            target = null;
        }
        if (target == null) {
            sender.sendMessage(Text.color(plugin.config().prefix() + "&cPlayer khong online."));
            return;
        }

        PlayerData data = plugin.levelManager().data(target);
        if (data == null) {
            sender.sendMessage(Text.color(plugin.config().prefix()
                    + "&cDu lieu &e" + target.getName() + " &cCHUA NAP. Dang tai lai..."));
            plugin.levelManager().ensureLoaded(target);
            return;
        }

        int max = plugin.config().maxLevel();
        double need = plugin.expFormula().requiredFor(data.level());
        double pct = need <= 0 ? 100 : Math.min(100, data.xp() / need * 100);

        sender.sendMessage(Text.color("&#7FE6E6&l=== LiemLevel :: " + target.getName() + " ==="));
        sender.sendMessage(Text.color(" &7Cap: &e" + data.level() + "&7/&f" + (max > 0 ? max : "inf")));
        sender.sendMessage(Text.color(" &7XP: &b" + (long) data.xp() + "&7/&f" + (long) need
                + " &8(" + String.format("%.1f", pct) + "%)"));
        sender.sendMessage(Text.color(" &7Diem: &a" + data.points()));
        sender.sendMessage(Text.color(" &7Bonus da mua: &f"
                + (data.upgrades().isEmpty() ? "chua co" : data.upgrades())));
        sender.sendMessage(Text.color(" &7EcoSkills: "
                + (plugin.ecoHook().available() ? "&ada ket noi" : "&cCHUA ket noi")));
        sender.sendMessage(Text.color(" &7Nguon XP: vanilla="
                + (plugin.config().xpFromVanilla() ? "&abat" : "&ctat")
                + "&7, ecoskills=" + (plugin.config().xpFromEcoSkills() ? "&abat" : "&ctat")));
        sender.sendMessage(Text.color(" &7Thanh XP vanilla: level=&f" + target.getLevel()
                + "&7, exp=&f" + String.format("%.2f", target.getExp())));
    }

    private Integer parseInt(CommandSender sender, String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            sender.sendMessage(Text.color(plugin.config().message("invalid-number")
                    .replace("%prefix%", plugin.config().prefix())
                    .replace("%input%", raw)));
            return null;
        }
    }

    private void help(CommandSender sender) {
        sender.sendMessage(Text.color("&#7FE6E6&lLiemLevel &8» &fQuản trị"));
        sender.sendMessage(Text.color("&8• &e/lladmin setlevel <player> <level>"));
        sender.sendMessage(Text.color("&8• &e/lladmin reset <player>"));
        sender.sendMessage(Text.color("&8• &e/lladmin givepoints <player> <amount>"));
        sender.sendMessage(Text.color("&8• &e/lladmin addxp <player> <amount>"));
        sender.sendMessage(Text.color("&8• &e/lladmin info [player]"));
        sender.sendMessage(Text.color("&8• &e/lladmin reload"));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("liemlevel.admin")) {
            return out;
        }
        if (args.length == 1) {
            for (String sub : List.of("setlevel", "reset", "givepoints", "reload", "info", "addxp")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    out.add(sub);
                }
            }
        } else if (args.length == 2) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("setlevel")) {
            out.add("1");
            out.add("10");
            out.add("50");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("givepoints")) {
            out.add("1");
            out.add("10");
            out.add("100");
        }
        return out;
    }
}
