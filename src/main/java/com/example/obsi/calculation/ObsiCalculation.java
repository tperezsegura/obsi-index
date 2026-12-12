package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class ObsiCalculation {

    private static final DeviationScreen BASELINE_SCREEN = MedianDeviationScreen.baseline();

    public record CalculationResult(BigDecimal value, BigDecimal utilizedDepth, List<String> excludedExchanges) {

        public CalculationResult {
            excludedExchanges = List.copyOf(excludedExchanges);
        }
    }

    private record Constituents(List<Book> kept, List<String> excludedExchanges) {

        Constituents {
            kept = List.copyOf(kept);
            excludedExchanges = List.copyOf(excludedExchanges);
        }
    }

    private ObsiCalculation() {
    }

    public static CalculationResult calculate(BooksInput books, DeviationRule deviationRule) {
        return calculate(books, screenFor(deviationRule));
    }

    private static DeviationScreen screenFor(DeviationRule deviationRule) {
        return switch (deviationRule) {
            case DeviationRule.Baseline _ -> BASELINE_SCREEN;
            case DeviationRule.NewPed newPed -> MedianDeviationScreen.forRule(newPed);
        };
    }

    static CalculationResult calculate(BooksInput books, DeviationScreen deviationScreen) {
        var screened = screenBooks(books);
        requireUniqueNames(screened);
        var constituents = applyDeviationScreen(screened, deviationScreen);
        return computeIndex(constituents);
    }

    private static List<BookScreen.Result> screenBooks(BooksInput books) {
        var array = books.array();
        return IntStream.range(0, array.size())
                .mapToObj(index -> BookScreen.screen(array.get(index), index, books.duplicationAt(index)))
                .toList();
    }

    private static void requireUniqueNames(List<BookScreen.Result> screened) {
        var names = new HashSet<String>();
        for (var result : screened) {
            var name = exchangeName(result);
            if (name.isPresent() && !names.add(name.get())) {
                throw new ObsiException(FailureReason.DUPLICATE_EXCHANGE, name.get());
            }
        }
    }

    private static Optional<String> exchangeName(BookScreen.Result result) {
        return switch (result) {
            case BookScreen.Accepted(var book) -> Optional.of(book.exchange());
            case BookScreen.NamedExclusion(var exchange) -> Optional.of(exchange);
            case BookScreen.UnnamedExclusion _ -> Optional.empty();
        };
    }

    private static Constituents applyDeviationScreen(
            List<BookScreen.Result> screened, DeviationScreen deviationScreen) {
        var accepted = requireSurvivors(acceptedBooks(screened));
        var deviation = deviationScreen.apply(accepted);
        requireEachBookOnce(accepted, deviation);
        var kept = requireSurvivors(deviation.kept());
        return new Constituents(kept, excludedExchanges(screened, deviation.excluded()));
    }

    private static void requireEachBookOnce(List<Book> given, DeviationScreen.Result deviation) {
        var returned = Stream.concat(deviation.kept().stream(), deviation.excluded().stream()).toList();
        if (returned.size() != given.size() || !Set.copyOf(returned).equals(Set.copyOf(given))) {
            throw new IllegalArgumentException(
                    "deviation screen must return each given book exactly once, as kept or excluded; given "
                            + given.size() + " books, returned " + returned.size());
        }
    }

    private static List<Book> requireSurvivors(List<Book> books) {
        if (books.isEmpty()) {
            throw new ObsiException(FailureReason.NO_BOOK_SURVIVES);
        }
        return books;
    }

    private static List<Book> acceptedBooks(List<BookScreen.Result> screened) {
        return screened.stream()
                .flatMap(result -> acceptedBook(result).stream())
                .toList();
    }

    private static Optional<Book> acceptedBook(BookScreen.Result result) {
        return switch (result) {
            case BookScreen.Accepted(var book) -> Optional.of(book);
            case BookScreen.Excluded _ -> Optional.empty();
        };
    }

    private static List<String> excludedExchanges(List<BookScreen.Result> screened, List<Book> pedExcluded) {
        var pedExcludedNames = pedExcluded.stream().map(Book::exchange).collect(Collectors.toUnmodifiableSet());
        return screened.stream()
                .flatMap(result -> exclusionLabel(result, pedExcludedNames).stream())
                .toList();
    }

    private static Optional<String> exclusionLabel(BookScreen.Result result, Set<String> pedExcludedNames) {
        return switch (result) {
            case BookScreen.Excluded structural -> Optional.of(structural.label());
            case BookScreen.Accepted(var book) -> Optional.of(book.exchange()).filter(pedExcludedNames::contains);
        };
    }

    private static CalculationResult computeIndex(Constituents constituents) {
        var uncrossedBook = Uncrossing.uncross(Consolidation.consolidate(constituents.kept()));
        var curves = new PriceVolumeCurves(uncrossedBook);
        var utilizedDepth = UtilizedDepth.compute(curves);
        var indexValue = IndexValue.compute(curves, utilizedDepth);
        return new CalculationResult(indexValue.published(), utilizedDepth, constituents.excludedExchanges());
    }
}
