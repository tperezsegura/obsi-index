package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

public record Book(String exchange, List<Level> bids, List<Level> asks) {

    public Book {
        bids = List.copyOf(bids);
        asks = List.copyOf(asks);
    }

    public BigDecimal bestBid() {
        return bids.stream().map(Level::price).max(Comparator.naturalOrder()).orElseThrow();
    }

    public BigDecimal bestAsk() {
        return asks.stream().map(Level::price).min(Comparator.naturalOrder()).orElseThrow();
    }

    public BigDecimal mid() {
        return bestBid().add(bestAsk()).divide(BigDecimal.TWO);
    }
}
