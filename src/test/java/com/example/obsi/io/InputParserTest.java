package com.example.obsi.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.KeyDuplication;
import com.example.obsi.calculation.ObsiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;

class InputParserTest {

    @Test
    void parsesSampleFile() throws Exception {
        var input = InputParser.parse(Files.readString(Path.of("data/sample-input.json")), DeviationMode.BASELINE);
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

    // --new-ped fields

    @Test
    void newPedWithoutTheFieldsHasNoUnlocksOrPremiums() {
        var rule = newPedRule("{'calculationTime': '2026-10-27T12:00:00Z', 'books': []}");
        assertEquals(Instant.parse("2026-10-27T12:00:00Z"), rule.calculationTime());
        assertEquals(List.of(), rule.unlockStartTimes());
        assertEquals(Map.of(), rule.approvedPremiums());
    }

    @Test
    void newPedReadsBothFieldsAndStripsPremiumKeys() {
        var rule = newPedRule("""
                {'calculationTime': '2026-10-27T12:00:00Z',
                 'unlockStartTimes': ['2026-10-24T12:00:00Z', '2026-10-26T00:00:00.000Z'],
                 'approvedPremiums': {' Iota ': 0.02, 'Kappa': -0.01},
                 'books': []}
                """);
        assertEquals(List.of(Instant.parse("2026-10-24T12:00:00Z"), Instant.parse("2026-10-26T00:00:00Z")),
                rule.unlockStartTimes());
        assertEquals(Set.of("Iota", "Kappa"), rule.approvedPremiums().keySet());
        assertEquals(0, new BigDecimal("0.02").compareTo(rule.approvedPremiums().get("Iota")));
        assertEquals(0, new BigDecimal("-0.01").compareTo(rule.approvedPremiums().get("Kappa")));
    }

    @Test
    void newPedAcceptsAnEmptyArrayAndAnEmptyObject() {
        var rule = newPedRule("""
                {'calculationTime': '2026-10-27T12:00:00Z', 'unlockStartTimes': [], 'approvedPremiums': {}, 'books': []}
                """);
        assertTrue(rule.unlockStartTimes().isEmpty());
        assertTrue(rule.approvedPremiums().isEmpty());
    }

    @Test
    void baselineIgnoresTheNewPedFieldsEvenWhenInvalid() {
        var input = parse("""
                {'calculationTime': '2026-10-27T12:00:00Z', 'unlockStartTimes': 5, 'approvedPremiums': 'x', 'books': []}
                """);
        assertInstanceOf(DeviationRule.Baseline.class, input.deviationRule());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "{}", "'2026-10-24T12:00:00Z'"})
    void unlockStartTimesThatIsNotAnArrayIsInvalid(String value) {
        assertInvalidNewPed("{'calculationTime': '2026-10-27T12:00:00Z', 'unlockStartTimes': " + value
                + ", 'books': []}", "unlockStartTimes must be an array");
    }

    @ParameterizedTest
    @ValueSource(strings = {"'2026-10-24T12:00:00+00:00'", "1761307200", "'2026-13-01T00:00:00Z'", "null"})
    void unlockTimeThatIsNotAUtcInstantIsInvalid(String value) {
        assertInvalidNewPed("{'calculationTime': '2026-10-27T12:00:00Z', 'unlockStartTimes': ['2026-10-24T12:00:00Z', "
                + value + "], 'books': []}", "unlockStartTimes[1] is not an ISO-8601 UTC instant ending in Z");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "0.02"})
    void approvedPremiumsThatIsNotAnObjectIsInvalid(String value) {
        assertInvalidNewPed("{'calculationTime': '2026-10-27T12:00:00Z', 'approvedPremiums': " + value
                + ", 'books': []}", "approvedPremiums must be an object");
    }

    @ParameterizedTest
    @ValueSource(strings = {"'0.02'", "null", "{}", "true"})
    void premiumThatIsNotANumberIsInvalid(String value) {
        assertInvalidNewPed("{'calculationTime': '2026-10-27T12:00:00Z', 'approvedPremiums': {'Iota': " + value
                + "}, 'books': []}", "approvedPremiums.Iota must be a number");
    }

    @ParameterizedTest
    @ValueSource(strings = {"''", "'  '"})
    void premiumKeyThatIsBlankAfterStrippingIsInvalid(String key) {
        assertInvalidNewPed("{'calculationTime': '2026-10-27T12:00:00Z', 'approvedPremiums': {" + key
                + ": 0.01}, 'books': []}", "approvedPremiums has a key that is blank after stripping");
    }

    @Test
    void premiumKeysThatStripToTheSameNameAreInvalid() {
        assertInvalidNewPed("""
                {'calculationTime': '2026-10-27T12:00:00Z', 'approvedPremiums': {' Iota': 0.01, 'Iota': 0.02}, 'books': []}
                """, "approvedPremiums has two keys that strip to Iota");
    }

    @Test
    void premiumBeyondTheCapIsInvalid() {
        assertInvalidNewPed("""
                {'calculationTime': '2026-10-27T12:00:00Z', 'approvedPremiums': {'Iota': 0.0301}, 'books': []}
                """, "approvedPremiums.Iota is outside [-0.03, 0.03]");
    }

    @ParameterizedTest
    @EnumSource(DeviationMode.class)
    void exactDuplicatePremiumKeyIsMalformedInEitherMode(DeviationMode mode) {
        var json = """
                {"calculationTime": "2026-10-27T12:00:00Z", "approvedPremiums": {"Iota": 0.01, "Iota": 0.02}, "books": []}
                """;
        var failure = assertThrows(ObsiException.class, () -> InputParser.parse(json, mode));
        assertEquals(FailureReason.MALFORMED_INPUT, failure.reason());
        assertEquals("duplicate key: Iota", failure.detail().orElseThrow());
    }

    @Test
    void badCalculationTimeIsReportedBeforeBadNewPedFields() {
        var failure = assertThrows(ObsiException.class, () -> parseNewPed("""
                {'calculationTime': '2026-10-27T12:00:00+01:00', 'unlockStartTimes': 5, 'books': []}
                """));
        assertEquals(FailureReason.INVALID_CALCULATION_TIME, failure.reason());
    }

    private static ParsedInput parse(String singleQuoted) {
        return InputParser.parse(singleQuoted.replace('\'', '"'), DeviationMode.BASELINE);
    }

    private static ParsedInput parseNewPed(String singleQuoted) {
        return InputParser.parse(singleQuoted.replace('\'', '"'), DeviationMode.NEW_PED);
    }

    private static DeviationRule.NewPed newPedRule(String singleQuoted) {
        return assertInstanceOf(DeviationRule.NewPed.class, parseNewPed(singleQuoted).deviationRule());
    }

    private static void assertInvalidNewPed(String singleQuoted, String detail) {
        var failure = assertThrows(ObsiException.class, () -> parseNewPed(singleQuoted));
        assertEquals(FailureReason.INVALID_NEW_PED_INPUT, failure.reason());
        assertEquals(detail, failure.detail().orElseThrow());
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
