package vn.liem.liemlevel.data;

import vn.liem.liemlevel.LiemLevelPlugin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * Cai dat chung cho moi backend SQL (SQLite / MySQL).
 *
 * <p>Khong dung thu vien pool ngoai: giu mot hang doi connection don gian
 * (ConcurrentLinkedQueue) voi gioi han mem. SQLite dat max = 1 (chi 1 writer),
 * MySQL dat theo config pool-size.</p>
 */
public abstract class SqlDatabase implements Database {

    protected final LiemLevelPlugin plugin;
    private final ExecutorService executor;
    private final ConcurrentLinkedQueue<Connection> idle = new ConcurrentLinkedQueue<>();
    private final AtomicInteger total = new AtomicInteger(0);
    private final int maxConnections;
    private volatile boolean closed;

    protected SqlDatabase(LiemLevelPlugin plugin, int maxConnections) {
        this.plugin = plugin;
        this.maxConnections = Math.max(1, maxConnections);
        this.executor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "LiemLevel-IO");
            t.setDaemon(true);
            return t;
        });
    }

    /** Mo mot connection moi toi database. */
    protected abstract Connection openConnection() throws SQLException;

    protected abstract String createTableSql(String table);

    protected abstract String upsertSql(String table);

    protected String table() {
        return "liemlevel_players";
    }

    @Override
    public void init() throws Exception {
        Connection conn = null;
        try {
            conn = borrow();
            try (PreparedStatement ps = conn.prepareStatement(createTableSql(table()))) {
                ps.executeUpdate();
            }
        } finally {
            giveBack(conn);
        }
    }

    @Override
    public void close() {
        closed = true;
        executor.shutdownNow();
        Connection c;
        while ((c = idle.poll()) != null) {
            try {
                c.close();
            } catch (SQLException ignored) {
            }
        }
    }

    /** Lay 1 connection tu pool (tao moi neu can). */
    private Connection borrow() throws SQLException {
        Connection c = idle.poll();
        if (c != null) {
            try {
                if (!c.isClosed() && c.isValid(2)) {
                    return c;
                }
                c.close();
                total.decrementAndGet();
            } catch (SQLException ignored) {
                total.decrementAndGet();
            }
        }
        if (total.get() < maxConnections) {
            total.incrementAndGet();
            return openConnection();
        }
        // da dat gioi han ma khong con idle -> tao tam (truong hop hiem)
        return openConnection();
    }

    /** Tra connection ve pool. */
    private void giveBack(Connection c) {
        if (c == null) {
            return;
        }
        try {
            if (closed || c.isClosed()) {
                c.close();
                return;
            }
            idle.offer(c);
        } catch (SQLException ignored) {
        }
    }

    @Override
    public CompletableFuture<PlayerData> load(UUID uuid, String name) {
        return CompletableFuture.supplyAsync(() -> {
            Connection conn = null;
            try {
                conn = borrow();
                String select = "SELECT name, level, xp, points, upgrades FROM " + table() + " WHERE uuid = ?";
                try (PreparedStatement ps = conn.prepareStatement(select)) {
                    ps.setString(1, uuid.toString());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            PlayerData data = new PlayerData(uuid, rs.getString("name"));
                            data.level(rs.getInt("level"));
                            data.xp(rs.getDouble("xp"));
                            data.points(rs.getInt("points"));
                            parseUpgrades(rs.getString("upgrades"), data);
                            data.clean();
                            if (name != null) {
                                data.name(name);
                            }
                            return data;
                        }
                    }
                }

                PlayerData fresh = new PlayerData(uuid, name == null ? "unknown" : name);
                fresh.level(plugin.config().startLevel());
                fresh.clean();
                // Ghi ban ghi moi NGAY TRONG connection nay (khong submit task khac
                // roi join -> tranh deadlock khi pool day).
                try (PreparedStatement ps = conn.prepareStatement(upsertSql(table()))) {
                    ps.setString(1, uuid.toString());
                    ps.setString(2, fresh.name());
                    ps.setInt(3, fresh.level());
                    ps.setDouble(4, fresh.xp());
                    ps.setInt(5, fresh.points());
                    ps.setString(6, "");
                    ps.executeUpdate();
                }
                return fresh;
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.SEVERE, "Loi tai du lieu cho " + uuid, ex);
                PlayerData fallback = new PlayerData(uuid, name == null ? "unknown" : name);
                fallback.level(plugin.config().startLevel());
                return fallback;
            } finally {
                giveBack(conn);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> save(PlayerData data) {
        final String snapshot = serializeUpgrades(data);
        final String name = data.name();
        final int level = data.level();
        final double xp = data.xp();
        final int points = data.points();

        return CompletableFuture.runAsync(() -> {
            Connection conn = null;
            try {
                conn = borrow();
                try (PreparedStatement ps = conn.prepareStatement(upsertSql(table()))) {
                    ps.setString(1, data.uuid().toString());
                    ps.setString(2, name == null ? "unknown" : name);
                    ps.setInt(3, level);
                    ps.setDouble(4, xp);
                    ps.setInt(5, points);
                    ps.setString(6, snapshot);
                    ps.executeUpdate();
                }
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.SEVERE, "Loi luu du lieu cho " + data.uuid(), ex);
            } finally {
                giveBack(conn);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> delete(UUID uuid) {
        return CompletableFuture.runAsync(() -> {
            Connection conn = null;
            try {
                conn = borrow();
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table() + " WHERE uuid = ?")) {
                    ps.setString(1, uuid.toString());
                    ps.executeUpdate();
                }
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.SEVERE, "Loi xoa du lieu " + uuid, ex);
            } finally {
                giveBack(conn);
            }
        }, executor);
    }

    private static void parseUpgrades(String raw, PlayerData data) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        for (String pair : raw.split(";")) {
            int idx = pair.indexOf(':');
            if (idx <= 0) {
                continue;
            }
            String key = pair.substring(0, idx).trim().toLowerCase();
            try {
                int value = Integer.parseInt(pair.substring(idx + 1).trim());
                if (value > 0) {
                    data.upgrades().put(key, value);
                }
            } catch (NumberFormatException ignored) {
                // bo qua dong hong
            }
        }
    }

    private static String serializeUpgrades(PlayerData data) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Integer> e : data.upgrades().entrySet()) {
            Integer v = e.getValue();
            if (v == null || v <= 0) {
                continue;
            }
            if (!first) {
                sb.append(';');
            }
            sb.append(e.getKey().toLowerCase()).append(':').append(v);
            first = false;
        }
        return sb.toString();
    }

    protected static void loadDriver(String className) {
        try {
            Class.forName(className);
        } catch (ClassNotFoundException ignored) {
            // driver khong co -> loi se hien khi openConnection
        }
    }

    protected static Connection direct(String url, java.util.Properties props) throws SQLException {
        return DriverManager.getConnection(url, props);
    }
}
