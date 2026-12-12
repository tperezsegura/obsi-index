# OBSI index calculator

A Java 25 command-line implementation of the methodology in `docs/obsi-methodology.md`, plus the `--new-ped` rule from `proposal.md`.

## Build and run

```
./build.sh                               # builds target/obsi-index.jar and runs the tests
./run.sh data/sample-input.json          # methodology as specified
./run.sh --new-ped data/new-ped.json     # proposed deviation rule
```

A published value is one JSON line on stdout, with exit code 0. The sample gives 100.23 with Gamma and Delta excluded.

A failure is one JSON line on stderr. The exit code is 1 for a calculation failure on valid input, 2 for an input or command-line error, and 3 for an unexpected internal error.

## Implemented steps

`ObsiCalculation.calculate` runs the steps in order. Classes are in the `calculation` package unless marked `io`.

| Methodology | Class |
| --- | --- |
| Input parsing | `io.InputParser`, `io.DuplicateKeyScan` |
| Section 2: entry and book screens | `EntryScreen`, `BookScreen` |
| Section 2: deviation check | `MedianDeviationScreen` |
| Section 3: consolidation and uncrossing | `Consolidation`, `Uncrossing` |
| Section 4: price-volume curves | `PriceVolumeCurves` |
| Section 5: utilized depth and index value | `UtilizedDepth`, `IndexValue` |
| Section 6: failures | `FailureReason`, `ObsiException` |
| Section 7: parameters | `ObsiParameters` |
| Output and command line | `io.OutputFormatter`, `CommandLine`, `ObsiCommand` |
| `--new-ped` | `DeviationRule`, `NewPedLimit`, `io.NewPedFieldsParser` |

All prices and sizes are `BigDecimal`, and comparisons avoid division, so a book exactly at the 5% limit is compared exactly. The weights use `StrictMath.exp` so every JVM gives the same result, and the weighted mean is rounded `HALF_UP` to two decimals.

## Assumptions

Where the methodology is silent:

| # | Question | Decision |
| --- | --- | --- |
| A1 | Bad book or bad entry? | Top-level problems fail the run. A book that isn't an object, has no usable name or has no `bids`/`asks` arrays is excluded. An entry that isn't two positive JSON numbers is dropped. |
| A2 | Exchange names | Spaces around the name are stripped and case matters. Duplicate names fail the run. A missing or blank name excludes the book, listed as `books[i]`. |
| A3 | `calculationTime` format | Must end in `Z`; `+00:00` is rejected. Echoed as given. |
| A4 | Unknown fields | Ignored. |
| A5 | Errors before the input is read | Failure JSON with a `null` time. |
| A6 | Duplicate JSON keys | Inside a book, the book is excluded. Anywhere else, the run fails. |
| A7 | Time on failure | `null` for input errors, echoed for calculation failures. |

## Tests

`./build.sh` runs about 380 JUnit tests. There are unit tests for each step, focused on boundaries such as a book exactly at the limit; pipeline tests for exclusion order and failures; and end-to-end tests that check exact output and exit codes. 60 of the runs are one test of rounding ties at every depth from 1 to 60. The expected outputs for both data files were checked against an independent implementation.

## Libraries

Jackson 3 reads JSON with exact decimals and detects duplicate keys. JUnit 5 runs the tests. The Maven Shade plugin bundles Jackson into the jar, so `run.sh` needs only Java.

## Production gaps

This is one offline calculation from one file; a live feed, scheduling and publication are out of scope. Within the calculation:

- Runtime grows with total book depth, because Eq. 2 checks every volume step. A single level of size 1,000,000,000 would be very slow. The curves only change at level boundaries, so only those points need checking.
- A number like `1e10000000` is valid JSON but takes seconds to compute with. Input values should be capped at parsing.
- The `--new-ped` limits and premium cap are illustrative and need calibrating on history (see `proposal.md`).
- The calculation reads Jackson's JSON tree directly. A larger system would convert JSON to domain objects in `io` first.
