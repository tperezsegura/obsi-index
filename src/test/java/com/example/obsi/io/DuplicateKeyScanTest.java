package com.example.obsi.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.KeyDuplication;
import com.example.obsi.calculation.ObsiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DuplicateKeyScanTest {

    // outside the books: the run fails

    @Test
    void duplicateCalculationTimeFailsTheRun() {
        assertFailsOn("calculationTime", "{'calculationTime': 'a', 'calculationTime': 'b', 'books': []}");
    }

    @Test
    void duplicateBooksFailsTheRun() {
        assertFailsOn("books", "{'calculationTime': 'a', 'books': [], 'books': []}");
    }

    @Test
    void duplicateUnknownTopLevelKeyFailsTheRun() {
        assertFailsOn("version", "{'calculationTime': 'a', 'version': 1, 'books': [], 'version': 2}");
    }

    @Test
    void duplicateInsideIgnoredTopLevelFieldFailsTheRun() {
        assertFailsOn("a", "{'calculationTime': 'a', 'meta': {'a': 1, 'a': 2}, 'books': []}");
    }

    @Test
    void duplicateInsideTopLevelArrayOtherThanBooksFailsTheRun() {
        assertFailsOn("a", "{'calculationTime': 'a', 'meta': [{'a': 1, 'a': 2}], 'books': []}");
    }

    @Test
    void booksKeyThatIsNotTopLevelIsNotTreatedAsBooks() {
        assertFailsOn("a", "{'calculationTime': 'a', 'meta': {'books': [{'a': 1, 'a': 2}]}, 'books': []}");
    }

    @Test
    void topLevelDuplicateAfterABookDuplicateStillFailsTheRun() {
        assertFailsOn("calculationTime", """
                {'calculationTime': 'a',
                 'books': [{'exchange': 'Alpha', 'bids': [[100, 1]], 'bids': [[99, 1]], 'asks': [[101, 1]]}],
                 'calculationTime': 'b'}
                """);
    }

    // programming errors

    @Test
    void topLevelArrayThrows() {
        assertThrows(IllegalArgumentException.class, () -> scan("[{'a': 1, 'a': 2}]"));
    }

    // not duplicates

    @Test
    void sameKeysInSiblingBooksAreNotDuplicates() {
        var duplicates = scanBooks(
                "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
                "{'exchange': 'Beta', 'bids': [[100, 1]], 'asks': [[101, 1]]}");
        assertEquals(Map.of(), duplicates);
    }

    @Test
    void sameKeyInSiblingNestedObjectsOfOneBookIsNotADuplicate() {
        var duplicates = scanBooks("""
                {'exchange': 'Alpha', 'venue': {'id': 1}, 'operator': {'id': 2},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals(Map.of(), duplicates);
    }

    @Test
    void sameKeyAtDifferentDepthsOfOneBookIsNotADuplicate() {
        var duplicates = scanBooks("""
                {'exchange': 'Alpha', 'venue': {'exchange': 'Alpha Main'},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals(Map.of(), duplicates);
    }

    // inside a book: the book is marked

    @Test
    void duplicateSideMarksThatBookOnly() {
        var duplicates = scanBooks(
                "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
                "{'exchange': 'Beta', 'bids': [[100, 1]], 'bids': [[99, 1]], 'asks': [[101, 1]]}");
        assertEquals(Map.of(1, KeyDuplication.INSIDE_BOOK), duplicates);
    }

    @Test
    void duplicateInsideIgnoredFieldOfBookMarksTheBook() {
        var duplicates = scanBooks("""
                {'exchange': 'Alpha', 'venue': {'id': 1, 'id': 2},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals(Map.of(0, KeyDuplication.INSIDE_BOOK), duplicates);
    }

    @Test
    void duplicateDeepInsideBookMarksTheBook() {
        var duplicates = scanBooks("""
                {'exchange': 'Alpha', 'venue': {'feeds': [{'meta': {'x': 1, 'x': 2}}]},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals(Map.of(0, KeyDuplication.INSIDE_BOOK), duplicates);
    }

    @Test
    void duplicateExchangeInsideNestedObjectIsInsideBook() {
        var duplicates = scanBooks("""
                {'exchange': 'Alpha', 'venue': {'exchange': 'A', 'exchange': 'B'},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals(Map.of(0, KeyDuplication.INSIDE_BOOK), duplicates);
    }

    @Test
    void duplicateInsideBookThatIsNotAnObjectMarksTheBook() {
        var duplicates = scanBooks("[{'a': 1, 'a': 2}]");
        assertEquals(Map.of(0, KeyDuplication.INSIDE_BOOK), duplicates);
    }

    @Test
    void duplicateExchangeKeyOfBookIsExchangeKey() {
        var duplicates = scanBooks(
                "{'exchange': 'Alpha', 'exchange': 'Beta', 'bids': [[100, 1]], 'asks': [[101, 1]]}");
        assertEquals(Map.of(0, KeyDuplication.EXCHANGE_KEY), duplicates);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'bids': [[99, 1]], 'exchange': 'Beta', 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'exchange': 'Beta', 'bids': [[100, 1]], 'bids': [[99, 1]], 'asks': [[101, 1]]}"
    })
    void duplicateExchangeKeyWinsOverOtherDuplicatesInEitherOrder(String book) {
        assertEquals(Map.of(0, KeyDuplication.EXCHANGE_KEY), scanBooks(book));
    }

    @Test
    void duplicatesInSeveralBooksMarkEachOfThem() {
        var duplicates = scanBooks(
                "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101, 1]], 'asks': [[102, 1]]}",
                "{'exchange': 'Beta', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
                "{'exchange': 'Gamma', 'exchange': 'Delta', 'bids': [[100, 1]], 'asks': [[101, 1]]}");
        assertEquals(Map.of(0, KeyDuplication.INSIDE_BOOK, 2, KeyDuplication.EXCHANGE_KEY), duplicates);
    }

    private static Map<Integer, KeyDuplication> scan(String singleQuoted) {
        return DuplicateKeyScan.scan(singleQuoted.replace('\'', '"'));
    }

    private static Map<Integer, KeyDuplication> scanBooks(String... books) {
        return scan("{'calculationTime': 'a', 'books': [" + String.join(", ", books) + "]}");
    }

    private static void assertFailsOn(String key, String singleQuoted) {
        var failure = assertThrows(ObsiException.class, () -> scan(singleQuoted));
        assertEquals(FailureReason.MALFORMED_INPUT, failure.reason());
        assertEquals("duplicate key: " + key, failure.detail().orElseThrow());
    }
}
