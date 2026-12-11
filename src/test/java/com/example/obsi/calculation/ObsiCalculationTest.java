package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.json;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ObsiCalculationTest {

    private static final DeviationScreen BASELINE = new BaselineDeviationScreen();
    private static final DeviationScreen SCREEN_THAT_MUST_NOT_RUN = books -> {
        throw new AssertionError("deviation screen called with " + books);
    };

    @Test
    void sampleEndToEnd() throws Exception {
        var input = Json.MAPPER.readTree(Files.readString(Path.of("data/sample-input.json")));
        var result = ObsiCalculation.calculate(input.get("books"), BASELINE);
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
        var failure = assertThrows(CalculationException.class, () -> ObsiCalculation.calculate(
                books("{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}"), SCREEN_THAT_MUST_NOT_RUN));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, failure.reason());
    }

    @Test
    void emptyBooksFailsWithoutCallingTheDeviationScreen() {
        var failure = assertThrows(CalculationException.class,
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
    void nullBooksThrows() {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> ObsiCalculation.calculate(null, BASELINE));
        assertEquals("books must be a JSON array", failure.getMessage());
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

    private static JsonNode books(String... books) {
        return Json.MAPPER.readTree(json("[" + String.join(", ", books) + "]"));
    }

    private static ObsiCalculation.CalculationResult calculate(String... books) {
        return ObsiCalculation.calculate(books(books), BASELINE);
    }

    private static void assertFails(FailureReason reason, String... books) {
        var failure = assertThrows(CalculationException.class, () -> calculate(books));
        assertEquals(reason, failure.reason());
    }

    private static void assertDuplicate(String name, String... books) {
        var failure = assertThrows(CalculationException.class, () -> calculate(books));
        assertEquals(FailureReason.DUPLICATE_EXCHANGE, failure.reason());
        assertEquals(name, failure.detail().orElseThrow());
    }
}
