package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.MathContext;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Set;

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

    // --new-ped

    @Test
    void unlockLimitIsOneAndAHalfPercent() {
        assertValue("1.5", ObsiParameters.UNLOCK_LIMIT_PERCENT);
    }

    @Test
    void weekendLimitIsFivePercent() {
        assertValue("5", ObsiParameters.WEEKEND_LIMIT_PERCENT);
    }

    @Test
    void weekdayLimitIsThreePercent() {
        assertValue("3", ObsiParameters.WEEKDAY_LIMIT_PERCENT);
    }

    @Test
    void unlockWindowIsFortyEightHours() {
        assertEquals(Duration.ofHours(48), ObsiParameters.UNLOCK_WINDOW);
    }

    @Test
    void weekendIsSaturdayAndSunday() {
        assertEquals(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), ObsiParameters.WEEKEND_DAYS);
    }

    @Test
    void premiumCapIsThreePercent() {
        assertValue("0.03", ObsiParameters.PREMIUM_CAP);
    }

    @Test
    void adjustedMidPrecisionIsDecimal128() {
        assertEquals(MathContext.DECIMAL128, ObsiParameters.ADJUSTED_MID_PRECISION);
    }
}
