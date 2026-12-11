package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

final class BaselineDeviationScreen implements DeviationScreen {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public Result apply(List<Book> books) {
        if (books.isEmpty()) {
            return new Result(List.of(), List.of());
        }
        var median = median(books.stream().map(Book::mid).toList());
        var partitions = books.stream()
                .collect(Collectors.partitioningBy(book -> deviatesTooFar(book, median)));
        var kept = partitions.get(false);
        var excluded = partitions.get(true);
        return new Result(List.copyOf(kept), List.copyOf(excluded));
    }

    private static boolean deviatesTooFar(Book book, BigDecimal median) {
        var deviationTimesHundred = book.mid().subtract(median).abs().multiply(HUNDRED);
        return deviationTimesHundred.compareTo(ObsiParameters.PED_LIMIT_PERCENT.multiply(median)) > 0;
    }

    static BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("median of no values");
        }
        var sorted = values.stream().sorted().toList();
        int count = sorted.size();
        if (count % 2 == 1) {
            return sorted.get(count / 2);
        }
        return sorted.get(count / 2 - 1).add(sorted.get(count / 2)).divide(BigDecimal.TWO);
    }
}
