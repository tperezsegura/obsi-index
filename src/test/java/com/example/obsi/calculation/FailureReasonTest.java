package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FailureReasonTest {

    @ParameterizedTest
    @EnumSource(names = {
            "INVALID_ARGUMENTS", "UNREADABLE_INPUT", "MALFORMED_INPUT", "INVALID_CALCULATION_TIME", "DUPLICATE_EXCHANGE",
            "INVALID_NEW_PED_INPUT"
    })
    void inputErrors(FailureReason reason) {
        assertTrue(reason.isInputError());
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = {
            "INVALID_ARGUMENTS", "UNREADABLE_INPUT", "MALFORMED_INPUT", "INVALID_CALCULATION_TIME", "DUPLICATE_EXCHANGE",
            "INVALID_NEW_PED_INPUT"
    })
    void calculationFailures(FailureReason reason) {
        assertFalse(reason.isInputError());
    }
}
