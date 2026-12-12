package vn.liem.liemlevel.data;

import vn.liem.liemlevel.LiemLevelPlugin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * MySQL backend - chon bang cach doi storage.type: MYSQL trong config.
 */
public final class MySqlDatabase extends SqlDatabase {

    private final String url;
    private final Properties props = new Properties();

    public MySqlDatabase(LiemLevelPlugin plugin) {
        super(plugin, plugin.config().mysqlPoolSize());
        this.url = "jdbc:mysql://" + plugin.config().mysqlHost() + ":" + plugin.config().mysqlPort()
                + "/" + plugin.config().mysqlDatabase()
                + "?useSSL=" + plugin.config().mysqlUseSsl()
                + "&characterEncoding=utf8"
                + "&useUnicode=true"
                + "&serverTimezone=UTC"
                + "&allowPublicKeyRetrieval=true";
        props.setProperty("user", plugin.config().mysqlUser());
        props.setProperty("password", plugin.config().mysqlPassword());
        props.setProperty("connectTimeout", "10000");
        props.setProperty("socketTimeout", "30000");
    }

    @Override
    public void init() throws Exception {
        loadDriver("com.mysql.cj.jdbc.Driver");
        super.init();
    }

    @Override
    protected Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, props);
    }

    @Override
    protected String table() {
        return plugin.config().mysqlTablePrefix() + "players";
    }

    @Override
    protected String createTableSql(String table) {
        return "CREATE TABLE IF NOT EXISTS " + table + " ("
                + "uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
                + "name VARCHAR(16) NOT NULL,"
                + "level INT NOT NULL DEFAULT 0,"
                + "xp DOUBLE NOT NULL DEFAULT 0,"
                + "points INT NOT NULL DEFAULT 0,"
                + "upgrades TEXT NOT NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
    }

    @Override
    protected String upsertSql(String table) {
        return "INSERT INTO " + table + " (uuid, name, level, xp, points, upgrades) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "name = VALUES(name), level = VALUES(level), xp = VALUES(xp), "
                + "points = VALUES(points), upgrades = VALUES(upgrades)";
    }
}
