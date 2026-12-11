package com.example.obsi.calculation;

import static com.example.obsi.calculation.TestData.tree;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;

class BooksInputTest {

    private static final String TWO_BOOKS = """
            [{"exchange": "Alpha", "bids": [[100, 1]], "asks": [[101, 1]]},
             {"exchange": "Beta", "bids": [[100, 1]], "asks": [[101, 1]]}]
            """;

    @Test
    void duplicationAtReturnsRecordedDuplication() {
        var input = new BooksInput(tree(TWO_BOOKS), Map.of(1, KeyDuplication.EXCHANGE_KEY));
        assertEquals(KeyDuplication.EXCHANGE_KEY, input.duplicationAt(1));
    }

    @Test
    void duplicationAtReturnsNoneForBookWithoutDuplicates() {
        var input = new BooksInput(tree(TWO_BOOKS), Map.of(1, KeyDuplication.EXCHANGE_KEY));
        assertEquals(KeyDuplication.NONE, input.duplicationAt(0));
    }

    @Test
    void nullBooksThrows() {
        var failure = assertThrows(IllegalArgumentException.class, () -> new BooksInput(null, Map.of()));
        assertEquals("books must be a JSON array", failure.getMessage());
    }

    @Test
    void booksThatIsNotAnArrayThrows() {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> new BooksInput(tree("{\"exchange\": \"Alpha\"}"), Map.of()));
        assertEquals("books must be a JSON array", failure.getMessage());
    }

    @Test
    void negativeIndexThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new BooksInput(tree(TWO_BOOKS), Map.of(-1, KeyDuplication.INSIDE_BOOK)));
    }

    @Test
    void indexAtSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new BooksInput(tree(TWO_BOOKS), Map.of(2, KeyDuplication.INSIDE_BOOK)));
    }

    @Test
    void recordedNoneThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new BooksInput(tree(TWO_BOOKS), Map.of(0, KeyDuplication.NONE)));
    }
}
