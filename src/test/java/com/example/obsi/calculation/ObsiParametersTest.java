package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.MathContext;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ObsiParametersTest {

    @Test
    void matchTheFixedParametersOfMethodologySection7() {
        assertAll(
                () -> assertValue("5", ObsiParameters.PED_LIMIT_PERCENT),
                () -> assertValue("0.005", ObsiParameters.MID_SPREAD_CUTOFF),
                () -> assertValue("1", ObsiParameters.SPACING),
                () -> assertEquals(0.3, ObsiParameters.LAMBDA_DEPTH_FACTOR),
                () -> assertEquals(2, ObsiParameters.PUBLISHED_SCALE));
    }

    @Test
    void matchTheNewPedProposal() {
        assertAll(
                () -> assertValue("1.5", ObsiParameters.UNLOCK_LIMIT_PERCENT),
                () -> assertValue("5", ObsiParameters.WEEKEND_LIMIT_PERCENT),
                () -> assertValue("3", ObsiParameters.WEEKDAY_LIMIT_PERCENT),
                () -> assertEquals(Duration.ofHours(48), ObsiParameters.UNLOCK_WINDOW),
                () -> assertEquals(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), ObsiParameters.WEEKEND_DAYS),
                () -> assertValue("0.03", ObsiParameters.PREMIUM_CAP),
                () -> assertEquals(MathContext.DECIMAL128, ObsiParameters.ADJUSTED_MID_PRECISION));
    }
}
