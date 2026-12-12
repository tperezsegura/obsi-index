package com.example.obsi;

import java.util.Map;
import java.util.Optional;

import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiException;
import com.example.obsi.io.DeviationMode;

record CommandLine(String path, DeviationMode deviationMode) {

    private static final String OPTION_PREFIX = "-";
    private static final Map<String, DeviationMode> RULE_OPTIONS = Map.of("--new-ped", DeviationMode.NEW_PED);

    static CommandLine parse(String[] args) {
        Optional<String> path = Optional.empty();
        var deviationMode = DeviationMode.BASELINE;
        for (var arg : args) {
            if (isOption(arg)) {
                deviationMode = modeFor(arg);
            } else if (path.isPresent()) {
                throw invalid("unexpected argument " + arg);
            } else {
                path = Optional.of(arg);
            }
        }
        return new CommandLine(path.orElseThrow(() -> invalid("missing input path")), deviationMode);
    }

    private static boolean isOption(String arg) {
        return arg.startsWith(OPTION_PREFIX) && arg.length() > OPTION_PREFIX.length();
    }

    private static DeviationMode modeFor(String option) {
        return Optional.ofNullable(RULE_OPTIONS.get(option))
                .orElseThrow(() -> invalid("unknown option " + option));
    }

    private static ObsiException invalid(String detail) {
        return new ObsiException(FailureReason.INVALID_ARGUMENTS, detail);
    }
}
