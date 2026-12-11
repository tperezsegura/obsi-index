package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static com.example.obsi.calculation.TestData.SAMPLE_CURVES;
import static com.example.obsi.calculation.TestData.curves;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UtilizedDepthTest {

    @Test
    void cutoffIsHalfPercent() {
        assertValue("0.005", UtilizedDepth.MID_SPREAD_CUTOFF);
    }

    @Test
    void sampleGivesFour() {
        assertValue("4", UtilizedDepth.of(SAMPLE_CURVES));
    }

    @Test
    void takesLargestCrossingOnUnorderedCurves() {
        var curves = curves(
                side("99.8/1", "99.7/1", "99.6/1", "99.5/1", "99.4/1", "99.3/1"),
                side("100.2/1", "101.0/1", "100.1/1", "101.2/1", "100.0/1", "101.5/1"));
        assertValue("5", UtilizedDepth.of(curves));
    }

    @Test
    void midSpreadExactlyAtCutoffCountsAsWithin() {
        var curves = curves(side("199/1", "198/1"), side("201/1", "202/1"));
        assertValue("1", UtilizedDepth.of(curves));
    }

    @Test
    void midSpreadExactlyAtCutoffAtNextSampleIsNotAbove() {
        assertNoUtilizedDepth(curves(side("199.5/1", "199/1"), side("200.5/1", "201/1")));
    }

    @Test
    void lastDefinedSampleIsNotACandidate() {
        assertNoUtilizedDepth(curves(side("99.9/1", "99.8/1"), side("100.1/1", "100.2/1")));
    }

    @Test
    void noCrossingBeforeCurvesEnd() {
        assertNoUtilizedDepth(curves(side("99/1", "98/1", "97/1"), side("101/1", "102/1", "103/1")));
    }

    @Test
    void depthForOnlyOneSample() {
        assertNoUtilizedDepth(curves(side("99.9/1.5"), side("100.1/1.5")));
    }

    @Test
    void depthForNoSample() {
        assertNoUtilizedDepth(curves(side("99.9/0.5"), side("100.1/0.5")));
    }

    private static void assertNoUtilizedDepth(PriceVolumeCurves curves) {
        var failure = assertThrows(CalculationException.class, () -> UtilizedDepth.of(curves));
        assertEquals(FailureReason.NO_UTILIZED_DEPTH, failure.reason());
    }
}
