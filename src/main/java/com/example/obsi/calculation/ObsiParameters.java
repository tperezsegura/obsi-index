package com.example.obsi.calculation;

import java.math.BigDecimal;

final class ObsiParameters {

    static final BigDecimal PED_LIMIT_PERCENT = BigDecimal.valueOf(5);
    static final BigDecimal MID_SPREAD_CUTOFF = new BigDecimal("0.005");
    static final BigDecimal SPACING = BigDecimal.ONE;
    static final double LAMBDA_DEPTH_FACTOR = 0.3;
    static final int PUBLISHED_SCALE = 2;

    private ObsiParameters() {
    }
}
