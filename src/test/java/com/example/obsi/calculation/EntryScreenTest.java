package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EntryScreenTest {

    @Test
    void keepsValidEntriesInInputOrder() {
        assertLevels(screen("[[99.8, 1.3], [100.0, 1.2], [99.9, 1]]"),
                level("99.8", "1.3"), level("100.0", "1.2"), level("99.9", "1"));
    }

    @Test
    void keepsExponentForm() {
        assertLevels(screen("[[1e2, 2.5E-1]]"), level("100", "0.25"));
    }

    @Test
    void keepsTinyPositiveValues() {
        assertLevels(screen("[[1e-9, 1e-9]]"), level("1e-9", "1e-9"));
    }

    @Test
    void convertsIntegersExactly() {
        assertLevels(screen("[[100, 3], [12345678901234567890, 1]]"),
                level("100", "3"), level("12345678901234567890", "1"));
    }

    @Test
    void convertsDecimalsExactlyWithoutGoingThroughDouble() {
        assertLevels(screen("[[100.12345678901234567890, 0.1]]"),
                level("100.12345678901234567890", "0.1"));
    }

    @Test
    void emptySideGivesNoLevels() {
        assertTrue(screen("[]").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "100", "\"text\""})
    void rejectsSideThatIsNotAnArray(String side) {
        assertThrows(IllegalArgumentException.class, () -> screen(side));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // zero or negative
            "[[0, 1]]", "[[0.0, 1]]", "[[-0.0, 1]]", "[[100, 0]]", "[[100, 0e0]]",
            "[[-100, 1]]", "[[100, -1]]", "[[-1e-9, 1]]",
            // non-numeric
            "[[\"100\", 1]]", "[[100, \"1\"]]",
            "[[null, 1]]", "[[100, null]]",
            "[[true, 1]]", "[[100, false]]",
            "[[[100], 1]]", "[[100, {\"size\": 1}]]",
            // wrong length
            "[[]]", "[[100]]", "[[100, 1, 2]]",
            // not an array
            "[100]", "[{\"price\": 100, \"size\": 1}]", "[null]", "[\"100,1\"]"
    })
    void dropsInvalidEntry(String side) {
        assertTrue(screen(side).isEmpty(), () -> "expected no levels from " + side);
    }

    @Test
    void mixedSideKeepsOnlyValidEntriesInOrder() {
        var side = """
                [[100, 1], ["99", 1], [99, 0], [98.5, 2], [97], {"p": 1},
                 [96, 1, 1], [null, 1], [95, 3e0]]
                """;
        assertLevels(screen(side),
                level("100", "1"), level("98.5", "2"), level("95", "3"));
    }

    private static List<Level> screen(String sideJson) {
        return EntryScreen.screenSide(Json.MAPPER.readTree(sideJson));
    }

    private static Level level(String price, String size) {
        return new Level(new BigDecimal(price), new BigDecimal(size));
    }

    private static void assertLevels(List<Level> actual, Level... expected) {
        assertEquals(expected.length, actual.size(), () -> "levels: " + actual);
        for (int i = 0; i < expected.length; i++) {
            var e = expected[i];
            var a = actual.get(i);
            int at = i;
            assertEquals(0, e.price().compareTo(a.price()),
                    () -> "price at " + at + ": expected " + e.price() + ", got " + a.price());
            assertEquals(0, e.size().compareTo(a.size()),
                    () -> "size at " + at + ": expected " + e.size() + ", got " + a.size());
        }
    }
}
