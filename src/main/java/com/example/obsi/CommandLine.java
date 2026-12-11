package com.example.obsi;

import java.util.Map;
import java.util.Optional;

import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiException;

record CommandLine(String path, DeviationRule deviationRule) {

    private static final String OPTION_PREFIX = "-";
    private static final Map<String, DeviationRule> RULE_OPTIONS = Map.of();

    static CommandLine parse(String[] args) {
        Optional<String> path = Optional.empty();
        var deviationRule = DeviationRule.BASELINE;
        for (var arg : args) {
            if (isOption(arg)) {
                deviationRule = ruleFor(arg);
            } else if (path.isPresent()) {
                throw invalid("unexpected argument " + arg);
            } else {
                path = Optional.of(arg);
            }
        }
        return new CommandLine(path.orElseThrow(() -> invalid("missing input path")), deviationRule);
    }

    private static boolean isOption(String arg) {
        return arg.startsWith(OPTION_PREFIX) && arg.length() > OPTION_PREFIX.length();
    }

    private static DeviationRule ruleFor(String option) {
        return Optional.ofNullable(RULE_OPTIONS.get(option))
                .orElseThrow(() -> invalid("unknown option " + option));
    }

    private static ObsiException invalid(String detail) {
        return new ObsiException(FailureReason.INVALID_ARGUMENTS, detail);
    }
}
