package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

record Book(String exchange, List<Level> bids, List<Level> asks) {

    Book {
        bids = List.copyOf(bids);
        asks = List.copyOf(asks);
    }

    BigDecimal bestBid() {
        return bids.stream().map(Level::price).max(Comparator.naturalOrder()).orElseThrow();
    }

    BigDecimal bestAsk() {
        return asks.stream().map(Level::price).min(Comparator.naturalOrder()).orElseThrow();
    }

    BigDecimal mid() {
        return bestBid().add(bestAsk()).divide(BigDecimal.TWO);
    }
}
