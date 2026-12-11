package com.example.obsi.calculation;

import java.util.List;

public record ConsolidatedBook(List<Level> bids, List<Level> asks) {
}
