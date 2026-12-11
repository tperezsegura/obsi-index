package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

final class Uncrossing {

    private Uncrossing() {
    }

    static ConsolidatedBook uncross(ConsolidatedBook book) {
        var bids = new ArrayDeque<>(book.bids());
        var asks = new ArrayDeque<>(book.asks());
        while (bestLevelsCross(bids, asks)) {
            fillBestLevels(bids, asks);
        }
        requireBothSides(bids, asks);
        return new ConsolidatedBook(List.copyOf(bids), List.copyOf(asks));
    }

    private static boolean bestLevelsCross(Deque<Level> bids, Deque<Level> asks) {
        return !bids.isEmpty() && !asks.isEmpty()
                && bids.peekFirst().price().compareTo(asks.peekFirst().price()) >= 0;
    }

    private static void fillBestLevels(Deque<Level> bids, Deque<Level> asks) {
        var bid = bids.pollFirst();
        var ask = asks.pollFirst();
        var filled = bid.size().min(ask.size());
        residual(bid, filled).ifPresent(bids::addFirst);
        residual(ask, filled).ifPresent(asks::addFirst);
    }

    private static Optional<Level> residual(Level level, BigDecimal filled) {
        var remaining = level.size().subtract(filled);
        return remaining.signum() == 0 ? Optional.empty() : Optional.of(new Level(level.price(), remaining));
    }

    private static void requireBothSides(Deque<Level> bids, Deque<Level> asks) {
        if (bids.isEmpty() || asks.isEmpty()) {
            throw new CalculationException(FailureReason.UNCROSSING_EXHAUSTED);
        }
    }
}
