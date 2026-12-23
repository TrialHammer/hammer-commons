package ink.ziip.hammer.commons.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

/**
 * Deterministic SQLite WAL database opener with pragma initialization and transactional DDL helpers.
 */
public final class SqliteWalDatabase {
    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ignored) {
        }
    }

    private final Path file;
    private final String jdbcUrl;

    public SqliteWalDatabase(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        this.jdbcUrl = "jdbc:sqlite:" + this.file;
    }

    public Path file() {
        return file;
    }

    public Connection openConnection() throws SQLException {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException io) {
            throw new SQLException("Failed to prepare SQLite parent directory for " + file, io);
        }
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL");
            st.execute("PRAGMA synchronous=NORMAL");
            st.execute("PRAGMA foreign_keys=ON");
            st.execute("PRAGMA busy_timeout=5000");
        } catch (SQLException failure) {
            try {
                conn.close();
            } catch (SQLException suppressed) {
                failure.addSuppressed(suppressed);
            }
            throw failure;
        }
        return conn;
    }

    public void initializeSchema(List<String> ddlStatements) throws SQLException {
        try (Connection conn = openConnection()) {
            boolean origAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                for (String ddl : ddlStatements) {
                    if (ddl != null && !ddl.isBlank()) {
                        st.execute(ddl);
                    }
                }
                conn.commit();
            } catch (SQLException failure) {
                conn.rollback();
                throw failure;
            } finally {
                conn.setAutoCommit(origAuto);
            }
        }
    }
}
