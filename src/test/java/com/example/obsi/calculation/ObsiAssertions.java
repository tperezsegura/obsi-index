package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

final class ObsiAssertions {

    private ObsiAssertions() {
    }

    static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }

    static void assertValue(String expected, Optional<BigDecimal> actual) {
        assertTrue(actual.isPresent(), () -> "expected " + expected + ", got undefined");
        assertValue(expected, actual.get());
    }

    static void assertLevels(List<Level> actual, String... expected) {
        assertEquals(expected.length, actual.size(), () -> "levels: " + actual);
        assertAll(IntStream.range(0, expected.length)
                .mapToObj(position ->
                        () -> assertLevelAt(position, TestData.level(expected[position]), actual.get(position))));
    }

    private static void assertLevelAt(int position, Level expected, Level actual) {
        assertEquals(0, expected.price().compareTo(actual.price()),
                () -> "price at " + position + ": expected " + expected.price() + ", got " + actual.price());
        assertEquals(0, expected.size().compareTo(actual.size()),
                () -> "size at " + position + ": expected " + expected.size() + ", got " + actual.size());
    }
}
