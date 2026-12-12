package com.example.obsi;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.ToIntBiFunction;

import com.example.obsi.calculation.BooksInput;
import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiCalculation;
import com.example.obsi.calculation.ObsiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObsiCommandTest {

    private static final String SAMPLE = "data/sample-input.json";
    private static final String SAMPLE_TIME = "2026-10-27T12:00:00Z";
    private static final String NEW_PED_FILE = "data/new-ped.json";
    private static final String NEW_PED_FILE_UNDER_BASELINE = """
            {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
            "value":"100.28","metadata":{"utilizedDepth":"11","excludedExchanges":["Gamma","Delta"]}}
            """;
    private static final String NEW_PED_FILE_UNDER_NEW_PED = """
            {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
            "value":"100.31","metadata":{"utilizedDepth":"11","excludedExchanges":["Gamma","Delta","Theta"]}}
            """;

    @TempDir
    Path directory;

    // published

    @Test
    void sampleIsPublishedOnStdout() {
        var run = run(SAMPLE);
        assertAll(
                () -> assertEquals(0, run.exitCode()),
                () -> assertEquals("""
                        {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                        "value":"100.23","metadata":{"utilizedDepth":"4","excludedExchanges":["Gamma","Delta"]}}
                        """, run.stdout()),
                () -> assertEquals("", run.stderr()));
    }

    @Test
    void calculationTimeIsEchoedUnchanged() {
        var run = run(file("2026-10-27T12:00:00.000Z", good("A"), good("B")));
        assertEquals(0, run.exitCode());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00.000Z","status":"published",\
                "value":"100.00","metadata":{"utilizedDepth":"2","excludedExchanges":[]}}
                """, run.stdout());
    }

    @Test
    void noExclusionsGiveAnEmptyList() {
        var run = run(file(SAMPLE_TIME, good("A"), good("B")));
        assertEquals(0, run.exitCode());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.00","metadata":{"utilizedDepth":"2","excludedExchanges":[]}}
                """, run.stdout());
    }

    @Test
    void nonAsciiExchangeNameIsWrittenAsUtf8() {
        var run = run(file(SAMPLE_TIME,
                good("A"), good("B"), "{'exchange': 'Börse', 'bids': [[101, 1]], 'asks': [[100, 1]]}"));
        assertEquals(0, run.exitCode());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.00","metadata":{"utilizedDepth":"2","excludedExchanges":["Börse"]}}
                """, run.stdout());
    }

    @Test
    void defaultDeviationRuleIsBaseline() {
        var rules = new ArrayList<DeviationRule>();
        BiFunction<BooksInput, DeviationRule, ObsiCalculation.CalculationResult> recording = (books, rule) -> {
            rules.add(rule);
            return ObsiCalculation.calculate(books, rule);
        };
        runWithCalculation(recording, SAMPLE);
        assertEquals(1, rules.size());
        assertInstanceOf(DeviationRule.Baseline.class, rules.get(0));
    }

    // --new-ped

    @Test
    void newPedFileWithoutTheFlagIsPublishedUnderBaseline() {
        var run = run(NEW_PED_FILE);
        assertEquals(0, run.exitCode());
        assertEquals(NEW_PED_FILE_UNDER_BASELINE, run.stdout());
    }

    @Test
    void newPedFileWithTheFlagIsPublishedUnderNewPed() {
        var run = run("--new-ped", NEW_PED_FILE);
        assertEquals(0, run.exitCode());
        assertEquals(NEW_PED_FILE_UNDER_NEW_PED, run.stdout());
    }

    @Test
    void newPedFlagMayFollowThePath() {
        var run = run(NEW_PED_FILE, "--new-ped");
        assertEquals(0, run.exitCode());
        assertEquals(NEW_PED_FILE_UNDER_NEW_PED, run.stdout());
    }

    @Test
    void sampleUnderNewPedMatchesBaseline() {
        var run = run("--new-ped", SAMPLE);
        assertEquals(0, run.exitCode());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.23","metadata":{"utilizedDepth":"4","excludedExchanges":["Gamma","Delta"]}}
                """, run.stdout());
    }

    @Test
    void newPedOptionPassesTheSnapshotsRule() {
        var rules = new ArrayList<DeviationRule>();
        BiFunction<BooksInput, DeviationRule, ObsiCalculation.CalculationResult> recording = (books, rule) -> {
            rules.add(rule);
            return ObsiCalculation.calculate(books, rule);
        };
        runWithCalculation(recording, "--new-ped", NEW_PED_FILE);
        var rule = assertInstanceOf(DeviationRule.NewPed.class, rules.get(0));
        assertEquals(Instant.parse("2026-10-27T12:00:00Z"), rule.calculationTime());
        assertEquals(List.of(Instant.parse("2026-10-24T12:00:00Z")), rule.unlockStartTimes());
        assertEquals(Set.of("Iota"), rule.approvedPremiums().keySet());
        assertEquals(0, new BigDecimal("0.02").compareTo(rule.approvedPremiums().get("Iota")));
    }

    @Test
    void invalidNewPedInputFails() {
        var path = write("{'calculationTime': '" + SAMPLE_TIME + "', 'approvedPremiums': {'Iota': '0.02'}, 'books': ["
                + good("A") + "]}");
        assertFailure(run("--new-ped", path), 2, null,
                "invalid --new-ped input: approvedPremiums.Iota must be a number");
    }

    // command-line errors: stderr, exit 2, null time

    @Test
    void noArgumentsFail() {
        assertFailure(run(), 2, null, "invalid arguments: missing input path");
    }

    @Test
    void twoPathsFail() {
        assertFailure(run(SAMPLE, SAMPLE), 2, null, "invalid arguments: unexpected argument " + SAMPLE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"--fast", "-x"})
    void unknownOptionFails(String option) {
        assertFailure(run(option), 2, null, "invalid arguments: unknown option " + option);
    }

    @Test
    void unknownOptionFailsEvenWithAValidPath() {
        assertFailure(run("--fast", SAMPLE), 2, null, "invalid arguments: unknown option --fast");
    }

    @Test
    void missingFileFails() {
        var missing = directory.resolve("missing.json").toString();
        assertFailure(run(missing), 2, null, "cannot read input file: " + missing);
    }

    @Test
    void bareDashIsAPathNotAnOption() {
        assertFailure(run("-"), 2, null, "cannot read input file: -");
    }

    @Test
    void directoryFails() {
        var path = directory.toString();
        assertFailure(run(path), 2, null, "cannot read input file: " + path);
    }

    // input errors: stderr, exit 2, null time

    @Test
    void fileThatIsNotUtf8Fails() throws IOException {
        var path = Files.write(directory.resolve("latin1.json"), new byte[] {'{', (byte) 0xFF, '}'});
        assertFailure(run(path.toString()), 2, null, "malformed input: input is not valid UTF-8");
    }

    @Test
    void invalidJsonFails() {
        assertFailure(run(write("{'calculationTime': ")), 2, null, "malformed input: input is not valid JSON");
    }

    @Test
    void topLevelDuplicateKeyFails() {
        var path = write("{'calculationTime': '" + SAMPLE_TIME + "', 'books': [], 'books': []}");
        assertFailure(run(path), 2, null, "malformed input: duplicate key: books");
    }

    @Test
    void invalidCalculationTimeFails() {
        var run = run(file("2026-10-27T12:00:00+01:00", good("A")));
        assertFailure(run, 2, null,
                "calculationTime is not an ISO-8601 UTC instant ending in Z: 2026-10-27T12:00:00+01:00");
    }

    @Test
    void duplicateExchangeNameFails() {
        assertFailure(run(file(SAMPLE_TIME, good("Alpha"), good("Alpha"))), 2, null,
                "duplicate exchange name: Alpha");
    }

    // calculation failures on valid input: stderr, exit 1, time echoed

    @Test
    void noBookSurvivingFails() {
        var run = run(file(SAMPLE_TIME, "{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}"));
        assertFailure(run, 1, SAMPLE_TIME, "no constituent book survives screening");
    }

    @Test
    void noUtilizedDepthFails() {
        var run = run(file(SAMPLE_TIME, "{'exchange': 'A', 'bids': [[99.9, 2]], 'asks': [[100.1, 2]]}"));
        assertFailure(run, 1, SAMPLE_TIME, "no utilized depth: the mid-spread curve never crosses the cutoff");
    }

    @Test
    void uncrossingExhaustedFails() {
        var run = runWithCalculation((books, rule) -> {
            throw new ObsiException(FailureReason.UNCROSSING_EXHAUSTED, "bids");
        }, SAMPLE);
        assertFailure(run, 1, SAMPLE_TIME, "uncrossing exhausted one side of the book: bids");
    }

    // unexpected exceptions: stderr, exit 3, generic reason

    @Test
    void unexpectedExceptionGivesInternalErrorWithoutItsMessage() {
        var run = runWithCalculation((books, rule) -> {
            throw new IllegalStateException("secret");
        }, SAMPLE);
        assertFailure(run, 3, SAMPLE_TIME, "internal error");
    }

    private record Run(int exitCode, String stdout, String stderr) {
    }

    private static Run run(String... args) {
        return capture((stdout, stderr) -> ObsiCommand.run(args, stdout, stderr));
    }

    private static Run runWithCalculation(
            BiFunction<BooksInput, DeviationRule, ObsiCalculation.CalculationResult> calculation, String... args) {
        return capture((stdout, stderr) -> new ObsiCommand(calculation).execute(args, stdout, stderr));
    }

    private static Run capture(ToIntBiFunction<PrintStream, PrintStream> command) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        var exitCode = command.applyAsInt(latin1(stdout), latin1(stderr));
        return new Run(exitCode, stdout.toString(StandardCharsets.UTF_8), stderr.toString(StandardCharsets.UTF_8));
    }

    private static PrintStream latin1(ByteArrayOutputStream bytes) {
        return new PrintStream(bytes, true, StandardCharsets.ISO_8859_1);
    }

    private static void assertFailure(Run run, int exitCode, String calculationTime, String reason) {
        var time = calculationTime == null ? "null" : "\"" + calculationTime + "\"";
        assertAll(
                () -> assertEquals(exitCode, run.exitCode()),
                () -> assertEquals("", run.stdout()),
                () -> assertEquals("{\"index\":\"OBSI\",\"calculationTime\":" + time
                        + ",\"status\":\"failed\",\"reason\":\"" + reason + "\"}\n", run.stderr()));
    }

    private static String good(String exchange) {
        return "{'exchange': '" + exchange + "', 'bids': [[99.9, 1], [99.0, 5]], 'asks': [[100.1, 1], [101.0, 5]]}";
    }

    private String file(String calculationTime, String... books) {
        return write("{'calculationTime': '" + calculationTime + "', 'books': [" + String.join(", ", books) + "]}");
    }

    private String write(String singleQuoted) {
        try {
            var path = Files.createTempFile(directory, "input", ".json");
            Files.writeString(path, singleQuoted.replace('\'', '"'), StandardCharsets.UTF_8);
            return path.toString();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
