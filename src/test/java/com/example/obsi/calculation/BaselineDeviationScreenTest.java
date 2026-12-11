package com.example.obsi.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class BaselineDeviationScreenTest {

    private final DeviationScreen screen = new BaselineDeviationScreen();

    @Test
    void limitIsFivePercent() {
        assertValue("5", BaselineDeviationScreen.LIMIT_PERCENT);
    }

    @Test
    void medianOfOddCountIsMiddleValue() {
        assertValue("2", BaselineDeviationScreen.median(decimals("3", "1", "2")));
    }

    @Test
    void medianOfEvenCountAveragesMiddleTwo() {
        assertValue("2.5", BaselineDeviationScreen.median(decimals("4", "1", "3", "2")));
        assertValue("100.225", BaselineDeviationScreen.median(decimals("100.25", "100.20")));
    }

    @Test
    void medianOfOneValueIsThatValue() {
        assertValue("100.2", BaselineDeviationScreen.median(decimals("100.2")));
    }

    @Test
    void medianOfNoValuesThrows() {
        assertThrows(IllegalArgumentException.class, () -> BaselineDeviationScreen.median(List.of()));
    }

    @Test
    void oddCountExcludesOnlyOutlier() {
        var result = screen.apply(List.of(
                withMid("A", "100"), withMid("B", "101"), withMid("C", "200")));
        assertNames(result.kept(), "A", "B");
        assertNames(result.excluded(), "C");
    }

    @Test
    void evenCountUsesAverageOfMiddleTwo() {
        var result = screen.apply(List.of(
                withMid("A", "95"), withMid("B", "100"), withMid("C", "110"), withMid("D", "120")));
        assertNames(result.kept(), "B", "C");
        assertNames(result.excluded(), "A", "D");
    }

    @Test
    void singleBookPasses() {
        var result = screen.apply(List.of(withMid("A", "100")));
        assertNames(result.kept(), "A");
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void noBooksKeepsAndExcludesNothing() {
        var result = screen.apply(List.of());
        assertTrue(result.kept().isEmpty());
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void exactlyFivePercentPasses() {
        var result = screen.apply(List.of(
                withMid("Up", "105.2625"), withMid("Mid", "100.25"), withMid("Down", "95.2375")));
        assertNames(result.kept(), "Up", "Mid", "Down");
        assertTrue(result.excluded().isEmpty());
    }

    @Test
    void justAboveFivePercentIsExcluded() {
        var result = screen.apply(List.of(
                withMid("Up", "105.26250001"), withMid("Mid", "100.25"), withMid("Down", "95.23749999")));
        assertNames(result.kept(), "Mid");
        assertNames(result.excluded(), "Up", "Down");
    }

    @Test
    void twoBooksFarApartAreBothExcluded() {
        var result = screen.apply(List.of(withMid("A", "100"), withMid("B", "120")));
        assertTrue(result.kept().isEmpty());
        assertNames(result.excluded(), "A", "B");
    }

    @Test
    void keptAndExcludedKeepInputOrder() {
        var result = screen.apply(List.of(
                withMid("High", "200"), withMid("A", "100"), withMid("Low", "10"),
                withMid("B", "100"), withMid("C", "101")));
        assertNames(result.kept(), "A", "B", "C");
        assertNames(result.excluded(), "High", "Low");
    }

    @Test
    void sampleExcludesOnlyDelta() {
        var result = screen.apply(List.of(
                book("Alpha", "100.0", "100.4"),
                book("Beta", "100.2", "100.3"),
                book("Delta", "149.0", "151.0")));
        assertNames(result.kept(), "Alpha", "Beta");
        assertNames(result.excluded(), "Delta");
    }

    private static Book book(String exchange, String bid, String ask) {
        return new Book(exchange,
                List.of(new Level(new BigDecimal(bid), BigDecimal.ONE)),
                List.of(new Level(new BigDecimal(ask), BigDecimal.ONE)));
    }

    private static Book withMid(String exchange, String mid) {
        var m = new BigDecimal(mid);
        var half = new BigDecimal("0.5");
        return book(exchange, m.subtract(half).toPlainString(), m.add(half).toPlainString());
    }

    private static List<BigDecimal> decimals(String... values) {
        return Arrays.stream(values).map(BigDecimal::new).toList();
    }

    private static void assertNames(List<Book> books, String... expected) {
        assertEquals(List.of(expected), books.stream().map(Book::exchange).toList());
    }

    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }
}
