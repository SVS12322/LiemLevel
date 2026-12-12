package vn.liem.liemlevel.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Doc config.yml thanh object. Goi reload() khi /lladmin reload.
 */
public final class PluginConfig {

    public enum Formula {QUADRATIC, EXPONENTIAL, LINEAR}

    public enum StorageType {SQLITE, MYSQL}

    private final JavaPlugin plugin;

    private String prefix = "";
    private Formula formula = Formula.QUADRATIC;
    private double base = 100.0;
    private double factor = 45.0;
    private double exponent = 2.0;
    private int maxLevel = 200;
    private int startLevel = 0;
    private int pointsPerLevel = 1;

    private boolean useXpBar = true;
    private boolean blockXpSpend = true;
    private boolean blockAnvil = false;
    private int renderIntervalTicks = 2;
    private String levelUpSound = "ENTITY_PLAYER_LEVELUP";

    private final Map<String, StatDefinition> stats = new LinkedHashMap<>();

    private String guiTitle = "";
    private int guiRows = 6;
    private List<Integer> statSlots = List.of();
    private int infoSlot = 4;
    private int closeSlot = 49;
    private String infoIcon = "NETHER_STAR";
    private String closeIcon = "BARRIER";
    private List<String> statLore = new ArrayList<>();
    private List<String> infoLore = new ArrayList<>();
    private int pointsPerBulk = 5;

    private StorageType storageType = StorageType.SQLITE;
    private String sqliteFile = "data.db";
    private String mysqlHost = "127.0.0.1";
    private int mysqlPort = 3306;
    private String mysqlDatabase = "liemlevel";
    private String mysqlUser = "root";
    private String mysqlPassword = "";
    private String mysqlTablePrefix = "liemlevel_";
    private boolean mysqlUseSsl = false;
    private int mysqlPoolSize = 6;

    private final Map<String, String> messages = new LinkedHashMap<>();

    private boolean debugLogDataLoad = true;
    private boolean debugLogExpGain = false;

    private boolean xpFromVanilla = true;
    private boolean xpFromEcoSkills = true;
    private double ecoSkillXpRatio = 1.0;
    private final java.util.Set<String> ecoSkillIds = new java.util.LinkedHashSet<>();

    public PluginConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        prefix = cfg.getString("prefix", "");

        ConfigurationSection leveling = cfg.getConfigurationSection("leveling");
        if (leveling != null) {
            formula = parseEnum(Formula.class, leveling.getString("formula", "quadratic"), Formula.QUADRATIC);
            base = leveling.getDouble("base", 100.0);
            factor = leveling.getDouble("factor", 45.0);
            exponent = leveling.getDouble("exponent", 2.0);
            maxLevel = leveling.getInt("max-level", 200);
            startLevel = leveling.getInt("start-level", 0);
            pointsPerLevel = Math.max(0, leveling.getInt("points-per-level", 1));

            ecoSkillIds.clear();
            xpFromVanilla = true;
            xpFromEcoSkills = true;
            ecoSkillXpRatio = 1.0;
            ConfigurationSection sources = leveling.getConfigurationSection("xp-sources");
            if (sources != null) {
                xpFromVanilla = sources.getBoolean("vanilla", true);
                xpFromEcoSkills = sources.getBoolean("ecoskills", true);
                ecoSkillXpRatio = sources.getDouble("ratio", 1.0);
                for (String s : sources.getStringList("skills")) {
                    if (!s.isBlank()) {
                        ecoSkillIds.add(s.trim().toLowerCase());
                    }
                }
            }
        }

        ConfigurationSection xp = cfg.getConfigurationSection("vanilla-xp");
        if (xp != null) {
            useXpBar = xp.getBoolean("use-xp-bar", true);
            blockXpSpend = xp.getBoolean("block-xp-spend", true);
            blockAnvil = xp.getBoolean("block-anvil", false);
            renderIntervalTicks = Math.max(1, xp.getInt("render-interval-ticks", 2));
            levelUpSound = xp.getString("level-up-sound", "ENTITY_PLAYER_LEVELUP");
        }

        stats.clear();
        ConfigurationSection statsSection = cfg.getConfigurationSection("stats");
        if (statsSection != null) {
            for (String id : statsSection.getKeys(false)) {
                ConfigurationSection s = statsSection.getConfigurationSection(id);
                if (s == null) {
                    continue;
                }
                String display = s.getString("display-name", id);
                List<String> lore = s.getStringList("lore");
                stats.put(id.toLowerCase(), new StatDefinition(
                        id.toLowerCase(),
                        Math.max(1, s.getInt("cost", 1)),
                        s.getInt("max", 0),
                        Math.max(1, s.getInt("amount-per-purchase", 1)),
                        s.getString("icon", "PAPER"),
                        display,
                        lore
                ));
            }
        }

