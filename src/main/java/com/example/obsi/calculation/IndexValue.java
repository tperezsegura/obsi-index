package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class IndexValue {

    static final double LAMBDA_DEPTH_FACTOR = 0.3;
    static final int PUBLISHED_SCALE = 2;

    record Result(BigDecimal unrounded, BigDecimal published) {
    }

    private IndexValue() {
    }

    static Result compute(PriceVolumeCurves curves, BigDecimal utilizedDepth) {
        if (utilizedDepth.signum() <= 0) {
            throw new IllegalArgumentException("utilized depth must be positive, got " + utilizedDepth);
        }
        double lambda = 1.0 / (LAMBDA_DEPTH_FACTOR * utilizedDepth.doubleValue());
        var numerator = BigDecimal.ZERO;
        var normalization = BigDecimal.ZERO;
        for (var v = PriceVolumeCurves.SPACING; v.compareTo(utilizedDepth) <= 0;
                v = v.add(PriceVolumeCurves.SPACING)) {
            var sample = v;
            var mid = curves.midPV(sample).orElseThrow(
                    () -> new IllegalArgumentException("midPV undefined at v = " + sample));
            var weight = new BigDecimal(lambda * StrictMath.exp(-lambda * sample.doubleValue()));
            numerator = numerator.add(mid.multiply(weight));
            normalization = normalization.add(weight);
        }
        var unrounded = numerator.divide(normalization, MathContext.DECIMAL128);
        return new Result(unrounded, unrounded.setScale(PUBLISHED_SCALE, RoundingMode.HALF_UP));
    }
}
