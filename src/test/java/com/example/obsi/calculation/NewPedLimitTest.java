package com.example.obsi.calculation;

import static com.example.obsi.calculation.ObsiAssertions.assertValue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

class NewPedLimitTest {

    private static final Instant TUESDAY_NOON = Instant.parse("2026-10-27T12:00:00Z");

    // weekday and weekend

    @Test
    void weekdayWithoutUnlocksIsThreePercent() {
        assertValue("3", NewPedLimit.at(TUESDAY_NOON, List.of()));
    }

    @Test
    void weekendStartsAtSaturdayMidnight() {
        assertValue("5", NewPedLimit.at(Instant.parse("2026-10-31T00:00:00Z"), List.of()));
    }

    @Test
    void lastNanosecondOfFridayIsAWeekday() {
        assertValue("3", NewPedLimit.at(Instant.parse("2026-10-30T23:59:59.999999999Z"), List.of()));
    }

    @Test
    void lastSecondOfSundayIsWeekend() {
        assertValue("5", NewPedLimit.at(Instant.parse("2026-11-01T23:59:59Z"), List.of()));
    }

    @Test
    void weekendEndsAtMondayMidnight() {
        assertValue("3", NewPedLimit.at(Instant.parse("2026-11-02T00:00:00Z"), List.of()));
    }

    // unlock window [start, start + 48 h)

    @Test
    void unlockStartIsInsideTheWindow() {
        assertValue("1.5", NewPedLimit.at(TUESDAY_NOON, List.of(Instant.parse("2026-10-27T12:00:00Z"))));
    }

    @Test
    void lastNanosecondOfTheWindowIsInside() {
        var time = Instant.parse("2026-10-27T11:59:59.999999999Z");
        assertValue("1.5", NewPedLimit.at(time, List.of(Instant.parse("2026-10-25T12:00:00Z"))));
    }

    @Test
    void windowEndIsOutside() {
        assertValue("3", NewPedLimit.at(TUESDAY_NOON, List.of(Instant.parse("2026-10-25T12:00:00Z"))));
    }

    @Test
    void unlockThatHasNotStartedIsIgnored() {
        assertValue("3", NewPedLimit.at(TUESDAY_NOON, List.of(Instant.parse("2026-10-27T12:00:00.000000001Z"))));
    }

    @Test
    void unlockWindowWinsOverWeekend() {
        var saturday = Instant.parse("2026-10-31T10:00:00Z");
        assertValue("1.5", NewPedLimit.at(saturday, List.of(Instant.parse("2026-10-30T12:00:00Z"))));
    }

    @Test
    void oneActiveUnlockAmongSeveralIsEnough() {
        var unlocks = List.of(
                Instant.parse("2026-10-01T00:00:00Z"),
                Instant.parse("2026-10-26T18:00:00Z"),
                Instant.parse("2026-11-15T00:00:00Z"));
        assertValue("1.5", NewPedLimit.at(TUESDAY_NOON, unlocks));
    }

    @Test
    void endedUnlockOnAWeekdayIsThreePercent() {
        assertValue("3", NewPedLimit.at(TUESDAY_NOON, List.of(Instant.parse("2026-10-24T12:00:00Z"))));
    }
}
