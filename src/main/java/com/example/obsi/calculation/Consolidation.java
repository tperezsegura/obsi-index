package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Function;

final class Consolidation {

    private Consolidation() {
    }

    static ConsolidatedBook consolidate(List<Book> books) {
        if (books.isEmpty()) {
            throw new IllegalArgumentException("no books to consolidate");
        }
        return new ConsolidatedBook(
                merge(books, Book::bids, Comparator.reverseOrder()),
                merge(books, Book::asks, Comparator.naturalOrder()));
    }

    private static List<Level> merge(
            List<Book> books, Function<Book, List<Level>> side, Comparator<BigDecimal> order) {
        var sizes = new TreeMap<BigDecimal, BigDecimal>(order);
        for (var book : books) {
            for (var level : side.apply(book)) {
                sizes.merge(level.price(), level.size(), BigDecimal::add);
            }
        }
        return sizes.entrySet().stream()
                .map(entry -> new Level(entry.getKey(), entry.getValue()))
                .toList();
    }
}
