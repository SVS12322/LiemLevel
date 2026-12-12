package vn.liem.liemlevel.data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Du lieu cua 1 nguoi choi. Khong thread-safe - luon dung tren main thread,
 * rieng phan ghi DB di qua Database (co dong bo noi bo).
 */
public final class PlayerData {

    private final UUID uuid;
    private String name;

    private int level;
    private double xp;
    private int points;

    /** statId -> so bonus da mua */
    private final Map<String, Integer> upgrades = new LinkedHashMap<>();

    private boolean dirty;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void name(String name) {
        if (name != null && !name.equals(this.name)) {
            this.name = name;
            this.dirty = true;
        }
    }

    public int level() {
        return level;
    }

    public void level(int level) {
        if (this.level != level) {
            this.level = level;
            this.dirty = true;
        }
    }

    public double xp() {
        return xp;
    }

    public void xp(double xp) {
        if (this.xp != xp) {
            this.xp = xp;
            this.dirty = true;
        }
    }

    public int points() {
        return points;
    }

    public void points(int points) {
        if (this.points != points) {
            this.points = points;
            this.dirty = true;
        }
    }

    public void addPoints(int amount) {
        points(Math.max(0, points + amount));
    }

    public Map<String, Integer> upgrades() {
        return upgrades;
    }

    public int bonus(String statId) {
        return upgrades.getOrDefault(statId.toLowerCase(), 0);
    }

    public void bonus(String statId, int amount) {
        String key = statId.toLowerCase();
        if (amount <= 0) {
            upgrades.remove(key);
        } else {
            upgrades.put(key, amount);
        }
        dirty = true;
    }

    public int totalSpentPoints(java.util.function.ToIntFunction<String> costLookup) {
        int total = 0;
        for (Map.Entry<String, Integer> e : upgrades.entrySet()) {
            total += e.getValue() * costLookup.applyAsInt(e.getKey());
        }
        return total;
    }

    public boolean dirty() {
        return dirty;
    }

    public void clean() {
        dirty = false;
    }

    /** Xoa sach level/xp/points/upgrades (dung cho /lladmin reset). */
    public void wipe(int startLevel) {
        level(startLevel);
        xp(0);
        points(0);
        upgrades.clear();
        dirty = true;
    }
}
