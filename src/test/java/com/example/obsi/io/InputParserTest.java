package com.example.obsi.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeParseException;

import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.KeyDuplication;
import com.example.obsi.calculation.ObsiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;

class InputParserTest {

    @Test
    void parsesSampleFile() throws Exception {
        var input = InputParser.parse(Files.readString(Path.of("data/sample-input.json")));
        assertEquals("2026-10-27T12:00:00Z", input.calculationTime());
        assertEquals(4, input.books().array().size());
    }

    @Test
    void keepsDecimalsExact() {
        var input = parse("""
                {'calculationTime': '2026-10-27T12:00:00Z',
                 'books': [{'exchange': 'A', 'bids': [[100.12345678901234567890, 1]], 'asks': [[101, 1]]}]}
                """);
        var price = input.books().array().get(0).get("bids").get(0).get(0).decimalValue();
        assertEquals(0, new BigDecimal("100.12345678901234567890").compareTo(price), () -> "got " + price);
    }

    @Test
    void acceptsFractionalSecondsAndKeepsThemUnchanged() {
        var input = parse("{'calculationTime': '2026-10-27T12:00:00.000Z', 'books': []}");
        assertEquals("2026-10-27T12:00:00.000Z", input.calculationTime());
    }

    @Test
    void ignoresUnknownTopLevelField() {
        var input = parse("{'calculationTime': '2026-10-27T12:00:00Z', 'books': [], 'version': {'major': 2}}");
        assertEquals("2026-10-27T12:00:00Z", input.calculationTime());
    }

    @Test
    void invalidJsonIsMalformedAndKeepsTheCause() {
        var failure = assertMalformed("{'calculationTime': ");
        assertInstanceOf(JacksonException.class, failure.getCause());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void emptyInputIsMalformed(String input) {
        assertMalformed(input);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "null", "'2026-10-27T12:00:00Z'", "7"})
    void topLevelValueThatIsNotAnObjectIsMalformed(String input) {
        var failure = assertMalformed(input);
        assertEquals("input must be a JSON object", failure.detail().orElseThrow());
    }

    @Test
    void trailingContentAfterTheObjectIsMalformedAndKeepsTheCause() {
        var failure = assertMalformed("{'calculationTime': '2026-10-27T12:00:00Z', 'books': []} {}");
        assertInstanceOf(JacksonException.class, failure.getCause());
    }

    @Test
    void missingCalculationTimeIsMalformed() {
        var failure = assertMalformed("{'books': []}");
        assertEquals("calculationTime is missing", failure.detail().orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "null", "true", "{}", "['2026-10-27T12:00:00Z']"})
    void calculationTimeThatIsNotAStringIsMalformed(String value) {
        var failure = assertMalformed("{'calculationTime': " + value + ", 'books': []}");
        assertEquals("calculationTime must be a string", failure.detail().orElseThrow());
    }

    @Test
    void missingBooksIsMalformed() {
        var failure = assertMalformed("{'calculationTime': '2026-10-27T12:00:00Z'}");
        assertEquals("books is missing", failure.detail().orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "'Alpha'", "5"})
    void booksThatIsNotAnArrayIsMalformed(String value) {
        var failure = assertMalformed("{'calculationTime': '2026-10-27T12:00:00Z', 'books': " + value + "}");
        assertEquals("books must be an array", failure.detail().orElseThrow());
    }

    @Test
    void badTimeWithMissingBooksIsMalformed() {
        var failure = assertMalformed("{'calculationTime': '2026-10-27T12:00:00+01:00'}");
        assertEquals("books is missing", failure.detail().orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-10-27T12:00:00+00:00", "2026-10-27T12:00:00+01:00", "2026-10-27T12:00:00z"})
    void timeNotEndingInZIsInvalid(String time) {
        var failure = assertInvalidTime(time);
        assertEquals(time, failure.detail().orElseThrow());
    }

    @Test
    void timeEndingInZThatDoesNotParseIsInvalidAndKeepsTheCause() {
        var failure = assertInvalidTime("2026-13-27T12:00:00Z");
        assertInstanceOf(DateTimeParseException.class, failure.getCause());
    }

    @Test
    void topLevelDuplicateFailsBeforeFieldChecks() {
        var failure = assertMalformed("{'calculationTime': '2026-10-27T12:00:00Z', 'books': 5, 'books': []}");
        assertEquals("duplicate key: books", failure.detail().orElseThrow());
    }

    @Test
    void bookDuplicateDoesNotFailTheRunAndIsCarriedToTheBooks() {
        var input = parse("""
                {'calculationTime': '2026-10-27T12:00:00Z',
                 'books': [{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101, 1]]},
                           {'exchange': 'Beta', 'bids': [[100, 1]], 'bids': [[99, 1]], 'asks': [[101, 1]]}]}
                """);
        assertEquals(KeyDuplication.NONE, input.books().duplicationAt(0));
        assertEquals(KeyDuplication.INSIDE_BOOK, input.books().duplicationAt(1));
    }

    private static ParsedInput parse(String singleQuoted) {
        return InputParser.parse(singleQuoted.replace('\'', '"'));
    }

    private static ObsiException assertMalformed(String singleQuoted) {
        var failure = assertThrows(ObsiException.class, () -> parse(singleQuoted));
        assertEquals(FailureReason.MALFORMED_INPUT, failure.reason());
        return failure;
    }

    private static ObsiException assertInvalidTime(String time) {
        var failure = assertThrows(ObsiException.class,
                () -> parse("{'calculationTime': '" + time + "', 'books': []}"));
        assertEquals(FailureReason.INVALID_CALCULATION_TIME, failure.reason());
        return failure;
    }
}
