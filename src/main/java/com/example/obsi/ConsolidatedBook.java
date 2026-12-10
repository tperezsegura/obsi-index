package com.example.obsi;

import java.util.List;

public record ConsolidatedBook(List<Level> bids, List<Level> asks) {
}
