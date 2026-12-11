package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ObsiCalculationTest {

    private static final DeviationScreen BASELINE = new BaselineDeviationScreen();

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
    void noBookSurvivesWithNoBooks() {
        assertFails(FailureReason.NO_BOOK_SURVIVES);
    }

    @Test
    void noAcceptedBookFailsWithoutCallingTheDeviationScreen() {
        DeviationScreen mustNotRun = books -> {
            throw new AssertionError("deviation screen called with " + books);
        };
        var failure = assertThrows(CalculationException.class, () -> ObsiCalculation.calculate(
                books("{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}"), mustNotRun));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, failure.reason());
        var empty = assertThrows(CalculationException.class,
                () -> ObsiCalculation.calculate(books(), mustNotRun));
        assertEquals(FailureReason.NO_BOOK_SURVIVES, empty.reason());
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
        assertDuplicate("Alpha", good(" Alpha "), good("Alpha"));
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
        return Json.MAPPER.readTree(("[" + String.join(", ", books) + "]").replace('\'', '"'));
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

    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }
}
