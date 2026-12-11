package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import tools.jackson.databind.JsonNode;

final class ObsiCalculation {

    record CalculationResult(BigDecimal value, BigDecimal utilizedDepth, List<String> excludedExchanges) {
    }

    private ObsiCalculation() {
    }

    static CalculationResult calculate(JsonNode books, DeviationScreen deviationScreen) {
        if (books == null || !books.isArray()) {
            throw new IllegalArgumentException("books must be a JSON array");
        }
        var accepted = new ArrayList<Book>();
        var indexByName = new HashMap<String, Integer>();
        var exclusionsByIndex = new TreeMap<Integer, String>();
        var names = new HashSet<String>();
        for (int i = 0; i < books.size(); i++) {
            switch (BookScreen.screen(books.get(i), i)) {
                case BookScreen.Accepted(var book) -> {
                    requireUnique(names, book.exchange());
                    accepted.add(book);
                    indexByName.put(book.exchange(), i);
                }
                case BookScreen.Excluded excluded -> {
                    excluded.exchange().ifPresent(name -> requireUnique(names, name));
                    exclusionsByIndex.put(excluded.index(), excluded.label());
                }
            }
        }

        if (accepted.isEmpty()) {
            throw new CalculationException(FailureReason.NO_BOOK_SURVIVES);
        }
        var deviation = deviationScreen.apply(List.copyOf(accepted));
        for (var book : deviation.excluded()) {
            exclusionsByIndex.put(indexByName.get(book.exchange()), book.exchange());
        }
        if (deviation.kept().isEmpty()) {
            throw new CalculationException(FailureReason.NO_BOOK_SURVIVES);
        }

        var curves = new PriceVolumeCurves(Uncrossing.uncross(Consolidation.consolidate(deviation.kept())));
        var utilizedDepth = UtilizedDepth.of(curves);
        var index = IndexValue.compute(curves, utilizedDepth);
        return new CalculationResult(index.published(), utilizedDepth, List.copyOf(exclusionsByIndex.values()));
    }

    private static void requireUnique(Set<String> names, String name) {
        if (!names.add(name)) {
            throw new CalculationException(FailureReason.DUPLICATE_EXCHANGE, name);
        }
    }
}