        ConfigurationSection gui = cfg.getConfigurationSection("gui");
        if (gui != null) {
            guiTitle = gui.getString("title", "");
            guiRows = Math.min(6, Math.max(1, gui.getInt("rows", 6)));
            statSlots = new ArrayList<>(gui.getIntegerList("stat-slots"));
            infoSlot = gui.getInt("info-slot", 4);
            closeSlot = gui.getInt("close-slot", (guiRows * 9) - 5);
            infoIcon = gui.getString("info-icon", "NETHER_STAR");
            closeIcon = gui.getString("close-icon", "BARRIER");
            statLore = new ArrayList<>(gui.getStringList("stat-lore"));
            infoLore = new ArrayList<>(gui.getStringList("info-lore"));
            pointsPerBulk = Math.max(2, gui.getInt("points-per-bulk", 5));
        }

        ConfigurationSection storage = cfg.getConfigurationSection("storage");
        if (storage != null) {
            storageType = parseEnum(StorageType.class, storage.getString("type", "SQLITE"), StorageType.SQLITE);
            ConfigurationSection sqlite = storage.getConfigurationSection("sqlite");
            if (sqlite != null) {
                sqliteFile = sqlite.getString("file", "data.db");
            }
            ConfigurationSection mysql = storage.getConfigurationSection("mysql");
            if (mysql != null) {
                mysqlHost = mysql.getString("host", "127.0.0.1");
                mysqlPort = mysql.getInt("port", 3306);
                mysqlDatabase = mysql.getString("database", "liemlevel");
                mysqlUser = mysql.getString("username", "root");
                mysqlPassword = mysql.getString("password", "");
                mysqlTablePrefix = mysql.getString("table-prefix", "liemlevel_");
                mysqlUseSsl = mysql.getBoolean("use-ssl", false);
                mysqlPoolSize = Math.max(2, mysql.getInt("pool-size", 6));
            }
        }

        messages.clear();
        ConfigurationSection msg = cfg.getConfigurationSection("messages");
        if (msg != null) {
            for (String key : msg.getKeys(false)) {
                messages.put(key, msg.getString(key, ""));
            }
        }

        ConfigurationSection debug = cfg.getConfigurationSection("debug");
        if (debug != null) {
            debugLogDataLoad = debug.getBoolean("log-data-load", true);
            debugLogExpGain = debug.getBoolean("log-exp-gain", false);
        } else {
            debugLogDataLoad = true;
            debugLogExpGain = false;
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public String message(String key) {
        return messages.getOrDefault(key, "");
    }

    public String prefix() {
        return prefix;
    }

    public Formula formula() {
        return formula;
    }

    public double base() {
        return base;
    }

    public double factor() {
        return factor;
    }

    public double exponent() {
        return exponent;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int startLevel() {
        return startLevel;
    }

    public int pointsPerLevel() {
        return pointsPerLevel;
    }

    public boolean useXpBar() {
        return useXpBar;
    }

    public boolean blockXpSpend() {
        return blockXpSpend;
    }

    public boolean blockAnvil() {
        return blockAnvil;
    }

    public int renderIntervalTicks() {
        return renderIntervalTicks;
    }

    public String levelUpSound() {
        return levelUpSound;
    }

    public Map<String, StatDefinition> stats() {
        return stats;
    }

    public StatDefinition stat(String id) {
        return stats.get(id.toLowerCase());
    }

    public String guiTitle() {
        return guiTitle;
    }

    public int guiRows() {
        return guiRows;
    }

    public List<Integer> statSlots() {
        return statSlots;
    }

    public int infoSlot() {
        return infoSlot;
    }

    public int closeSlot() {
        return closeSlot;
    }

    public String infoIcon() {
        return infoIcon;
    }

    public String closeIcon() {
        return closeIcon;
    }

    public List<String> statLore() {
        return statLore;
    }

    public List<String> infoLore() {
        return infoLore;
    }

    public int pointsPerBulk() {
        return pointsPerBulk;
    }

    public StorageType storageType() {
        return storageType;
    }

    public String sqliteFile() {
        return sqliteFile;
    }

    public String mysqlHost() {
        return mysqlHost;
    }

    public int mysqlPort() {
        return mysqlPort;
    }

    public String mysqlDatabase() {
        return mysqlDatabase;
    }

    public String mysqlUser() {
        return mysqlUser;
    }

    public String mysqlPassword() {
        return mysqlPassword;
    }

    public String mysqlTablePrefix() {
        return mysqlTablePrefix;
    }

    public boolean mysqlUseSsl() {
        return mysqlUseSsl;
    }

    public int mysqlPoolSize() {
        return mysqlPoolSize;
    }

    public boolean xpFromVanilla() {
        return xpFromVanilla;
    }

    public boolean xpFromEcoSkills() {
        return xpFromEcoSkills;
    }

    public boolean isSkillSourceEnabled(String skillId) {
        if (!xpFromEcoSkills || skillId == null || skillId.isBlank()) {
            return false;
        }
        return ecoSkillIds.isEmpty() || ecoSkillIds.contains(skillId.toLowerCase());
    }

    public double skillXpRatio(String skillId) {
        return ecoSkillXpRatio;
    }

    public boolean debugLogDataLoad() {
        return debugLogDataLoad;
    }

    public boolean debugLogExpGain() {
        return debugLogExpGain;
    }
}
