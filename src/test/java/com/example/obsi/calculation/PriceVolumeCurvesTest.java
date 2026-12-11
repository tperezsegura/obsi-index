package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.SAMPLE_CURVES;
import static com.example.obsi.calculation.TestData.curves;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PriceVolumeCurvesTest {

    @Test
    void spacingIsOne() {
        assertValue("1", PriceVolumeCurves.SPACING);
    }

    @Test
    void cumulativeSizeEqualToVPicksThatLevel() {
        assertValue("100.0", SAMPLE_CURVES.bidPV(v("2")));
    }

    @Test
    void cumulativeSizeJustBelowVMovesToNextLevel() {
        assertValue("100.6", SAMPLE_CURVES.askPV(v("2")));
    }

    @Test
    void spacedCurveUsesCeilingOfV() {
        assertValue("100.4", SAMPLE_CURVES.unspacedAskPV(v("1.5")));
        assertValue("100.6", SAMPLE_CURVES.askPV(v("1.5")));
        assertEquals(0, SAMPLE_CURVES.askPV(v("2")).orElseThrow().compareTo(SAMPLE_CURVES.askPV(v("1.5")).orElseThrow()));
    }

    @Test
    void vBeyondTotalDepthIsUndefined() {
        assertTrue(SAMPLE_CURVES.askPV(v("13")).isEmpty());
        assertTrue(SAMPLE_CURVES.bidPV(v("13")).isEmpty());
        assertTrue(SAMPLE_CURVES.midPV(v("13")).isEmpty());
    }

    @Test
    void vEqualToTotalDepthIsUndefinedOnceSpaced() {
        assertValue("102.1", SAMPLE_CURVES.unspacedAskPV(v("12.3")));
        assertTrue(SAMPLE_CURVES.askPV(v("12.3")).isEmpty());
    }

    @Test
    void midIsUndefinedWhenOnlyOneSideIsDefined() {
        var curves = curves(side("99/2"), side("101/5"));
        assertValue("101", curves.askPV(v("3")));
        assertTrue(curves.bidPV(v("3")).isEmpty());
        assertTrue(curves.midPV(v("3")).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.0", "-0.5", "-1"})
    void nonPositiveVThrows(String value) {
        var v = v(value);
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> SAMPLE_CURVES.unspacedAskPV(v)),
                () -> assertThrows(IllegalArgumentException.class, () -> SAMPLE_CURVES.unspacedBidPV(v)),
                () -> assertThrows(IllegalArgumentException.class, () -> SAMPLE_CURVES.askPV(v)),
                () -> assertThrows(IllegalArgumentException.class, () -> SAMPLE_CURVES.bidPV(v)),
                () -> assertThrows(IllegalArgumentException.class, () -> SAMPLE_CURVES.midPV(v)));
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
        assertValue(ask, SAMPLE_CURVES.askPV(v(v)));
        assertValue(bid, SAMPLE_CURVES.bidPV(v(v)));
        assertValue(mid, SAMPLE_CURVES.midPV(v(v)));
    }

    private static BigDecimal v(String value) {
        return new BigDecimal(value);
    }
}
