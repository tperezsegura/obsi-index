package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.SAMPLE_CURVES;
import static com.example.obsi.calculation.TestData.curves;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class IndexValueTest {

    @Test
    void constants() {
        assertEquals(0.3, IndexValue.LAMBDA_DEPTH_FACTOR);
        assertEquals(2, IndexValue.PUBLISHED_SCALE);
    }

    @Test
    void utilizedDepthOneGivesExactlyFirstMid() {
        var result = IndexValue.compute(SAMPLE_CURVES, new BigDecimal("1"));
        assertValue("100.2", result.unrounded());
        assertValue("100.20", result.published());
        assertEquals(2, result.published().scale());
    }

    @ParameterizedTest
    @MethodSource("depthsOneToSixty")
    void equalMidsAtHalfUpTiePublishRoundedUp(int utilizedDepth) {
        var flat = curves(side("100.0/60"), side("100.45/60"));
        var result = IndexValue.compute(flat, BigDecimal.valueOf(utilizedDepth));
        assertValue("100.225", result.unrounded());
        assertValue("100.23", result.published());
    }

    @Test
    void sampleWithUtilizedDepthFour() {
        var result = IndexValue.compute(SAMPLE_CURVES, new BigDecimal("4"));
        var error = result.unrounded().subtract(new BigDecimal("100.2254812795646")).abs();
        assertTrue(error.compareTo(new BigDecimal("1e-10")) <= 0,
                () -> "unrounded " + result.unrounded() + " is off by " + error);
        assertValue("100.23", result.published());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.0", "-1"})
    void nonPositiveUtilizedDepthThrows(String utilizedDepth) {
        var depth = new BigDecimal(utilizedDepth);
        assertThrows(IllegalArgumentException.class, () -> IndexValue.compute(SAMPLE_CURVES, depth));
    }

    @Test
    void undefinedMidAtOrBelowUtilizedDepthThrows() {
        var shallow = curves(side("100.0/2"), side("100.4/2"));
        assertThrows(IllegalArgumentException.class, () -> IndexValue.compute(shallow, new BigDecimal("3")));
    }

    static IntStream depthsOneToSixty() {
        return IntStream.rangeClosed(1, 60);
    }
}
