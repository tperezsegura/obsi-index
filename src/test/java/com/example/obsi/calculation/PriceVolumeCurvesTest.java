package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PriceVolumeCurvesTest {

    private static final PriceVolumeCurves SAMPLE = new PriceVolumeCurves(new ConsolidatedBook(
            side("100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0"),
            side("100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0")));

    @Test
    void spacingIsOne() {
        assertValue("1", PriceVolumeCurves.SPACING);
    }

    @Test
    void cumulativeSizeEqualToVPicksThatLevel() {
        assertValue("100.0", SAMPLE.bidPV(v("2")));
    }

    @Test
    void cumulativeSizeJustBelowVMovesToNextLevel() {
        assertValue("100.6", SAMPLE.askPV(v("2")));
    }

    @Test
    void spacedCurveUsesCeilingOfV() {
        assertValue("100.4", SAMPLE.unspacedAskPV(v("1.5")));
        assertValue("100.6", SAMPLE.askPV(v("1.5")));
        assertEquals(0, SAMPLE.askPV(v("2")).orElseThrow().compareTo(SAMPLE.askPV(v("1.5")).orElseThrow()));
    }

    @Test
    void vBeyondTotalDepthIsUndefined() {
        assertTrue(SAMPLE.askPV(v("13")).isEmpty());
        assertTrue(SAMPLE.bidPV(v("13")).isEmpty());
        assertTrue(SAMPLE.midPV(v("13")).isEmpty());
    }

    @Test
    void vEqualToTotalDepthIsUndefinedOnceSpaced() {
        assertValue("102.1", SAMPLE.unspacedAskPV(v("12.3")));
        assertTrue(SAMPLE.askPV(v("12.3")).isEmpty());
    }

    @Test
    void midIsUndefinedWhenOnlyOneSideIsDefined() {
        var curves = new PriceVolumeCurves(new ConsolidatedBook(side("99/2"), side("101/5")));
        assertValue("101", curves.askPV(v("3")));
        assertTrue(curves.bidPV(v("3")).isEmpty());
        assertTrue(curves.midPV(v("3")).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.0", "-0.5", "-1"})
    void nonPositiveVThrows(String value) {
        var v = v(value);
        assertThrows(IllegalArgumentException.class, () -> SAMPLE.unspacedAskPV(v));
        assertThrows(IllegalArgumentException.class, () -> SAMPLE.unspacedBidPV(v));
        assertThrows(IllegalArgumentException.class, () -> SAMPLE.askPV(v));
        assertThrows(IllegalArgumentException.class, () -> SAMPLE.bidPV(v));
        assertThrows(IllegalArgumentException.class, () -> SAMPLE.midPV(v));
    }

    @ParameterizedTest
    @CsvSource({
            "1,  100.4, 100.0, 100.2",
            "2,  100.6, 100.0, 100.3",
            "3,  100.6, 99.8,  100.2",
            "4,  100.6, 99.8,  100.2",
            "5,  101.1, 99.1,  100.1",
            "6,  101.1, 99.1,  100.1",
            "7,  101.2, 99.0,  100.1",
            "8,  101.2, 99.0,  100.1",
            "9,  102.0, 98.1,  100.05",
            "10, 102.0, 98.1,  100.05",
            "11, 102.1, 98.0,  100.05",
            "12, 102.1, 98.0,  100.05"
    })
    void sampleCurves(String v, String ask, String bid, String mid) {
        assertValue(ask, SAMPLE.askPV(v(v)));
        assertValue(bid, SAMPLE.bidPV(v(v)));
        assertValue(mid, SAMPLE.midPV(v(v)));
    }

    private static BigDecimal v(String value) {
        return new BigDecimal(value);
    }

    private static List<Level> side(String... priceSlashSize) {
        return Arrays.stream(priceSlashSize).map(PriceVolumeCurvesTest::level).toList();
    }

    private static Level level(String priceSlashSize) {
        var parts = priceSlashSize.split("/");
        return new Level(new BigDecimal(parts[0]), new BigDecimal(parts[1]));
    }

    private static void assertValue(String expected, Optional<BigDecimal> actual) {
        assertTrue(actual.isPresent(), () -> "expected " + expected + ", got undefined");
        assertValue(expected, actual.get());
    }

    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }
}
