package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Set;

final class ObsiParameters {

    static final BigDecimal PED_LIMIT_PERCENT = BigDecimal.valueOf(5);
    static final BigDecimal MID_SPREAD_CUTOFF = new BigDecimal("0.005");
    static final BigDecimal SPACING = BigDecimal.ONE;
    static final double LAMBDA_DEPTH_FACTOR = 0.3;
    static final int PUBLISHED_SCALE = 2;

    static final BigDecimal UNLOCK_LIMIT_PERCENT = new BigDecimal("1.5");
    static final BigDecimal WEEKEND_LIMIT_PERCENT = BigDecimal.valueOf(5);
    static final BigDecimal WEEKDAY_LIMIT_PERCENT = BigDecimal.valueOf(3);
    static final Duration UNLOCK_WINDOW = Duration.ofHours(48);
    static final Set<DayOfWeek> WEEKEND_DAYS = Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
    static final BigDecimal PREMIUM_CAP = new BigDecimal("0.03");
    static final MathContext ADJUSTED_MID_PRECISION = MathContext.DECIMAL128;

    private ObsiParameters() {
    }
}
