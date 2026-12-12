package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NewPedDeviationScreenTest {

    private static final BigDecimal THREE_PERCENT = new BigDecimal("3");

    // limit edges

    @Test
    void bookExactlyAtTheLimitIsKept() {
        var result = screen(Map.of(), withMid("A", "100"), withMid("B", "100"), withMid("C", "103"));
        assertNames(result.kept(), "A", "B", "C");
        assertNames(result.excluded());
    }

    @Test
    void bookJustAboveTheLimitIsExcluded() {
        var result = screen(Map.of(), withMid("A", "100"), withMid("B", "100"), withMid("C", "103.000001"));
        assertNames(result.kept(), "A", "B");
        assertNames(result.excluded(), "C");
    }

    @Test
    void lowerLimitExcludesWhatThreePercentKeeps() {
        var screen = new NewPedDeviationScreen(new BigDecimal("1.5"), Map.of());
        var result = screen.apply(List.of(withMid("A", "100"), withMid("B", "100"), withMid("C", "102")));
        assertNames(result.excluded(), "C");
    }

    // adjusted mid

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-0.000"})
    void zeroPremiumLeavesTheMidUnchanged(String premium) {
        var mid = new BigDecimal("100.25");
        assertSame(mid, NewPedDeviationScreen.adjustedMid(mid, new BigDecimal(premium)));
    }

    @Test
    void positivePremiumDividesToDecimal128() {
        assertValue("102.0588235294117647058823529411765",
                NewPedDeviationScreen.adjustedMid(new BigDecimal("104.1"), new BigDecimal("0.02")));
    }

    @Test
    void negativePremiumDivides() {
        assertValue("100", NewPedDeviationScreen.adjustedMid(new BigDecimal("98"), new BigDecimal("-0.02")));
    }

    // premiums in the screen

    @Test
    void medianIsTakenOverAdjustedMids() {
        var result = screen(Map.of("D", new BigDecimal("0.03")),
                withMid("A", "97"), withMid("B", "97"), withMid("C", "103"), withMid("D", "103"));
        assertNames(result.kept(), "A", "B", "D");
        assertNames(result.excluded(), "C");
    }

    @Test
    void premiumKeepsABookTheLimitWouldExclude() {
        var result = screen(Map.of("C", new BigDecimal("0.02")),
                withMid("A", "100"), withMid("B", "100"), withMid("C", "103.8"));
        assertNames(result.kept(), "A", "B", "C");
    }

    @Test
    void sameBookWithoutAPremiumIsExcluded() {
        var result = screen(Map.of(), withMid("A", "100"), withMid("B", "100"), withMid("C", "103.8"));
        assertNames(result.excluded(), "C");
    }

    @Test
    void negativePremiumCanExcludeABook() {
        var result = screen(Map.of("C", new BigDecimal("-0.02")),
                withMid("A", "100"), withMid("B", "100"), withMid("C", "102.5"));
        assertNames(result.excluded(), "C");
    }

    @Test
    void premiumForAnotherExchangeIsIgnored() {
        var result = screen(Map.of("Omega", new BigDecimal("0.03")),
                withMid("A", "100"), withMid("B", "100"), withMid("C", "103.8"));
        assertNames(result.excluded(), "C");
    }

    @Test
    void premiumKeysAreCaseSensitive() {
        var result = screen(Map.of("c", new BigDecimal("0.02")),
                withMid("A", "100"), withMid("B", "100"), withMid("C", "103.8"));
        assertNames(result.excluded(), "C");
    }

    // shape

    @Test
    void emptyInputGivesEmptyResult() {
        var result = screen(Map.of());
        assertTrue(result.kept().isEmpty());
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void keptAndExcludedKeepInputOrder() {
        var result = screen(Map.of(),
                withMid("X1", "110"), withMid("A", "100"), withMid("X2", "90"), withMid("B", "100"), withMid("C", "100"));
        assertNames(result.kept(), "A", "B", "C");
        assertNames(result.excluded(), "X1", "X2");
    }

    private static DeviationScreen.Result screen(Map<String, BigDecimal> premiums, Book... books) {
        return new NewPedDeviationScreen(THREE_PERCENT, premiums).apply(List.of(books));
    }

    private static Book withMid(String exchange, String mid) {
        var midPrice = new BigDecimal(mid);
        var half = new BigDecimal("0.5");
        return new Book(exchange,
                List.of(new Level(midPrice.subtract(half), BigDecimal.ONE)),
                List.of(new Level(midPrice.add(half), BigDecimal.ONE)));
    }

    private static void assertNames(List<Book> books, String... expected) {
        assertEquals(List.of(expected), books.stream().map(Book::exchange).toList());
    }
}
