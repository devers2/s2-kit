package io.github.devers2.s2kit.pagination;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class S2KeysetTest {

    private final S2Keyset keyset = S2Keyset.of(
            S2Keyset.desc("p.score", Long.class),
            S2Keyset.asc("p.starts_at", Timestamp.class),
            S2Keyset.desc("p.id", Long.class));

    @Test
    void orderByFollowsKeysAndReverses() {
        assertEquals("p.score desc, p.starts_at asc, p.id desc", keyset.orderBy());
        assertEquals("p.score asc, p.starts_at desc, p.id asc", keyset.reverseOrderBy());
    }

    @Test
    void blankCursorMeansFirstPage() {
        assertSame(S2Keyset.Condition.NONE, keyset.after(null));
        assertSame(S2Keyset.Condition.NONE, keyset.after(" "));
        assertEquals("", keyset.after("").and());
        assertTrue(keyset.before(null).isEmpty());
    }

    @Test
    void afterExpandsMixedDirections() {
        var at = Timestamp.from(Instant.parse("2026-12-01T03:04:05.123456Z"));
        var c = keyset.after(keyset.cursor(10L, at, 7L));
        assertEquals("p.score <= ? and ((p.score < ?) or (p.score = ? and p.starts_at > ?)"
                + " or (p.score = ? and p.starts_at = ? and p.id < ?))", c.sql());
        assertEquals(List.of(10L, 10L, 10L, at, 10L, at, 7L), c.params());
        assertEquals(" and (" + c.sql() + ")", c.and());
    }

    @Test
    void beforeFlipsOperators() {
        var at = Timestamp.from(Instant.parse("2026-12-01T00:00:00Z"));
        var c = keyset.before(keyset.cursor(10L, at, 7L));
        assertEquals("p.score >= ? and ((p.score > ?) or (p.score = ? and p.starts_at < ?)"
                + " or (p.score = ? and p.starts_at = ? and p.id > ?))", c.sql());
    }

    @Test
    void singleKeyHasNoLeadingBound() {
        var byId = S2Keyset.of(S2Keyset.asc("id", Long.class));
        var c = byId.after(byId.cursor(3L));
        assertEquals("(id > ?)", c.sql());
        assertEquals(List.of(3L), c.params());
    }

    @Test
    void cursorRoundTripsTypedValues() {
        var ks = S2Keyset.of(S2Keyset.asc("a", String.class), S2Keyset.asc("b", Boolean.class), S2Keyset.asc("c", BigDecimal.class),
                S2Keyset.asc("d", LocalDate.class), S2Keyset.asc("e", Instant.class), S2Keyset.asc("f", Timestamp.class),
                S2Keyset.asc("g", Integer.class));
        var instant = Instant.parse("2026-12-04T01:02:03.000004Z");
        String cursor = ks.cursor("가.나 다/?&", true, new BigDecimal("1E+3"), LocalDate.of(2026, 12, 4), instant, instant, 5);
        assertTrue(cursor.matches("[A-Za-z0-9_.-]+"), "URL-safe: " + cursor);
        assertEquals(List.of("가.나 다/?&", true, new BigDecimal("1000"), LocalDate.of(2026, 12, 4), instant, Timestamp.from(instant), 5),
                ks.values(cursor));
    }

    @Test
    void timestampAndInstantAreInterchangeable() {
        var instant = Instant.parse("2026-01-01T00:00:00.5Z");
        assertEquals(keyset.cursor(1L, instant, 2L), keyset.cursor(1L, Timestamp.from(instant), 2L));
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> keyset.cursor(1L, null, 2L));
        assertThrows(IllegalArgumentException.class, () -> keyset.cursor(1L));
        assertThrows(IllegalArgumentException.class, () -> keyset.after("abc"));
        assertThrows(IllegalArgumentException.class, () -> keyset.after("eA.eA.eA")); // "x" 는 숫자가 아님
        assertThrows(IllegalArgumentException.class, () -> keyset.after("!!.!!.!!"));
        assertThrows(IllegalArgumentException.class, () -> S2Keyset.of());
        assertThrows(IllegalArgumentException.class, () -> S2Keyset.asc(" ", Long.class));
        assertThrows(IllegalArgumentException.class, () -> S2Keyset.asc("a", Object.class));
    }

    @Test
    void pageKeepsSizeAndPointsAtLastItem() {
        var page = S2KeysetPage.of(List.of(1L, 2L, 3L), 2, id -> "c" + id);
        assertEquals(List.of(1L, 2L), page.items());
        assertEquals("c2", page.nextCursor());
        assertTrue(page.hasNext());

        var last = S2KeysetPage.of(List.of(1L, 2L), 2, id -> "c" + id);
        assertEquals(List.of(1L, 2L), last.items());
        assertNull(last.nextCursor());
        assertFalse(last.hasNext());
        assertThrows(IllegalArgumentException.class, () -> S2KeysetPage.of(List.of(), 0, id -> ""));
    }
}
