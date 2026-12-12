package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MedianDeviationScreenTest {

    private static final DeviationScreen BASELINE = MedianDeviationScreen.baseline();
    private static final BigDecimal THREE_PERCENT = new BigDecimal("3");

    // median

    @Test
    void medianOfOddCountIsMiddleValue() {
        assertValue("2", MedianDeviationScreen.median(decimals("3", "1", "2")));
    }

    @Test
    void medianOfEvenCountAveragesMiddleTwo() {
        assertValue("2.5", MedianDeviationScreen.median(decimals("4", "1", "3", "2")));
        assertValue("100.225", MedianDeviationScreen.median(decimals("100.25", "100.20")));
    }

    @Test
    void medianOfOneValueIsThatValue() {
        assertValue("100.2", MedianDeviationScreen.median(decimals("100.2")));
    }

    @Test
    void medianOfNoValuesThrows() {
        assertThrows(IllegalArgumentException.class, () -> MedianDeviationScreen.median(List.of()));
    }

    // baseline: 5% limit, no premiums

    @Test
    void oddCountExcludesOnlyOutlier() {
        var result = BASELINE.apply(List.of(
                withMid("A", "100"), withMid("B", "101"), withMid("C", "200")));
        assertNames(result.kept(), "A", "B");
        assertNames(result.excluded(), "C");
    }

    @Test
    void evenCountUsesAverageOfMiddleTwo() {
        var result = BASELINE.apply(List.of(
                withMid("A", "95"), withMid("B", "100"), withMid("C", "110"), withMid("D", "120")));
        assertNames(result.kept(), "B", "C");
        assertNames(result.excluded(), "A", "D");
    }

    @Test
    void singleBookPasses() {
        var result = BASELINE.apply(List.of(withMid("A", "100")));
        assertNames(result.kept(), "A");
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void noBooksKeepsAndExcludesNothing() {
        var result = BASELINE.apply(List.of());
        assertTrue(result.kept().isEmpty());
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void exactlyFivePercentPasses() {
        var result = BASELINE.apply(List.of(
                withMid("Up", "105.2625"), withMid("Mid", "100.25"), withMid("Down", "95.2375")));
        assertNames(result.kept(), "Up", "Mid", "Down");
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void justAboveFivePercentIsExcluded() {
        var result = BASELINE.apply(List.of(
                withMid("Up", "105.26250001"), withMid("Mid", "100.25"), withMid("Down", "95.23749999")));
        assertNames(result.kept(), "Mid");
        assertNames(result.excluded(), "Up", "Down");
    }

    @Test
    void twoBooksFarApartAreBothExcluded() {
        var result = BASELINE.apply(List.of(withMid("A", "100"), withMid("B", "120")));
        assertTrue(result.kept().isEmpty());
        assertNames(result.excluded(), "A", "B");
    }

    @Test
    void keptAndExcludedKeepInputOrder() {
        var result = BASELINE.apply(List.of(
                withMid("High", "200"), withMid("A", "100"), withMid("Low", "10"),
                withMid("B", "100"), withMid("C", "101")));
        assertNames(result.kept(), "A", "B", "C");
        assertNames(result.excluded(), "High", "Low");
    }

    @Test
    void sampleExcludesOnlyDelta() {
        var result = BASELINE.apply(List.of(
                book("Alpha", "100.0", "100.4"),
                book("Beta", "100.2", "100.3"),
                book("Delta", "149.0", "151.0")));
        assertNames(result.kept(), "Alpha", "Beta");
        assertNames(result.excluded(), "Delta");
    }

    // given limit

    @Test
    void lowerLimitExcludesWhatThreePercentKeeps() {
        var screen = new MedianDeviationScreen(new BigDecimal("1.5"), Map.of());
        var result = screen.apply(List.of(withMid("A", "100"), withMid("B", "100"), withMid("C", "102")));
        assertNames(result.excluded(), "C");
    }

    // adjusted mid

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-0.000"})
    void zeroPremiumLeavesTheMidUnchanged(String premium) {
        var mid = new BigDecimal("100.25");
        assertSame(mid, MedianDeviationScreen.adjustedMid(mid, new BigDecimal(premium)));
    }

    @Test
    void positivePremiumDividesToDecimal128() {
        assertValue("102.0588235294117647058823529411765",
                MedianDeviationScreen.adjustedMid(new BigDecimal("104.1"), new BigDecimal("0.02")));
    }

    @Test
    void negativePremiumDivides() {
        assertValue("100", MedianDeviationScreen.adjustedMid(new BigDecimal("98"), new BigDecimal("-0.02")));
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

    private static DeviationScreen.Result screen(Map<String, BigDecimal> premiums, Book... books) {
        return new MedianDeviationScreen(THREE_PERCENT, premiums).apply(List.of(books));
    }

    private static Book book(String exchange, String bid, String ask) {
        return new Book(exchange,
                List.of(new Level(new BigDecimal(bid), BigDecimal.ONE)),
                List.of(new Level(new BigDecimal(ask), BigDecimal.ONE)));
    }

    private static Book withMid(String exchange, String mid) {
        var midPrice = new BigDecimal(mid);
        var half = new BigDecimal("0.5");
        return book(exchange, midPrice.subtract(half).toPlainString(), midPrice.add(half).toPlainString());
    }

    private static List<BigDecimal> decimals(String... values) {
        return Arrays.stream(values).map(BigDecimal::new).toList();
    }

    private static void assertNames(List<Book> books, String... expected) {
        assertEquals(List.of(expected), books.stream().map(Book::exchange).toList());
    }
}
