package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertLevels;
import static com.example.obsi.calculation.TestData.side;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class UncrossingTest {

    @Test
    void bookThatIsNotCrossedIsUnchanged() {
        var book = Uncrossing.uncross(book(side("100/1", "99/2"), side("101/1", "102/2")));
        assertLevels(book.bids(), "100/1", "99/2");
        assertLevels(book.asks(), "101/1", "102/2");
    }

    @Test
    void partialFillRemovesSmallerAskAndKeepsBidRemainder() {
        var book = Uncrossing.uncross(book(side("101/3", "99/1"), side("100/1", "102/2")));
        assertLevels(book.bids(), "101/2", "99/1");
        assertLevels(book.asks(), "102/2");
    }

    @Test
    void partialFillRemovesSmallerBidAndKeepsAskRemainder() {
        var book = Uncrossing.uncross(book(side("101/1", "99/1"), side("100/3", "102/1")));
        assertLevels(book.bids(), "99/1");
        assertLevels(book.asks(), "100/2", "102/1");
    }

    @Test
    void equalSizesRemoveBothLevels() {
        var book = Uncrossing.uncross(book(side("101/2", "99/1"), side("100/2", "102/1")));
        assertLevels(book.bids(), "99/1");
        assertLevels(book.asks(), "102/1");
    }

    @Test
    void crossingAcrossSeveralLevelsTakesSeveralIterations() {
        var book = Uncrossing.uncross(book(
                side("103/1", "102/2", "101/1", "98/1"),
                side("99/1.5", "100/1", "101.5/2", "104/1")));
        assertLevels(book.bids(), "101/1", "98/1");
        assertLevels(book.asks(), "101.5/1.5", "104/1");
    }

    @Test
    void lockedBookIsUncrossed() {
        var book = Uncrossing.uncross(book(side("100/1", "99/1"), side("100/0.4", "101/1")));
        assertLevels(book.bids(), "100/0.6", "99/1");
        assertLevels(book.asks(), "101/1");
    }

    @Test
    void lockedAtDifferentScalesIsUncrossed() {
        var book = Uncrossing.uncross(book(side("100.0/1", "99/1"), side("100/0.4", "101/1")));
        assertLevels(book.bids(), "100/0.6", "99/1");
        assertLevels(book.asks(), "101/1");
    }

    @Test
    void zeroResidualAtDifferentScaleIsRemoved() {
        var book = Uncrossing.uncross(book(side("101/1.0", "99/1"), side("100/1", "102/1")));
        assertLevels(book.bids(), "99/1");
        assertLevels(book.asks(), "102/1");
    }

    @Test
    void failsWhenBidSideRunsOut() {
        assertExhausted(book(side("101/1"), side("100/2", "102/1")));
    }

    @Test
    void failsWhenAskSideRunsOut() {
        assertExhausted(book(side("101/3", "99/1"), side("100/1")));
    }

    @Test
    void failsWhenBothSidesRunOutTogether() {
        assertExhausted(book(side("101/1"), side("100/1")));
    }

    @Test
    void failsWhenSideRunsOutAfterSeveralIterations() {
        assertExhausted(book(side("102/1", "101/1"), side("100/1.5", "101/1")));
    }

    private static void assertExhausted(ConsolidatedBook book) {
        var failure = assertThrows(CalculationException.class, () -> Uncrossing.uncross(book));
        assertEquals(FailureReason.UNCROSSING_EXHAUSTED, failure.reason());
    }

    private static ConsolidatedBook book(List<Level> bids, List<Level> asks) {
        return new ConsolidatedBook(bids, asks);
    }
}
