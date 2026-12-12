package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class NewPedDeviationScreen implements DeviationScreen {

    private final BigDecimal limitPercent;
    private final Map<String, BigDecimal> premiums;

    NewPedDeviationScreen(BigDecimal limitPercent, Map<String, BigDecimal> premiums) {
        this.limitPercent = limitPercent;
        this.premiums = Map.copyOf(premiums);
    }

    static NewPedDeviationScreen forRule(DeviationRule.NewPed rule) {
        var limitPercent = NewPedLimit.at(rule.calculationTime(), rule.unlockStartTimes());
        return new NewPedDeviationScreen(limitPercent, rule.approvedPremiums());
    }

    @Override
    public Result apply(List<Book> books) {
        if (books.isEmpty()) {
            return new Result(List.of(), List.of());
        }
        var median = BaselineDeviationScreen.median(books.stream().map(this::adjustedMidOf).toList());
        var partitions = books.stream()
                .collect(Collectors.partitioningBy(book -> Deviation.exceeds(adjustedMidOf(book), median, limitPercent)));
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
}
