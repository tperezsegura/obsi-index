package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class IndexValueTest {

    private static final PriceVolumeCurves SAMPLE = curves(
            side("100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0"),
            side("100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0"));

    @Test
    void constants() {
        assertEquals(0.3, IndexValue.LAMBDA_DEPTH_FACTOR);
        assertEquals(2, IndexValue.PUBLISHED_SCALE);
    }

    @Test
    void utilizedDepthOneGivesExactlyFirstMid() {
        var result = IndexValue.compute(SAMPLE, new BigDecimal("1"));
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
        var result = IndexValue.compute(SAMPLE, new BigDecimal("4"));
        var error = result.unrounded().subtract(new BigDecimal("100.2254812795646")).abs();
        assertTrue(error.compareTo(new BigDecimal("1e-10")) <= 0,
                () -> "unrounded " + result.unrounded() + " is off by " + error);
        assertValue("100.23", result.published());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.0", "-1"})
    void nonPositiveUtilizedDepthThrows(String utilizedDepth) {
        var depth = new BigDecimal(utilizedDepth);
        assertThrows(IllegalArgumentException.class, () -> IndexValue.compute(SAMPLE, depth));
    }

    @Test
    void undefinedMidAtOrBelowUtilizedDepthThrows() {
        var shallow = curves(side("100.0/2"), side("100.4/2"));
        assertThrows(IllegalArgumentException.class, () -> IndexValue.compute(shallow, new BigDecimal("3")));
    }

    static IntStream depthsOneToSixty() {
        return IntStream.rangeClosed(1, 60);
    }

    private static PriceVolumeCurves curves(List<Level> bids, List<Level> asks) {
        return new PriceVolumeCurves(new ConsolidatedBook(bids, asks));
    }

    private static List<Level> side(String... priceSlashSize) {
        return Arrays.stream(priceSlashSize).map(IndexValueTest::level).toList();
    }

    private static Level level(String priceSlashSize) {
        var parts = priceSlashSize.split("/");
        return new Level(new BigDecimal(parts[0]), new BigDecimal(parts[1]));
    }

    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }
}
