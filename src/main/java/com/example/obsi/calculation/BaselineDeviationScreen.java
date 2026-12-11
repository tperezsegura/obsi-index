package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class BaselineDeviationScreen implements DeviationScreen {

    static final BigDecimal LIMIT_PERCENT = BigDecimal.valueOf(5);

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public Result apply(List<Book> books) {
        if (books.isEmpty()) {
            return new Result(List.of(), List.of());
        }
        var median = median(books.stream().map(Book::mid).toList());
        var limit = LIMIT_PERCENT.multiply(median);
        var kept = new ArrayList<Book>();
        var excluded = new ArrayList<Book>();
        for (var book : books) {
            var deviation = book.mid().subtract(median).abs().multiply(HUNDRED);
            (deviation.compareTo(limit) > 0 ? excluded : kept).add(book);
        }
        return new Result(List.copyOf(kept), List.copyOf(excluded));
    }

    static BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("median of no values");
        }
        var sorted = values.stream().sorted().toList();
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2)).divide(BigDecimal.TWO);
    }
}
