package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ObsiParametersTest {

    @Test
    void pedLimitIsFivePercent() {
        assertValue("5", ObsiParameters.PED_LIMIT_PERCENT);
    }

    @Test
    void midSpreadCutoffIsHalfPercent() {
        assertValue("0.005", ObsiParameters.MID_SPREAD_CUTOFF);
    }

    @Test
    void spacingIsOne() {
        assertValue("1", ObsiParameters.SPACING);
    }

    @Test
    void lambdaDepthFactorIsPointThree() {
        assertEquals(0.3, ObsiParameters.LAMBDA_DEPTH_FACTOR);
    }

    @Test
    void publishedScaleIsTwoDecimals() {
        assertEquals(2, ObsiParameters.PUBLISHED_SCALE);
    }
}
