package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class IndexValue {

    record Result(BigDecimal unrounded, BigDecimal published) {
    }

    private IndexValue() {
    }

    static Result compute(PriceVolumeCurves curves, BigDecimal utilizedDepth) {
        if (utilizedDepth.signum() <= 0) {
            throw new IllegalArgumentException("utilized depth must be positive, got " + utilizedDepth);
        }
        var unrounded = weightedMeanOfMid(curves, utilizedDepth);
        return new Result(unrounded, publish(unrounded));
    }

    private static BigDecimal weightedMeanOfMid(PriceVolumeCurves curves, BigDecimal utilizedDepth) {
        double lambda = lambda(utilizedDepth);
        var numerator = BigDecimal.ZERO;
        var normalization = BigDecimal.ZERO;
        for (var v = ObsiParameters.SPACING; v.compareTo(utilizedDepth) <= 0;
                v = v.add(ObsiParameters.SPACING)) {
            var weight = weight(lambda, v);
            numerator = numerator.add(requireMidPV(curves, v).multiply(weight));
            normalization = normalization.add(weight);
        }
        return numerator.divide(normalization, MathContext.DECIMAL128);
    }

    private static BigDecimal publish(BigDecimal unrounded) {
        return unrounded.setScale(ObsiParameters.PUBLISHED_SCALE, RoundingMode.HALF_UP);
    }

    private static double lambda(BigDecimal utilizedDepth) {
        return 1.0 / (ObsiParameters.LAMBDA_DEPTH_FACTOR * utilizedDepth.doubleValue());
    }

    private static BigDecimal weight(double lambda, BigDecimal v) {
        return new BigDecimal(lambda * StrictMath.exp(-lambda * v.doubleValue()));
    }

    private static BigDecimal requireMidPV(PriceVolumeCurves curves, BigDecimal v) {
        return curves.midPV(v).orElseThrow(() -> new IllegalArgumentException("midPV undefined at v = " + v));
    }
}
