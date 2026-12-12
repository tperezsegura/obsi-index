package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public sealed interface DeviationRule permits DeviationRule.Baseline, DeviationRule.NewPed {

    record Baseline() implements DeviationRule {
    }

    record NewPed(Instant calculationTime, List<Instant> unlockStartTimes, Map<String, BigDecimal> approvedPremiums)
            implements DeviationRule {

        public NewPed {
            if (calculationTime == null || unlockStartTimes == null || approvedPremiums == null) {
                throw new IllegalArgumentException(
                        "a new-PED rule needs a calculation time, unlock start times and approved premiums");
            }
            approvedPremiums.forEach(NewPed::requireWithinCap);
            unlockStartTimes = List.copyOf(unlockStartTimes);
            approvedPremiums = Map.copyOf(approvedPremiums);
        }

        private static void requireWithinCap(String exchange, BigDecimal premium) {
            if (premium.abs().compareTo(ObsiParameters.PREMIUM_CAP) > 0) {
                var cap = ObsiParameters.PREMIUM_CAP.toPlainString();
                throw new ObsiException(FailureReason.INVALID_NEW_PED_INPUT,
                        "approvedPremiums." + exchange + " is outside [-" + cap + ", " + cap + "]");
            }
        }
    }
}
