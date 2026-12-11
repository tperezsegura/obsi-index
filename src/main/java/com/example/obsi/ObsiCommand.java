package com.example.obsi;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.function.BiFunction;

import com.example.obsi.calculation.BooksInput;
import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiCalculation;
import com.example.obsi.calculation.ObsiCalculation.CalculationResult;
import com.example.obsi.calculation.ObsiException;
import com.example.obsi.io.InputParser;
import com.example.obsi.io.OutputFormatter;
import com.example.obsi.io.ParsedInput;

final class ObsiCommand {

    private static final int PUBLISHED = 0;
    private static final int CALCULATION_FAILURE = 1;
    private static final int INPUT_ERROR = 2;
    private static final int INTERNAL_ERROR = 3;
    private static final String INTERNAL_ERROR_REASON = "internal error";

    private final BiFunction<BooksInput, DeviationRule, CalculationResult> calculation;

    private record Request(ParsedInput input, DeviationRule deviationRule) {
    }

    private record Outcome(int exitCode, String output) {
    }

    ObsiCommand(BiFunction<BooksInput, DeviationRule, CalculationResult> calculation) {
        this.calculation = calculation;
    }

    static int run(String[] args, PrintStream stdout, PrintStream stderr) {
        return new ObsiCommand(ObsiCalculation::calculate).execute(args, stdout, stderr);
    }

    int execute(String[] args, PrintStream stdout, PrintStream stderr) {
        var outcome = outcome(args);
        var stream = outcome.exitCode() == PUBLISHED ? stdout : stderr;
        stream.writeBytes((outcome.output() + "\n").getBytes(StandardCharsets.UTF_8));
        stream.flush();
        return outcome.exitCode();
    }

    private Outcome outcome(String[] args) {
        Request request;
        try {
            request = prepare(args);
        } catch (ObsiException failure) {
            return failureWithoutTime(failure);
        } catch (RuntimeException unexpected) {
            return new Outcome(INTERNAL_ERROR, OutputFormatter.failureWithoutTime(INTERNAL_ERROR_REASON));
        }
        return calculate(request);
    }

    private static Request prepare(String[] args) {
        var commandLine = CommandLine.parse(args);
        var input = InputParser.parse(read(commandLine.path()));
        return new Request(input, commandLine.deviationRule());
    }

    private static String read(String path) {
        try {
            return Files.readString(Path.of(path));
        } catch (CharacterCodingException e) {
            throw new ObsiException(FailureReason.MALFORMED_INPUT, "input is not valid UTF-8", e);
        } catch (IOException | InvalidPathException e) {
            throw new ObsiException(FailureReason.UNREADABLE_INPUT, path, e);
        }
    }

    private Outcome calculate(Request request) {
        var calculationTime = request.input().calculationTime();
        try {
            var result = calculation.apply(request.input().books(), request.deviationRule());
            return new Outcome(PUBLISHED, OutputFormatter.success(calculationTime, result));
        } catch (ObsiException failure) {
            if (failure.reason().isInputError()) {
                return failureWithoutTime(failure);
            }
            return new Outcome(CALCULATION_FAILURE, OutputFormatter.failure(calculationTime, failure.getMessage()));
        } catch (RuntimeException unexpected) {
            return new Outcome(INTERNAL_ERROR, OutputFormatter.failure(calculationTime, INTERNAL_ERROR_REASON));
        }
    }

    private static Outcome failureWithoutTime(ObsiException failure) {
        return new Outcome(exitCode(failure.reason()), OutputFormatter.failureWithoutTime(failure.getMessage()));
    }

    private static int exitCode(FailureReason reason) {
        return reason.isInputError() ? INPUT_ERROR : CALCULATION_FAILURE;
    }
}
