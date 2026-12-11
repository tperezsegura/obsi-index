package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Optional;

final class UtilizedDepth {

    private static final BigDecimal CUTOFF_FACTOR = BigDecimal.ONE.add(ObsiParameters.MID_SPREAD_CUTOFF);

    private UtilizedDepth() {
    }

    static BigDecimal of(PriceVolumeCurves curves) {
        BigDecimal utilized = null;
        var v = ObsiParameters.SPACING;
        var current = withinCutoff(curves, v);
        while (current.isPresent()) {
            var nextV = v.add(ObsiParameters.SPACING);
            var next = withinCutoff(curves, nextV);
            if (next.isEmpty()) {
                break;
            }
            if (current.get() && !next.get()) {
                utilized = v;
            }
            v = nextV;
            current = next;
        }
        if (utilized == null) {
            throw new CalculationException(FailureReason.NO_UTILIZED_DEPTH);
        }
        return utilized;
    }

    private static Optional<Boolean> withinCutoff(PriceVolumeCurves curves, BigDecimal v) {
        var ask = curves.askPV(v);
        var mid = curves.midPV(v);
        if (ask.isEmpty() || mid.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ask.get().compareTo(CUTOFF_FACTOR.multiply(mid.get())) <= 0);
    }
}
