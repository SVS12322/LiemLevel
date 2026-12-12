package vn.liem.liemlevel;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import vn.liem.liemlevel.command.AdminCommand;
import vn.liem.liemlevel.command.PlayerCommand;
import vn.liem.liemlevel.config.PluginConfig;
import vn.liem.liemlevel.data.Database;
import vn.liem.liemlevel.data.MySqlDatabase;
import vn.liem.liemlevel.data.SqliteDatabase;
import vn.liem.liemlevel.hook.EcoSkillsHook;
import vn.liem.liemlevel.level.ExpFormula;
import vn.liem.liemlevel.level.LevelManager;
import vn.liem.liemlevel.listener.ExpListener;
import vn.liem.liemlevel.listener.PlayerConnectionListener;
import vn.liem.liemlevel.listener.XpGuardListener;
import vn.liem.liemlevel.placeholder.LiemLevelExpansion;

/**
 * Diem vao plugin. Khoi tao config, database, eco hook, level manager,
 * listener, command va task ve thanh XP dinh ky.
 */
public final class LiemLevelPlugin extends JavaPlugin {

    private PluginConfig config;
    private Database database;
    private EcoSkillsHook ecoHook;
    private LevelManager levelManager;
    private ExpFormula expFormula;
    private int renderTaskId = -1;

    private vn.liem.liemlevel.gui.UpgradeGui.Manager guiManager;

    @Override
    public void onEnable() {
        this.config = new PluginConfig(this);
        this.config.load();

        // Database
        try {
            this.database = switch (config.storageType()) {
                case MYSQL -> new MySqlDatabase(this);
                case SQLITE -> new SqliteDatabase(this);
            };
            this.database.init();
        } catch (Exception ex) {
            getLogger().severe("Khong khoi tao duoc database: " + ex.getMessage());
            ex.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // EcoSkills
        this.ecoHook = new EcoSkillsHook(this);
        if (!this.ecoHook.init()) {
            getLogger().warning("Khong tim thay EcoSkills - plugin chay o che do khong bonus.");
        }

        // Level manager
        this.expFormula = new ExpFormula(config);
        this.levelManager = new LevelManager(this);

        // Listeners
        Bukkit.getPluginManager().registerEvents(new PlayerConnectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ExpListener(this), this);
        Bukkit.getPluginManager().registerEvents(new XpGuardListener(this), this);
        Bukkit.getPluginManager().registerEvents(new vn.liem.liemlevel.listener.LevelGuardListener(this), this);
        if (Bukkit.getPluginManager().getPlugin("EcoSkills") != null) {
            Bukkit.getPluginManager().registerEvents(new vn.liem.liemlevel.listener.EcoSkillsXpBridge(this), this);
        }
        this.guiManager = new vn.liem.liemlevel.gui.UpgradeGui.Manager(this);
        Bukkit.getPluginManager().registerEvents(this.guiManager, this);

        // Commands
        register("liemlevel", new PlayerCommand(this));
        register("lladmin", new AdminCommand(this));

        // PlaceholderAPI
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new LiemLevelExpansion(this).register();
            getLogger().info("Da dang ky PlaceholderAPI expansion.");
        }

        // Task ve thanh XP + luu dinh ky
        startRenderTask();
        startAutosaveTask();

        // Nap lai cho player da online (khi /reload plugin)
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            levelManager.handleJoin(player);
        }

        getLogger().info("LiemLevel da bat. Storage=" + config.storageType()
                + ", stats=" + config.stats().size()
                + ", formula=" + config.formula());
    }

    @Override
    public void onDisable() {
        if (renderTaskId != -1) {
            getServer().getScheduler().cancelTask(renderTaskId);
        }
        if (levelManager != null) {
            levelManager.saveAll();
        }
        if (database != null) {
            database.close();
        }
        getLogger().info("LiemLevel da tat.");
    }

    /** Goi boi /lladmin reload. */
    public void reload() {
        config.load();
        expFormula = new ExpFormula(config);
    }

    private void register(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) {
            getLogger().warning("Khong tim thay command trong plugin.yml: " + name);
            return;
        }
        cmd.setExecutor(executor);
        if (executor instanceof org.bukkit.command.TabCompleter tabCompleter) {
            cmd.setTabCompleter(tabCompleter);
        }
    }

    private void startRenderTask() {
        int interval = config.renderIntervalTicks();
        renderTaskId = getServer().getScheduler().scheduleSyncRepeatingTask(this,
                () -> levelManager.renderAll(), interval, interval);
    }

    private void startAutosaveTask() {
        // luu moi 5 phut (6000 tick)
        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            for (var data : levelManager.allData()) {
                if (data.dirty()) {
                    database.save(data);
                    data.clean();
                }
            }
        }, 6000L, 6000L);
    }

    public PluginConfig config() {
        return config;
    }

    public Database database() {
        return database;
    }

    public EcoSkillsHook ecoHook() {
        return ecoHook;
    }

    public LevelManager levelManager() {
        return levelManager;
    }

    public ExpFormula expFormula() {
        return expFormula;
    }

    public vn.liem.liemlevel.gui.UpgradeGui.Manager guiManager() {
        return guiManager;
    }
}
