package com.example.obsi.calculation;

import static com.example.obsi.calculation.TestData.tree;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

class ObsiExceptionTest {

    @Test
    void keepsTheCause() {
        var parsingFailure = assertThrows(JacksonException.class, () -> tree("{"));
        var failure = new ObsiException(FailureReason.MALFORMED_INPUT, "unexpected end of input", parsingFailure);
        assertSame(parsingFailure, failure.getCause());
    }
}
