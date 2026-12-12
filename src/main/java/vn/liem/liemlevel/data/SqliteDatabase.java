package vn.liem.liemlevel.data;

import vn.liem.liemlevel.LiemLevelPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * SQLite backend - mac dinh. Khong can thu vien pool ngoai;
 * SQLite chi ho tro 1 writer nen pool = 1 la du.
 */
public final class SqliteDatabase extends SqlDatabase {

    private final File file;

    public SqliteDatabase(LiemLevelPlugin plugin) {
        super(plugin, 1);
        this.file = new File(plugin.getDataFolder(), plugin.config().sqliteFile());
    }

    @Override
    public void init() throws Exception {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            plugin.getLogger().warning("Khong tao duoc thu muc du lieu: " + parent);
        }
        loadDriver("org.sqlite.JDBC");
        super.init();
    }

    @Override
    protected Connection openConnection() throws SQLException {
        Properties props = new Properties();
        // WAL cho phep doc/ghi song song, busy_timeout tranh lock loi
        props.setProperty("journal_mode", "WAL");
        props.setProperty("busy_timeout", "5000");
        props.setProperty("foreign_keys", "true");
        return DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath(), props);
    }

    @Override
    protected String createTableSql(String table) {
        return "CREATE TABLE IF NOT EXISTS " + table + " ("
                + "uuid TEXT PRIMARY KEY,"
                + "name TEXT NOT NULL,"
                + "level INTEGER NOT NULL DEFAULT 0,"
                + "xp REAL NOT NULL DEFAULT 0,"
                + "points INTEGER NOT NULL DEFAULT 0,"
                + "upgrades TEXT NOT NULL DEFAULT ''"
                + ")";
    }

    @Override
    protected String upsertSql(String table) {
        return "INSERT INTO " + table + " (uuid, name, level, xp, points, upgrades) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(uuid) DO UPDATE SET "
                + "name = excluded.name, level = excluded.level, xp = excluded.xp, "
                + "points = excluded.points, upgrades = excluded.upgrades";
    }
}
