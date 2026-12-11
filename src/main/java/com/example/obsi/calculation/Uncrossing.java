package com.example.obsi.calculation;

import java.util.ArrayDeque;
import java.util.List;

final class Uncrossing {

    private Uncrossing() {
    }

    static ConsolidatedBook uncross(ConsolidatedBook book) {
        var bids = new ArrayDeque<>(book.bids());
        var asks = new ArrayDeque<>(book.asks());
        while (!bids.isEmpty() && !asks.isEmpty()
                && bids.peekFirst().price().compareTo(asks.peekFirst().price()) >= 0) {
            var bid = bids.pollFirst();
            var ask = asks.pollFirst();
            var filled = bid.size().min(ask.size());
            var bidRest = bid.size().subtract(filled);
            var askRest = ask.size().subtract(filled);
            if (bidRest.signum() != 0) {
                bids.addFirst(new Level(bid.price(), bidRest));
            }
            if (askRest.signum() != 0) {
                asks.addFirst(new Level(ask.price(), askRest));
            }
        }
        if (bids.isEmpty() || asks.isEmpty()) {
            throw new CalculationException(FailureReason.UNCROSSING_EXHAUSTED);
        }
        return new ConsolidatedBook(List.copyOf(bids), List.copyOf(asks));
    }
}
