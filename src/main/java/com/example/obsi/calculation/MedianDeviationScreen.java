package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class MedianDeviationScreen implements DeviationScreen {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal limitPercent;
    private final Map<String, BigDecimal> premiums;

    MedianDeviationScreen(BigDecimal limitPercent, Map<String, BigDecimal> premiums) {
        this.limitPercent = limitPercent;
        this.premiums = Map.copyOf(premiums);
    }

    static MedianDeviationScreen baseline() {
        return new MedianDeviationScreen(ObsiParameters.PED_LIMIT_PERCENT, Map.of());
    }

    static MedianDeviationScreen forRule(DeviationRule.NewPed rule) {
        var limitPercent = NewPedLimit.at(rule.calculationTime(), rule.unlockStartTimes());
        return new MedianDeviationScreen(limitPercent, rule.approvedPremiums());
    }

    @Override
    public Result apply(List<Book> books) {
        if (books.isEmpty()) {
            return new Result(List.of(), List.of());
        }
        var median = median(books.stream().map(this::adjustedMidOf).toList());
        var partitions = books.stream()
                .collect(Collectors.partitioningBy(book -> deviatesTooFar(adjustedMidOf(book), median)));
        return new Result(partitions.get(false), partitions.get(true));
    }

    private BigDecimal adjustedMidOf(Book book) {
        return adjustedMid(book.mid(), premiums.getOrDefault(book.exchange(), BigDecimal.ZERO));
    }

    static BigDecimal adjustedMid(BigDecimal mid, BigDecimal premium) {
        if (premium.signum() == 0) {
            return mid;
        }
        return mid.divide(BigDecimal.ONE.add(premium), ObsiParameters.ADJUSTED_MID_PRECISION);
    }

    private boolean deviatesTooFar(BigDecimal mid, BigDecimal median) {
        var deviationTimesHundred = mid.subtract(median).abs().multiply(HUNDRED);
        return deviationTimesHundred.compareTo(limitPercent.multiply(median)) > 0;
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
