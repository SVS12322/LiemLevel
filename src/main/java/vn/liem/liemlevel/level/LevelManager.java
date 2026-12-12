package vn.liem.liemlevel.level;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.config.StatDefinition;
import vn.liem.liemlevel.data.PlayerData;
import vn.liem.liemlevel.util.Text;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trai tim cua plugin: giu du lieu trong RAM, cong XP, len cap, ve thanh XP,
 * va dong bo bonus modifier sang EcoSkills.
 *
 * <p>Chong mat XP khi join: neu XP den truoc khi du lieu nap xong, XP duoc
 * dem vao {@link #pendingXp} va ap dung ngay khi load xong. Khong bao gio
 * mat XP vi race condition.</p>
 */
public final class LevelManager {

    private final LiemLevelPlugin plugin;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Double> pendingXp = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<PlayerData>> loading = new ConcurrentHashMap<>();

    public LevelManager(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    public PlayerData data(UUID uuid) {
        return cache.get(uuid);
    }

    public PlayerData data(Player player) {
        return cache.get(player.getUniqueId());
    }

    public Collection<PlayerData> allData() {
        return cache.values();
    }

    /**
     * Dam bao du lieu da nap. Goi nhieu lan cho cung player chi tai 1 lan.
     */
    public CompletableFuture<PlayerData> ensureLoaded(Player player) {
        UUID id = player.getUniqueId();
        PlayerData cached = cache.get(id);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }
        return loading.computeIfAbsent(id, key -> plugin.database().load(id, player.getName()).thenApply(data -> {
            cache.put(id, data);
            loading.remove(key);
            if (plugin.config().debugLogDataLoad()) {
                plugin.getLogger().info("Loaded " + data.name() + ": lv=" + data.level()
                        + " xp=" + (long) data.xp() + " points=" + data.points()
                        + " upgrades=" + data.upgrades());
            }
            applyPendingXp(player, data);
            runSync(() -> {
                if (player.isOnline()) {
                    reapplyAll(player, data);
                    render(player, data);
                }
            });
            return data;
        }));
    }

    /** Nap du lieu khi join. */
    public void handleJoin(Player player) {
        ensureLoaded(player);
    }

    /** Luu + don cache khi quit. */
    public void handleQuit(Player player) {
        UUID id = player.getUniqueId();
        PlayerData data = cache.remove(id);
        loading.remove(id);
        pendingXp.remove(id);
        if (data != null) {
            plugin.database().save(data);
        }
    }

    /** Luu tat ca (dung khi disable). */
    public void saveAll() {
        for (PlayerData data : cache.values()) {
            plugin.database().save(data);
        }
    }

    /**
     * Cong XP tho vao he thong. Goi tu ExpListener hoac lenh admin.
     */
    public void addExp(Player player, double amount) {
        if (amount <= 0) {
            return;
        }
        PlayerData data = data(player);
        if (data == null) {
            // Du lieu chua nap xong -> dem lai, ap dung khi load xong
            pendingXp.merge(player.getUniqueId(), amount, Double::sum);
            ensureLoaded(player);
            return;
        }
        applyExp(player, data, amount);
    }

    private void applyPendingXp(Player player, PlayerData data) {
        Double buffered = pendingXp.remove(player.getUniqueId());
        if (buffered != null && buffered > 0) {
            applyExp(player, data, buffered);
        }
    }

    private void applyExp(Player player, PlayerData data, double amount) {
        if (plugin.config().debugLogExpGain()) {
            plugin.getLogger().info("XP +" + (long) amount + " -> " + player.getName()
                    + " (before: lv=" + data.level() + " xp=" + (long) data.xp() + ")");
        }
        int maxLevel = plugin.config().maxLevel();
        if (maxLevel > 0 && data.level() >= maxLevel) {
            data.xp(0);
            render(player, data);
            return;
        }

        ExpFormula formula = plugin.expFormula();
        data.xp(data.xp() + amount);

        boolean leveled = false;
        while (!formula.atMaxLevel(data.level())) {
            double need = formula.requiredFor(data.level());
            if (need <= 0 || data.xp() < need) {
                break;
            }
            data.xp(data.xp() - need);
            data.level(data.level() + 1);
            int points = plugin.config().pointsPerLevel();
            data.addPoints(points);
            leveled = true;
            announceLevelUp(player, data, points);
        }

        if (formula.atMaxLevel(data.level())) {
            data.xp(0);
        }

        if (leveled) {
            plugin.database().save(data);
        }
        render(player, data);
    }

    private void announceLevelUp(Player player, PlayerData data, int points) {
        String prefix = plugin.config().prefix();
        String msg = plugin.config().message("level-up")
                .replace("%prefix%", prefix)
                .replace("%level%", String.valueOf(data.level()))
                .replace("%points%", String.valueOf(points));
        player.sendMessage(Text.color(msg));

        String soundName = plugin.config().levelUpSound();
        if (soundName != null && !soundName.isBlank()) {
            try {
                Sound sound = Sound.valueOf(soundName.trim().toUpperCase());
                player.playSound(player.getLocation(), sound, 0.8f, 1.0f);
            } catch (IllegalArgumentException ignored) {
                // ten am thanh sai -> bo qua
            }
        }
    }

    /**
     * Ve thanh XP vanilla theo tien do LiemLevel.
     * Chi set khi lech de tranh day packet lien tuc.
     */
    public void render(Player player, PlayerData data) {
        if (!plugin.config().useXpBar() || data == null || !player.isOnline()) {
            return;
        }
        int maxLevel = plugin.config().maxLevel();
        double need = plugin.expFormula().requiredFor(data.level());
        double progress = (maxLevel > 0 && data.level() >= maxLevel)
                ? 1.0
                : (need <= 0 ? 0 : Math.min(1.0, Math.max(0.0, data.xp() / need)));

        if (player.getLevel() != data.level()) {
            player.setLevel(data.level());
        }
        float target = (float) progress;
        if (Math.abs(player.getExp() - target) > 0.001f) {
            player.setExp(target);
        }
    }

    /** Ve lai thanh XP cho tat ca (task dinh ky). */
    public void renderAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = data(player);
            if (data != null) {
                render(player, data);
            }
        }
    }

    /** Ap lai toan bo bonus modifier tu du lieu (dung khi join / reload). */
    public void reapplyAll(Player player, PlayerData data) {
        if (!plugin.ecoHook().available()) {
            return;
        }
        for (Map.Entry<String, Integer> entry : data.upgrades().entrySet()) {
            StatDefinition def = plugin.config().stat(entry.getKey());
            if (def == null) {
                continue;
            }
            plugin.ecoHook().apply(player, def.id(), entry.getValue());
        }
    }

    /** Mua 1 chi so. Tra ve ket qua de GUI bao nguoi choi. */
    public PurchaseResult purchase(Player player, StatDefinition def, int multiplier) {
        PlayerData data = data(player);
        if (data == null) {
            ensureLoaded(player);
            return new PurchaseResult(Result.LOADING, 0, 0);
        }
        if (!plugin.ecoHook().available()) {
            return new PurchaseResult(Result.NO_HOOK, 0, 0);
        }
        if (!plugin.ecoHook().hasStat(def.id())) {
            return new PurchaseResult(Result.UNKNOWN_STAT, 0, 0);
        }

        int current = data.bonus(def.id());
        if (def.isMaxed(current)) {
            return new PurchaseResult(Result.MAXED, 0, 0);
        }

        int wantAmount = def.amountPerPurchase() * Math.max(1, multiplier);
        int clamped = def.clampAmount(current, wantAmount);
        if (clamped <= 0) {
            return new PurchaseResult(Result.MAXED, 0, 0);
        }

        int units = Math.max(1, clamped / def.amountPerPurchase());
        int cost = def.cost() * units;

        if (data.points() < cost) {
            return new PurchaseResult(Result.NOT_ENOUGH_POINTS, cost, data.points());
        }

        data.points(data.points() - cost);
        data.bonus(def.id(), current + clamped);

        int total = data.bonus(def.id());
        plugin.ecoHook().apply(player, def.id(), total);
        plugin.database().save(data);

        return new PurchaseResult(Result.SUCCESS, cost, clamped);
    }

    /** Reset hoan toan: go modifier, xoa diem, dua ve level start. */
    public void reset(Player player) {
        PlayerData data = data(player);
        if (data == null) {
            ensureLoaded(player);
            return;
        }
        Set<String> toRemove = new LinkedHashSet<>(plugin.config().stats().keySet());
        toRemove.addAll(data.upgrades().keySet());
        plugin.ecoHook().removeAll(player, toRemove);
        data.wipe(plugin.config().startLevel());
        plugin.database().save(data);
        render(player, data);
    }

    /** Doi cap truc tiep (admin). */
    public void setLevel(Player player, int level) {
        PlayerData data = data(player);
        if (data == null) {
            ensureLoaded(player);
            return;
        }
        int max = plugin.config().maxLevel();
        int target = Math.max(plugin.config().startLevel(), max > 0 ? Math.min(level, max) : level);
        data.level(target);
        data.xp(0);
        plugin.database().save(data);
        render(player, data);
    }

    public void givePoints(Player player, int amount) {
        PlayerData data = data(player);
        if (data == null) {
            // Chua load xong -> doi load roi moi cong
            ensureLoaded(player).thenAccept(loaded -> {
                loaded.addPoints(amount);
                plugin.database().save(loaded);
                runSync(() -> {
                    if (player.isOnline()) {
                        render(player, loaded);
                    }
                });
            });
            return;
        }
        data.addPoints(amount);
        plugin.database().save(data);
        render(player, data);
    }

    public void addXp(Player player, double amount) {
        ensureLoaded(player).thenAccept(data -> runSync(() -> applyExp(player, data, amount)));
    }

    // ---------- helpers ----------

    private void runSync(Runnable action) {
        if (Bukkit.isPrimaryThread()) {
            action.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, action);
        }
    }

    public enum Result {
        SUCCESS, NOT_ENOUGH_POINTS, MAXED, UNKNOWN_STAT, NO_HOOK, NO_DATA, LOADING
    }

    public record PurchaseResult(Result result, int cost, int value) {
    }
}
