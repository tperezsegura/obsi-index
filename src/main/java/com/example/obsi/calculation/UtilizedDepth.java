package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Optional;

final class UtilizedDepth {

    private static final BigDecimal CUTOFF_FACTOR = BigDecimal.ONE.add(ObsiParameters.MID_SPREAD_CUTOFF);

    private enum Spread {
        WITHIN_CUTOFF,
        ABOVE_CUTOFF,
        UNDEFINED
    }

    private UtilizedDepth() {
    }

    static BigDecimal compute(PriceVolumeCurves curves) {
        Optional<BigDecimal> lastCrossing = Optional.empty();
        for (var v = ObsiParameters.SPACING; isDefinedHereAndNext(curves, v); v = next(v)) {
            if (crossesCutoff(curves, v)) {
                lastCrossing = Optional.of(v);
            }
        }
        return lastCrossing.orElseThrow(() -> new CalculationException(FailureReason.NO_UTILIZED_DEPTH));
    }

    private static boolean isDefinedHereAndNext(PriceVolumeCurves curves, BigDecimal v) {
        return spreadAt(curves, v) != Spread.UNDEFINED && spreadAt(curves, next(v)) != Spread.UNDEFINED;
    }

    private static boolean crossesCutoff(PriceVolumeCurves curves, BigDecimal v) {
        return spreadAt(curves, v) == Spread.WITHIN_CUTOFF && spreadAt(curves, next(v)) == Spread.ABOVE_CUTOFF;
    }

    private static Spread spreadAt(PriceVolumeCurves curves, BigDecimal v) {
        var ask = curves.askPV(v);
        var mid = curves.midPV(v);
        if (ask.isEmpty() || mid.isEmpty()) {
            return Spread.UNDEFINED;
        }
        return ask.get().compareTo(CUTOFF_FACTOR.multiply(mid.get())) <= 0
                ? Spread.WITHIN_CUTOFF
                : Spread.ABOVE_CUTOFF;
    }

    private static BigDecimal next(BigDecimal v) {
        return v.add(ObsiParameters.SPACING);
    }
}
