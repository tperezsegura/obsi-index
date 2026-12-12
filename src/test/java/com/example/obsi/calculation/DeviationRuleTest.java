package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DeviationRuleTest {

    private static final Instant TUESDAY_NOON = Instant.parse("2026-10-27T12:00:00Z");

    @ParameterizedTest
    @ValueSource(strings = {"0.03", "-0.03", "0.0300"})
    void premiumAtTheCapIsAccepted(String premium) {
        assertDoesNotThrow(() -> new DeviationRule.NewPed(
                TUESDAY_NOON, List.of(), Map.of("Iota", new BigDecimal(premium))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0300001", "-0.0300001"})
    void premiumBeyondTheCapIsInvalidInput(String premium) {
        var failure = assertThrows(ObsiException.class, () -> new DeviationRule.NewPed(
                TUESDAY_NOON, List.of(), Map.of("Iota", new BigDecimal(premium))));
        assertEquals(FailureReason.INVALID_NEW_PED_INPUT, failure.reason());
        assertEquals("approvedPremiums.Iota is outside [-0.03, 0.03]", failure.detail().orElseThrow());
    }

    @Test
    void nullArgumentsThrow() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new DeviationRule.NewPed(null, List.of(), Map.of())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new DeviationRule.NewPed(TUESDAY_NOON, null, Map.of())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new DeviationRule.NewPed(TUESDAY_NOON, List.of(), null)));
    }
}
