package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

final class NewPedLimit {

    private NewPedLimit() {
    }

    static BigDecimal at(Instant time, List<Instant> unlockStartTimes) {
        if (isInUnlockWindow(time, unlockStartTimes)) {
            return ObsiParameters.UNLOCK_LIMIT_PERCENT;
        }
        if (isWeekend(time)) {
            return ObsiParameters.WEEKEND_LIMIT_PERCENT;
        }
        return ObsiParameters.WEEKDAY_LIMIT_PERCENT;
    }

    private static boolean isInUnlockWindow(Instant time, List<Instant> unlockStartTimes) {
        return unlockStartTimes.stream()
                .anyMatch(start -> !time.isBefore(start) && time.isBefore(start.plus(ObsiParameters.UNLOCK_WINDOW)));
    }

    private static boolean isWeekend(Instant time) {
        return ObsiParameters.WEEKEND_DAYS.contains(time.atZone(ZoneOffset.UTC).getDayOfWeek());
    }
}
