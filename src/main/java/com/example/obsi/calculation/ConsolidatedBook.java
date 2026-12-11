package com.example.obsi.calculation;

import java.util.List;

record ConsolidatedBook(List<Level> bids, List<Level> asks) {

    ConsolidatedBook {
        bids = List.copyOf(bids);
        asks = List.copyOf(asks);
    }
}
