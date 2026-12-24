package dev.prismstudio.prismjail.storage;

import dev.prismstudio.prismjail.CoreAccess;

import dev.prismstudio.prismjail.PrismJail;
import dev.prismstudio.prismjail.jail.JailEntry;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SqlJailStorage implements JailStorage {
    private final PrismJail plugin;
    private Connection connection;

    public SqlJailStorage(PrismJail plugin) {
        this.plugin = plugin;
    }

    @Override
    public void open() {
        try {
            if (connection != null && !connection.isClosed()) return;
            connection = DriverManager.getConnection(url(), username(), password());
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS prism_jails (" +
                        "uuid VARCHAR(36) PRIMARY KEY," +
                        "name VARCHAR(32) NOT NULL," +
                        "reason TEXT NOT NULL," +
                        "jailed_by VARCHAR(32) NOT NULL," +
                        "jailed_at BIGINT NOT NULL," +
                        "expires_at BIGINT NOT NULL" +
                        ")");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open PrismJail storage: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        try {
            if (connection != null) connection.close();
        } catch (SQLException ignored) {
        }
    }

    @Override
    public void save(JailEntry entry) {
        open();
        String sql = isMysql()
                ? "REPLACE INTO prism_jails(uuid,name,reason,jailed_by,jailed_at,expires_at) VALUES(?,?,?,?,?,?)"
                : "INSERT OR REPLACE INTO prism_jails(uuid,name,reason,jailed_by,jailed_at,expires_at) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entry.uuid().toString());
            statement.setString(2, entry.name());
            statement.setString(3, entry.reason());
            statement.setString(4, entry.jailedBy());
            statement.setLong(5, entry.jailedAt());
            statement.setLong(6, entry.expiresAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Could not save jail: " + e.getMessage());
        }
    }

    @Override
    public void delete(UUID uuid) {
        open();
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM prism_jails WHERE uuid=?")) {
            statement.setString(1, uuid.toString());
            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Could not delete jail: " + e.getMessage());
        }
    }

    @Override
    public JailEntry get(UUID uuid) {
        open();
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM prism_jails WHERE uuid=?")) {
            statement.setString(1, uuid.toString());
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Could not load jail: " + e.getMessage());
            return null;
        }
    }

    @Override
    public JailEntry getByName(String name) {
        open();
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM prism_jails WHERE LOWER(name)=LOWER(?)")) {
            statement.setString(1, name);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Could not load jail by name: " + e.getMessage());
            return null;
        }
    }

    @Override
    public List<JailEntry> all() {
        open();
        List<JailEntry> entries = new ArrayList<JailEntry>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM prism_jails ORDER BY expires_at ASC");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) entries.add(read(rs));
        } catch (SQLException e) {
            plugin.getLogger().warning("Could not load jails: " + e.getMessage());
        }
        return entries;
    }

    private JailEntry read(ResultSet rs) throws SQLException {
        return new JailEntry(
                UUID.fromString(rs.getString("uuid")),
                rs.getString("name"),
                rs.getString("reason"),
                rs.getString("jailed_by"),
                rs.getLong("jailed_at"),
                rs.getLong("expires_at")
        );
    }

    private String url() {
        if (isMysql()) {
            String base = "jdbc:mysql://" + CoreAccess.configs(plugin).main().getString("storage.mysql.host", "localhost") +
                    ":" + CoreAccess.configs(plugin).main().getInt("storage.mysql.port", 3306) +
                    "/" + CoreAccess.configs(plugin).main().getString("storage.mysql.database", "minecraft");
            return base + "?useSSL=" + CoreAccess.configs(plugin).main().getBoolean("storage.mysql.use-ssl", false) +
                    "&autoReconnect=true&useUnicode=true&characterEncoding=utf8";
        }
        File file = new File(plugin.getDataFolder(), CoreAccess.configs(plugin).main().getString("storage.sqlite.file", "jails.db"));
        return "jdbc:sqlite:" + file.getAbsolutePath();
    }

    private String username() {
        return isMysql() ? CoreAccess.configs(plugin).main().getString("storage.mysql.username", "root") : null;
    }

    private String password() {
        return isMysql() ? CoreAccess.configs(plugin).main().getString("storage.mysql.password", "") : null;
    }

    private boolean isMysql() {
        return "mysql".equalsIgnoreCase(CoreAccess.configs(plugin).main().getString("storage.type", "sqlite"));
    }
}
