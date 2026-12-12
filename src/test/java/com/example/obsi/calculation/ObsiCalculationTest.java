package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.json;
import static com.example.obsi.calculation.TestData.tree;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ObsiCalculationTest {

    private static final DeviationScreen BASELINE = MedianDeviationScreen.baseline();
    private static final DeviationScreen SCREEN_THAT_MUST_NOT_RUN = books -> {
        throw new AssertionError("deviation screen called with " + books);
    };
    private static final String FOUR_PERCENT_ABOVE =
            "{'exchange': 'C', 'bids': [[103.9, 0.1]], 'asks': [[104.1, 0.1]]}";

    @Test
    void sampleEndToEnd() throws Exception {
        var input = tree(Files.readString(Path.of("data/sample-input.json")));
        var result = ObsiCalculation.calculate(new BooksInput(input.get("books"), Map.of()), BASELINE);
        assertValue("100.23", result.value());
        assertEquals(2, result.value().scale());
        assertValue("4", result.utilizedDepth());
        assertEquals(List.of("Gamma", "Delta"), result.excludedExchanges());
    }

    @Test
    void pedExclusionBeforeStructuralExclusionKeepsInputOrder() {
        var result = calculate(
                "{'exchange': 'Far', 'bids': [[149, 1]], 'asks': [[151, 1]]}",
                good("A"),
                "{'exchange': 'Bad', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
                good("B"));
        assertValue("100.00", result.value());
        assertValue("2", result.utilizedDepth());
        assertEquals(List.of("Far", "Bad"), result.excludedExchanges());
    }

    @Test
    void noBookSurvivesStructuralScreen() {
        assertFails(FailureReason.NO_BOOK_SURVIVES,
                "{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
                "{'exchange': 'B', 'asks': [[100, 1]]}");
    }

    @Test
    void noBookSurvivesWhenBothArePedExcluded() {
        assertFails(FailureReason.NO_BOOK_SURVIVES,
                "{'exchange': 'A', 'bids': [[99.5, 10]], 'asks': [[100.5, 10]]}",
                "{'exchange': 'B', 'bids': [[119.5, 10]], 'asks': [[120.5, 10]]}");
    }

    @Test
    void singleCrossedBookFailsWithoutCallingTheDeviationScreen() {
        var failure = assertThrows(ObsiException.class, () -> ObsiCalculation.calculate(
                books("{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}"), SCREEN_THAT_MUST_NOT_RUN));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, failure.reason());
    }

    @Test
    void emptyBooksFailsWithoutCallingTheDeviationScreen() {
        var failure = assertThrows(ObsiException.class,
                () -> ObsiCalculation.calculate(books(), SCREEN_THAT_MUST_NOT_RUN));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, failure.reason());
    }

    @Test
    void deviationScreenThatExcludesABookItWasNotGivenThrows() {
        var stranger = new Book("Stranger", side("99.9/1"), side("100.1/1"));
        DeviationScreen screen = books -> new DeviationScreen.Result(books.subList(0, 1), List.of(stranger));
        assertThrows(IllegalArgumentException.class,
                () -> ObsiCalculation.calculate(books(good("A"), good("B")), screen));
    }

    @Test
    void deviationScreenThatDropsABookThrows() {
        DeviationScreen screen = books -> new DeviationScreen.Result(books.subList(1, books.size()), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> ObsiCalculation.calculate(books(good("A"), good("B")), screen));
    }

    @Test
    void deviationScreenThatReturnsABookTwiceThrows() {
        DeviationScreen screen = books -> new DeviationScreen.Result(books, List.of(books.get(0)));
        assertThrows(IllegalArgumentException.class,
                () -> ObsiCalculation.calculate(books(good("A"), good("B")), screen));
    }

    @Test
    void emptyEq2SetFailsWithNoUtilizedDepth() {
        assertFails(FailureReason.NO_UTILIZED_DEPTH,
                "{'exchange': 'A', 'bids': [[99.9, 2]], 'asks': [[100.1, 2]]}");
    }

    @Test
    void duplicateNamesFail() {
        assertDuplicate("Alpha", good("Alpha"), good("Beta"), good("Alpha"));
    }

    @Test
    void paddedNameDuplicatesPlainName() {
        assertDuplicate("Beta", good(" Beta "), good("Beta"));
    }

    @Test
    void duplicateAmongExcludedBooksFailsBeforeNoBookSurvives() {
        assertDuplicate("Alpha",
                "{'exchange': 'Alpha', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
                "{'exchange': 'Alpha', 'asks': [[100, 1]]}");
    }

    @Test
    void namesDifferingOnlyInCaseAreNotDuplicates() {
        var result = calculate(good("Alpha"), good("alpha"));
        assertEquals(List.of(), result.excludedExchanges());
    }

    @Test
    void indexLabelIsNotAName() {
        var result = calculate(
                good("books[1]"),
                "{'bids': [[99.9, 1]], 'asks': [[100.1, 1]]}");
        assertEquals(List.of("books[1]"), result.excludedExchanges());
    }

    @Test
    void bookExcludedUnderPaddedNameIsListedStripped() {
        var result = calculate(
                good("Alpha"),
                "{'exchange': ' Gamma ', 'bids': [[101, 1]], 'asks': [[100, 1]]}");
        assertEquals(List.of("Gamma"), result.excludedExchanges());
    }

    // books with duplicate keys

    @Test
    void bookWithDuplicateKeyIsListedInInputOrderAmongOtherExclusions() {
        var result = calculate(Map.of(2, KeyDuplication.INSIDE_BOOK),
                "{'exchange': 'Far', 'bids': [[149, 1]], 'asks': [[151, 1]]}",
                good("A"),
                good("Unreadable"),
                "{'exchange': 'Bad', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
                good("B"));
        assertValue("100.00", result.value());
        assertValue("2", result.utilizedDepth());
        assertEquals(List.of("Far", "Unreadable", "Bad"), result.excludedExchanges());
    }

    @Test
    void bookWithDuplicateKeyCountsInTheDuplicateNameCheck() {
        var failure = assertThrows(ObsiException.class,
                () -> calculate(Map.of(0, KeyDuplication.INSIDE_BOOK), good("Alpha"), good("Alpha")));
        assertEquals(FailureReason.DUPLICATE_EXCHANGE, failure.reason());
        assertEquals("Alpha", failure.detail().orElseThrow());
    }

    @Test
    void bookWithDuplicateExchangeKeyHasNoNameForTheDuplicateNameCheck() {
        var result = calculate(Map.of(0, KeyDuplication.EXCHANGE_KEY), good("Alpha"), good("Alpha"));
        assertEquals(List.of("books[0]"), result.excludedExchanges());
    }

    @Test
    void onlyBookWithDuplicateKeyFailsWithNoBookSurvives() {
        var failure = assertThrows(ObsiException.class,
                () -> calculate(Map.of(0, KeyDuplication.INSIDE_BOOK), good("Alpha")));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, failure.reason());
    }

    // deviation rules

    @Test
    void newPedOnAWeekdayExcludesABookFourPercentAway() {
        var weekday = new DeviationRule.NewPed(Instant.parse("2026-10-27T12:00:00Z"), List.of(), Map.of());
        var result = calculate(weekday, good("A"), good("B"), FOUR_PERCENT_ABOVE);
        assertEquals(List.of("C"), result.excludedExchanges());
    }

    @Test
    void newPedOnASaturdayKeepsTheSameBook() {
        var saturday = new DeviationRule.NewPed(Instant.parse("2026-10-31T12:00:00Z"), List.of(), Map.of());
        var result = calculate(saturday, good("A"), good("B"), FOUR_PERCENT_ABOVE);
        assertEquals(List.of(), result.excludedExchanges());
    }

    @Test
    void baselineRuleKeepsTheSameBook() {
        var result = calculate(new DeviationRule.Baseline(), good("A"), good("B"), FOUR_PERCENT_ABOVE);
        assertEquals(List.of(), result.excludedExchanges());
    }

    @Test
    void booksThatCrossAfterMergingAreUncrossedBeforeTheCurves() {
        var result = calculate(
                "{'exchange': 'X', 'bids': [[100.0, 1], [99.0, 5]], 'asks': [[100.4, 1], [101.0, 5]]}",
                "{'exchange': 'Y', 'bids': [[100.6, 0.5], [99.5, 5]], 'asks': [[100.8, 1], [101.5, 5]]}");
        assertValue("100.40", result.value());
        assertValue("1", result.utilizedDepth());
        assertEquals(List.of(), result.excludedExchanges());
    }

    private static String good(String exchange) {
        return "{'exchange': '" + exchange + "', 'bids': [[99.9, 1], [99.0, 5]], 'asks': [[100.1, 1], [101.0, 5]]}";
    }

    private static BooksInput books(Map<Integer, KeyDuplication> duplicates, String... books) {
        return new BooksInput(tree(json("[" + String.join(", ", books) + "]")), duplicates);
    }

    private static BooksInput books(String... books) {
        return books(Map.of(), books);
    }

    private static ObsiCalculation.CalculationResult calculate(String... books) {
        return calculate(Map.of(), books);
    }

    private static ObsiCalculation.CalculationResult calculate(DeviationRule rule, String... books) {
        return ObsiCalculation.calculate(books(books), rule);
    }

    private static ObsiCalculation.CalculationResult calculate(
            Map<Integer, KeyDuplication> duplicates, String... books) {
        return ObsiCalculation.calculate(books(duplicates, books), BASELINE);
    }

    private static void assertFails(FailureReason reason, String... books) {
        var failure = assertThrows(ObsiException.class, () -> calculate(books));
        assertEquals(reason, failure.reason());
    }

    private static void assertDuplicate(String name, String... books) {
        var failure = assertThrows(ObsiException.class, () -> calculate(books));
        assertEquals(FailureReason.DUPLICATE_EXCHANGE, failure.reason());
        assertEquals(name, failure.detail().orElseThrow());
    }
}
