package ink.ziip.hammer.commons.nms.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ink.ziip.hammer.commons.nms.ServerVersion;
import org.junit.jupiter.api.Test;

class ServerVersionTest {
    @Test
    void resolvesDataVersionsAndExactSemverFallbacks() {
        assertEquals(ServerVersion.V1_21_4, ServerVersion.resolve(4189, "1.21.4"));
        assertEquals(ServerVersion.V1_21_4, ServerVersion.resolve(4325, "1.21.5"));
        assertEquals(ServerVersion.V1_21_8, ServerVersion.resolve(4440, "1.21.8"));
        assertEquals(ServerVersion.V1_21_11, ServerVersion.resolve(4671, "1.21.11"));
        assertEquals(ServerVersion.V1_21_11, ServerVersion.resolve(4790, "26.1.2"));
        assertEquals(ServerVersion.V26_3, ServerVersion.resolve(4903, "26.2"));
        assertEquals(ServerVersion.V26_3, ServerVersion.resolve(5120, "26.3"));
        assertEquals(ServerVersion.V26_4, ServerVersion.resolve(5141, "26.4.1"));
        assertEquals(ServerVersion.V26_4, ServerVersion.resolve(-1, "26.10"));
        assertThrows(UnsupportedOperationException.class, () -> ServerVersion.resolve(-1, "1.21.3"));
    }
}
