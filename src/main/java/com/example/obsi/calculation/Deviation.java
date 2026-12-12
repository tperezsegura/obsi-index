package com.example.obsi.calculation;

import java.math.BigDecimal;

final class Deviation {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Deviation() {
    }

    static boolean exceeds(BigDecimal value, BigDecimal median, BigDecimal limitPercent) {
        var deviationTimesHundred = value.subtract(median).abs().multiply(HUNDRED);
        return deviationTimesHundred.compareTo(limitPercent.multiply(median)) > 0;
    }
}
