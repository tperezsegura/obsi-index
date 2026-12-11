package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertLevels;
import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.json;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BookScreenTest {

    @Test
    void acceptsValidBookWithUnsortedLevels() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[99.0, 1], [100.0, 2], [99.5, 3]],
                 'asks': [[101.0, 1], [100.4, 2], [100.8, 3]]}
                """);
        assertEquals("Alpha", book.exchange());
        assertEquals(3, book.bids().size());
        assertEquals(3, book.asks().size());
        assertValue("100.0", book.bestBid());
        assertValue("100.4", book.bestAsk());
    }

    @Test
    void acceptsBookThatLostSomeEntriesButKeepsBothSides() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[100, 1], ['99', 1], [99, 0]],
                 'asks': [[101, 1], [0, 1], [102]]}
                """);
        assertLevels(book.bids(), "100/1");
        assertLevels(book.asks(), "101/1");
    }

    @Test
    void stripsSurroundingWhitespaceFromName() {
        var book = accepted("{'exchange': ' Alpha ', 'bids': [[100, 1]], 'asks': [[101, 1]]}");
        assertEquals("Alpha", book.exchange());
    }

    @Test
    void bestPricesUseOnlyScreenedEntries() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[100, 1], [102, 0]],
                 'asks': [[101, 1], [99, -1]]}
                """);
        assertValue("100", book.bestBid());
        assertValue("101", book.bestAsk());
    }

    @Test
    void ignoresUnknownFields() {
        var book = accepted("""
                {'exchange': 'Alpha', 'venue': {'id': 7},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals("Alpha", book.exchange());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // missing
            "{'exchange': 'Alpha', 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]]}",
            "{'exchange': 'Alpha'}",
            // not an array
            "{'exchange': 'Alpha', 'bids': null, 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': {}, 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': 'x', 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': 5}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': true}",
            // empty after entry screening
            "{'exchange': 'Alpha', 'bids': [], 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': []}",
            "{'exchange': 'Alpha', 'bids': [[0, 1], ['100', 1]], 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101]]}",
            // crossed
            "{'exchange': 'Alpha', 'bids': [[100.6, 1]], 'asks': [[100.5, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[99, 1], [100.6, 1]], 'asks': [[101, 1], [100.5, 1]]}",
            // locked, including equal values at different scales
            "{'exchange': 'Alpha', 'bids': [[100.5, 1]], 'asks': [[100.5, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100.5, 1]], 'asks': [[100.50, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[1e2, 1]]}"
    })
    void excludesBookUnderItsName(String book) {
        assertExcludedUnderName(book, 2, "Alpha");
    }

    @ParameterizedTest
    @ValueSource(strings = {"100", "'Alpha'", "[]", "[{'exchange': 'Alpha'}]", "null", "true"})
    void excludesNonObjectBookAsIndex(String book) {
        var element = Json.MAPPER.readTree(json("[" + book + "]")).get(0);
        var result = BookScreen.screen(element, 3);
        assertEquals("books[3]", assertInstanceOf(BookScreen.UnnamedExclusion.class, result).label());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // missing
            "{'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // empty or blank
            "{'exchange': '', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': '  ', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // not a string
            "{'exchange': null, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': 7, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': true, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': ['Alpha'], 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': {'name': 'Alpha'}, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // bad name and another problem
            "{'exchange': '', 'asks': [[101, 1]]}",
            "{'bids': [[100.6, 1]], 'asks': [[100.5, 1]]}"
    })
    void excludesBookWithBadNameAsIndex(String book) {
        assertExcludedAsIndex(book, 0, "books[0]");
    }

    private static Book accepted(String book) {
        var result = BookScreen.screen(Json.MAPPER.readTree(json(book)), 0);
        return assertInstanceOf(BookScreen.Accepted.class, result).book();
    }

    private static void assertExcludedUnderName(String book, int index, String label) {
        var result = BookScreen.screen(Json.MAPPER.readTree(json(book)), index);
        assertEquals(label, assertInstanceOf(BookScreen.NamedExclusion.class, result).label());
    }

    private static void assertExcludedAsIndex(String book, int index, String label) {
        var result = BookScreen.screen(Json.MAPPER.readTree(json(book)), index);
        assertEquals(label, assertInstanceOf(BookScreen.UnnamedExclusion.class, result).label());
    }
}
