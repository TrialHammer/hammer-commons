package ink.ziip.hammer.commons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ink.ziip.hammer.commons.protection.KillSelectorInspector;
import ink.ziip.hammer.commons.storage.SqliteWalDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

class CommonsCoreTest {
    @Test
    void detectsBroadEntityKillSelectors() {
        assertTrue(KillSelectorInspector.isBroadEntityKillCommand("/kill @e"));
        assertTrue(KillSelectorInspector.isBroadEntityKillCommand("minecraft:kill @e[type=!player]"));
        assertFalse(KillSelectorInspector.isBroadEntityKillCommand("/kill Steve"));
        assertFalse(KillSelectorInspector.isBroadEntityKillCommand("/kill @s"));
    }

    @Test
    void initializesSqliteWalDatabaseDeterministically(@TempDir Path tmp) throws Exception {
        SqliteWalDatabase db = new SqliteWalDatabase(tmp.resolve("data/store.db"));
        db.initializeSchema(List.of(
                "CREATE TABLE IF NOT EXISTS entries (id INTEGER PRIMARY KEY, label TEXT NOT NULL)",
                "INSERT INTO entries(id, label) VALUES (1, 'alpha')"
        ));
        try (Connection conn = db.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT label FROM entries WHERE id = 1")) {
            assertTrue(rs.next());
            assertEquals("alpha", rs.getString(1));
        }
    }
}
