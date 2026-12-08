package dev.lpextras.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DurationsTest {

    @Test
    void parsesCompoundDurations() {
        assertEquals(131400, Durations.parse("1d12h30m").getSeconds()); // 86400 + 43200 + 1800
        assertEquals(14 * 86400, Durations.parse("2w").getSeconds());
        assertEquals(86400, Durations.parse("1d").getSeconds());
        assertEquals(3600, Durations.parse("1h").getSeconds());
        assertEquals(60, Durations.parse("1m").getSeconds());
        assertEquals(45, Durations.parse("45s").getSeconds());
    }

    @Test
    void parsesCaseInsensitiveAndSpaced() {
        assertEquals(3600, Durations.parse("1H").getSeconds());
        assertEquals(3600, Durations.parse("1 h").getSeconds());
        assertEquals(131400, Durations.parse("1d 12h 30m").getSeconds());
    }

    @Test
    void permanentReturnsNull() {
        assertNull(Durations.parse("perm"));
        assertNull(Durations.parse("permanente"));
        assertNull(Durations.parse(""));
        assertNull(Durations.parse("0"));
        assertNull(Durations.parse("-"));
        assertNull(Durations.parse(null));
    }

    @Test
    void invalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> Durations.parse("abc"));
        assertThrows(IllegalArgumentException.class, () -> Durations.parse("10x"));
        assertThrows(IllegalArgumentException.class, () -> Durations.parse("d"));
    }

    @Test
    void formatsBack() {
        assertEquals("1d 12h 30m", Durations.format(Durations.parse("1d12h30m")));
        assertEquals("14d", Durations.format(java.time.Duration.ofSeconds(14 * 86400L)));
        assertEquals("45s", Durations.format(java.time.Duration.ofSeconds(45)));
        assertEquals("1h 5m", Durations.format(java.time.Duration.ofSeconds(3900)));
        assertEquals("permanente", Durations.format(null));
    }

    @Test
    void untilHandlesNull() {
        assertEquals("permanente", Durations.until(null));
        // some milissegundos passam entre o cálculo e a chamada, então aceita uma pequena margem
        String s = Durations.until(java.time.Instant.now().plusSeconds(600));
        long secs = Durations.parse(s).getSeconds();
        assertTrue(secs >= 595 && secs <= 600, "until inesperado: " + s);
    }
}
