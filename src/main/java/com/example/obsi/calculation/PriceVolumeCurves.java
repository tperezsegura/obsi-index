package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

final class PriceVolumeCurves {

    static final BigDecimal SPACING = BigDecimal.ONE;

    private final List<Level> bids;
    private final List<Level> asks;

    PriceVolumeCurves(ConsolidatedBook book) {
        this.bids = book.bids();
        this.asks = book.asks();
    }

    Optional<BigDecimal> unspacedAskPV(BigDecimal v) {
        return levelReaching(asks, v);
    }

    Optional<BigDecimal> unspacedBidPV(BigDecimal v) {
        return levelReaching(bids, v);
    }

    Optional<BigDecimal> askPV(BigDecimal v) {
        return unspacedAskPV(spaced(v));
    }

    Optional<BigDecimal> bidPV(BigDecimal v) {
        return unspacedBidPV(spaced(v));
    }

    Optional<BigDecimal> midPV(BigDecimal v) {
        var ask = askPV(v);
        var bid = bidPV(v);
        if (ask.isEmpty() || bid.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ask.get().add(bid.get()).divide(BigDecimal.TWO));
    }

    private static BigDecimal spaced(BigDecimal v) {
        requirePositive(v);
        return v.divide(SPACING, 0, RoundingMode.CEILING).multiply(SPACING);
    }

    private static Optional<BigDecimal> levelReaching(List<Level> side, BigDecimal v) {
        requirePositive(v);
        var cumulative = BigDecimal.ZERO;
        for (var level : side) {
            cumulative = cumulative.add(level.size());
            if (cumulative.compareTo(v) >= 0) {
                return Optional.of(level.price());
            }
        }
        return Optional.empty();
    }

    private static void requirePositive(BigDecimal v) {
        if (v.signum() <= 0) {
            throw new IllegalArgumentException("v must be positive, got " + v);
        }
    }
}
