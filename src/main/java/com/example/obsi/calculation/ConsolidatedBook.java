package com.example.obsi.calculation;

import java.util.List;

public record ConsolidatedBook(List<Level> bids, List<Level> asks) {

    public ConsolidatedBook {
        bids = List.copyOf(bids);
        asks = List.copyOf(asks);
    }
}
