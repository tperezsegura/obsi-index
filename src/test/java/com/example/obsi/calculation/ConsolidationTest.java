package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ConsolidationTest {

    @Test
    void sumsEqualPricesAcrossBooks() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100/1"), side("101/1")),
                book("B", side("100/2"), side("101/0.5"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/1.5");
    }

    @Test
    void sumsDuplicatePricesInsideOneBook() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100/1", "100/2"), side("101/1", "101/4"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/5");
    }

    @Test
    void groupsPricesByValueNotScale() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100.0/1"), side("101.0/1")),
                book("B", side("100.00/2"), side("1.01e2/2"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/3");
    }

    @Test
    void sortsBidsHighToLowAndAsksLowToHigh() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("99/1", "101/1"), side("105/1", "103/1")),
                book("B", side("100/1"), side("104/1"))));
        assertLevels(book.bids(), "101/1", "100/1", "99/1");
        assertLevels(book.asks(), "103/1", "104/1", "105/1");
    }

    @Test
    void singleBookPassesThroughSorted() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("99.5/2", "100/1", "99/3"), side("101/1", "102/2", "100.5/3"))));
        assertLevels(book.bids(), "100/1", "99.5/2", "99/3");
        assertLevels(book.asks(), "100.5/3", "101/1", "102/2");
    }

    @Test
    void noBooksThrows() {
        assertThrows(IllegalArgumentException.class, () -> Consolidation.consolidate(List.of()));
    }

    @Test
    void sampleAlphaPlusBeta() {
        var book = Consolidation.consolidate(List.of(
                book("Alpha",
                        side("100.0/1.2", "99.8/1.3", "99.0/2.0", "98.0/2.0"),
                        side("100.4/1.1", "100.6/1.4", "101.2/2.0", "102.0/2.0")),
                book("Beta",
                        side("100.2/0.8", "99.8/1.0", "99.1/2.0", "98.1/2.0"),
                        side("100.3/0.8", "100.6/1.0", "101.1/2.0", "102.1/2.0"))));
        assertLevels(book.bids(),
                "100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0");
        assertLevels(book.asks(),
                "100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0");
    }

    private static Book book(String exchange, List<Level> bids, List<Level> asks) {
        return new Book(exchange, bids, asks);
    }

    private static List<Level> side(String... priceSlashSize) {
        return Arrays.stream(priceSlashSize).map(ConsolidationTest::level).toList();
    }

    private static Level level(String priceSlashSize) {
        var parts = priceSlashSize.split("/");
        return new Level(new BigDecimal(parts[0]), new BigDecimal(parts[1]));
    }

    private static void assertLevels(List<Level> actual, String... expected) {
        assertEquals(expected.length, actual.size(), () -> "levels: " + actual);
        for (int i = 0; i < expected.length; i++) {
            var e = level(expected[i]);
            var a = actual.get(i);
            int at = i;
            assertEquals(0, e.price().compareTo(a.price()),
                    () -> "price at " + at + ": expected " + e.price() + ", got " + a.price());
            assertEquals(0, e.size().compareTo(a.size()),
                    () -> "size at " + at + ": expected " + e.size() + ", got " + a.size());
        }
    }
}
