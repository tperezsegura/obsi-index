# Claude Code session transcript (project session)

Complete conversation from the Claude Code session that wrote the code (Claude Opus 5.5). Rendered from the native session log, because `/export` only covers the part after the context was compacted. Every prompt and every Claude reply is included word for word. Tool calls are listed by name and target, without their output, and Claude's internal reasoning is omitted, as in `/export`. Times are Buenos Aires time (UTC-3).

## Wednesday 09 December 2026

### ❯ Tomas · 22:17

I'm implementing docs/obsi-methodology.md as a Java 25 command-line program. It takes one
JSON snapshot (see data/sample-input.json) and produces one index value. On success the
output includes the value (2 decimals), the utilized depth, and the excluded exchanges in
input order. Otherwise it fails with a short reason.

Don't write code yet.
1. Explain the calculation back to me step by step, in plain words.
2. Work through data/sample-input.json by hand: mids, median, PED, which books get excluded,
   the consolidated book, ask/bid/mid/midSV for each v, v_T, and the final value.
3. List anything in the spec you think is ambiguous. Don't resolve it; I'll decide.

Be concise: short sentences, no preamble or recap. Don't shorten the hand calculation,
though. Show every intermediate number, using a table for the per-v values.

> Tools: Bash(List project files and show spec and sample input) · Bash(Check hand-calculated weights and index value)

### ⏺ Claude

## 1. The calculation, step by step

1. **Parse input.** If the JSON is malformed or `calculationTime` / `books` is missing, it's an input error and the run fails.
2. **Screen entries.** In each book, drop any `[price, size]` entry where either value isn't a number or isn't greater than 0.
3. **Screen books.** Exclude a book if it can't be read, if either side is empty after step 2, or if its best bid is greater than or equal to its best ask (a crossed or locked book).
4. **Top-of-book mid.** For each book still standing, mid = (best bid + best ask) / 2.
5. **Median mid.** Take the median of those mids. With an even count, average the middle two.
6. **Deviation screen.** PED = 100 × |mid − median| / median. Exclude a book only if PED > 5%. This is one pass with no state carried over from earlier snapshots.
7. **Fail** if no books survive.
8. **Consolidate.** Merge the surviving books. Add up sizes at identical prices, separately for bids and asks. Sort bids high to low and asks low to high.
9. **Uncross.** While the best bid ≥ the best ask, take the smaller of the two sizes off both levels and remove any level that reaches zero. Fail if either side runs out.
10. **Price-volume curves.** For each whole number v = 1, 2, 3…, askPV(v) is the price of the first ask level where cumulative size reaches at least v. bidPV(v) is the same on the bid side. Beyond the total depth, a curve is undefined.
11. **Mid and spread curves.** midPV = (askPV + bidPV) / 2. midSV = askPV / midPV − 1.
12. **Utilized depth v_T.** Find every v where midSV(v) ≤ 0.005 and midSV(v+1) > 0.005, with both curves defined at v and v+1. v_T is the largest such v. If there is none, the run fails.
13. **Weights.** λ = 1 / (0.3 × v_T). Each v from 1 to v_T gets weight λe^(−λv). NF is the sum of those weights.
14. **Index.** OBSI is the weighted mean of midPV(v) for v = 1…v_T, rounded HALF_UP to 2 decimals.

## 2. Hand calculation for `data/sample-input.json`

**Entry screen:** every price and size is a positive number, so no entries are dropped.

**Book screen and mids:**

| Book | Best bid | Best ask | Result | Mid |
|---|---|---|---|---|
| Alpha | 100.0 | 100.4 | valid | 100.20 |
| Beta | 100.2 | 100.3 | valid | 100.25 |
| Gamma | 100.6 | 100.5 | **excluded**: bid ≥ ask | — |
| Delta | 149.0 | 151.0 | valid | 150.00 |

**Median** of {100.20, 100.25, 150.00} = **100.25**.

**PED:**

| Book | \|mid − median\| | PED | Result |
|---|---|---|---|
| Alpha | 0.05 | 0.05 / 100.25 = 0.0499% | passes |
| Beta | 0.00 | 0.0000% | passes |
| Delta | 49.75 | 49.75 / 100.25 = 49.6259% | **excluded** (> 5%) |

**Excluded, in input order:** Gamma, Delta.

**Consolidated book (Alpha + Beta):**

| Bid price | Size | Cumulative | | Ask price | Size | Cumulative |
|---|---|---|---|---|---|---|
| 100.2 | 0.8 | 0.8 | | 100.3 | 0.8 | 0.8 |
| 100.0 | 1.2 | 2.0 | | 100.4 | 1.1 | 1.9 |
| 99.8 | 1.3 + 1.0 = 2.3 | 4.3 | | 100.6 | 1.4 + 1.0 = 2.4 | 4.3 |
| 99.1 | 2.0 | 6.3 | | 101.1 | 2.0 | 6.3 |
| 99.0 | 2.0 | 8.3 | | 101.2 | 2.0 | 8.3 |
| 98.1 | 2.0 | 10.3 | | 102.0 | 2.0 | 10.3 |
| 98.0 | 2.0 | 12.3 | | 102.1 | 2.0 | 12.3 |

**Uncrossing:** best bid 100.2 < best ask 100.3, so nothing to uncross.

**Curves** (both are undefined from v = 13, since total depth is 12.3):

| v | askPV | bidPV | midPV | midSV | ≤ D? |
|---|---|---|---|---|---|
| 1 | 100.4 | 100.0 | 100.20 | 0.2/100.2 = 0.0019960 | yes |
| 2 | 100.6 | 100.0 | 100.30 | 0.3/100.3 = 0.0029910 | yes |
| 3 | 100.6 | 99.8 | 100.20 | 0.4/100.2 = 0.0039920 | yes |
| 4 | 100.6 | 99.8 | 100.20 | 0.0039920 | yes |
| 5 | 101.1 | 99.1 | 100.10 | 1.0/100.1 = 0.0099900 | no |
| 6 | 101.1 | 99.1 | 100.10 | 0.0099900 | no |
| 7 | 101.2 | 99.0 | 100.10 | 1.1/100.1 = 0.0109890 | no |
| 8 | 101.2 | 99.0 | 100.10 | 0.0109890 | no |
| 9 | 102.0 | 98.1 | 100.05 | 1.95/100.05 = 0.0194903 | no |
| 10 | 102.0 | 98.1 | 100.05 | 0.0194903 | no |
| 11 | 102.1 | 98.0 | 100.05 | 2.05/100.05 = 0.0204898 | no |
| 12 | 102.1 | 98.0 | 100.05 | 0.0204898 | no |

At v = 2, bid cumulative 2.0 ≥ 2 at the 100.0 level, so bidPV(2) = 100.0. At v = 1, ask cumulative 0.8 < 1 and 1.9 ≥ 1, so askPV(1) = 100.4.

**v_T:** the only crossing is at v = 4 (0.0039920 ≤ 0.005 and the next value, 0.0099900, is > 0.005). Candidates run from v = 1 to 11; v = 12 has no defined v = 13. So **v_T = 4**.

**Weights:** λ = 1 / (0.3 × 4) = 0.8333333.

| v | e^(−λv) | λe^(−λv) | weight / NF | midPV × weight / NF |
|---|---|---|---|---|
| 1 | 0.4345982 | 0.3621652 | 0.5863181 | 58.7490736 |
| 2 | 0.1888756 | 0.1573963 | 0.2548128 | 25.5577234 |
| 3 | 0.0820850 | 0.0684042 | 0.1107412 | 11.0962667 |
| 4 | 0.0356740 | 0.0297283 | 0.0481279 | 4.8224176 |
| **Σ** | | **NF = 0.6176940** | 1.0000000 | **100.2254813** |

**Result:** OBSI = 100.2254813, which rounds to **100.23**. v_T = 4. Excluded: Gamma, Delta.

## 3. Ambiguities

1. **Best bid and best ask.** Is it the first entry, or the max bid and min ask? The spec never says the input is sorted.
2. **Duplicate prices inside one book.** Are they summed before the screens? The spec only covers summing across exchanges.
3. **Unreadable book vs. bad entry.** It's unclear which problems drop one entry and which exclude the whole book. Examples: an entry with the wrong number of elements (`[p]`, `[p,s,x]`), an entry that isn't an array, `bids` missing or not an array, `exchange` missing.
4. **What "not numeric" covers.** Are numeric strings like `"100.0"` allowed? What about `null`, booleans, or values too large to fit a double?
5. **Book exclusion vs. input error.** Missing `exchange` name, duplicate exchange names, and an empty `books` array could each be read either way.
6. **`calculationTime`.** Must it be validated as a timestamp, or only checked for presence? It isn't used in the calculation.
7. **What "excluded exchanges" lists.** Does it include structural exclusions like Gamma, or only PED exclusions like Delta? Should it give a reason for each? How do you name an excluded book that has no readable name?
8. **Numeric precision.** The spec has exact comparisons in cumulative size ≥ v, PED > 5 (with exactly 5% passing), bid ≥ ask, and midSV ≤ D. It doesn't say whether to use decimal or binary floating point. In doubles, (100.6 + 99.8) / 2 comes out as 100.19999999999999, and a sum like 0.1 + 0.2 can push a cumulative size past a whole-number boundary.
9. **HALF_UP on what value.** Going from a double through `new BigDecimal(double)` or through `BigDecimal.valueOf(double)` can round a tie differently. The spec doesn't say which.
10. **Unused parameter.** s⌈v/s⌉ only matters for non-integer v, but Eq. 2 only samples whole numbers. Should s be a parameter or hard-coded to 1?

### ❯ Tomas · 22:50

Feedback on your list:
- Not ambiguities: #1 (best bid means the highest bid and best ask the lowest; just don't assume sorted input), #2 (duplicate prices inside a book can't change the result: book checks use prices only, and consolidation sums all equal prices), #10 (s is defined as 1; implement Eq. 1c/1d as written).
- Answered by the input/output contract you haven't seen yet:
  - The contract says prices and sizes are positive JSON numbers, so a numeric string counts as non-numeric and its entry is dropped (#4). With BigDecimal, values too large for a double don't arise.
  - calculationTime must be an ISO-8601 UTC string. The output shows it as null when the input doesn't conform (#6).
  - excludedExchanges lists every screened-out exchange (structural and PED) in input order, with no reasons (#7).
- #8 and #9 are implementation choices, not spec ambiguities. We'll settle them at those steps.

Decisions on the real ambiguities:
- A1. Top-level problems fail the run: input not a JSON object; calculationTime or books missing or the wrong type. Problems inside a book exclude that book: book not an object; bids/asks missing or not arrays; a side empty after screening; best bid >= best ask. An entry that isn't a 2-element array of positive JSON numbers is dropped, including [p] and [p,s,x].
- A2. Duplicate exchange names fail the run. A missing, empty or non-string exchange name excludes the book; list it in excludedExchanges as "books[i]" (0-based index).
- A3. calculationTime must end in Z and parse as an ISO-8601 instant; anything else, including +00:00, is an input error. Note that Instant.parse alone accepts other offsets.

No code yet. If any of these decisions conflicts with the spec, say so; otherwise just reply "OK"

### ⏺ Claude

No conflicts with the spec. A3 is consistent with it: the spec calls malformed top-level input an input error.

One thing to check against the contract. You said the output shows `calculationTime` as null when it doesn't conform. Under A3, a non-conforming `calculationTime` fails the run. Those two fit together only if the null appears in the failure output. If the contract shows null in a successful result, A3 contradicts it.

### ❯ Tomas · 23:05

null only appears in the failure output. The success output always echoes the input calculationTime, so A3 fits the contract.

You also missed three gaps:
- A4. Ignore input fields the contract doesn't list, in both modes; still validate the required ones. Task 2 will add fields, and other files may carry extras. If we use Jackson data binding, turn off FAIL_ON_UNKNOWN_PROPERTIES.
- A5. Errors before parsing (no path, extra arguments, unknown flag, file missing or unreadable) use the standard failure JSON on stderr, with calculationTime null and a nonzero exit.
- A6. Duplicate keys in a JSON object are malformed input (Jackson STRICT_DUPLICATE_DETECTION).

Same as before: flag any conflict with the spec, otherwise reply "OK"

### ⏺ Claude

One conflict, between A6 and the spec plus A1. A duplicate key inside a book, such as `{"exchange": "Alpha", "bids": [...], "bids": [...]}`, can reasonably be called a book whose structure cannot be read. The spec says to exclude that book, and A1 says the same about problems inside a book. But STRICT_DUPLICATE_DETECTION makes Jackson throw while parsing the whole document, so the entire run fails instead.

You need to decide which wins for duplicate keys inside a book object:
- If they fail the run, A6 stands as written.
- If they exclude the book, duplicate detection has to apply only at the top level, and book objects need their own check.

A4 and A5 are OK.

### ❯ Tomas · 23:15

Good catch. Duplicate keys inside a book exclude that book, consistent with A1; top-level duplicates fail the run. If the duplicated key is exchange, list the book as "books[i]". So don't use STRICT_DUPLICATE_DETECTION globally; we'll design the duplicate check when we build parsing. No code yet.

> Tools: Write(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-input-decisions.md) · Bash(Add memory index entry)

### ⏺ Claude

OK. I've saved decisions A1–A6 to memory so they carry over to later sessions.

## Thursday 10 December 2026

### ❯ Tomas · 10:10

How we'll work from here: small steps. Only change what I ask for. For anything bigger than one function, give me a plan in a few bullets and wait for my OK. Be concise. Comments only where they point to the spec (e.g. "// Eq. 1a").

First piece: screening entries (section 2, first sentence, plus decision A1). Read pom.xml and follow the existing setup; don't change it without asking. If this step needs a dependency (e.g. Jackson to represent raw JSON values), propose it first. Use BigDecimal for all prices and sizes. Write the tests first, covering at least:
- valid entries are kept, including a number in exponent form (1e2)
- a zero or negative price or size
- non-numeric values: a numeric string, null, a boolean
- wrong-length entries: [], [p] and [p,s,x]
- an entry that isn't an array (a number, an object)
- a side with valid and invalid entries keeps only the valid ones
Show me the tests before you implement anything.

> Tools: Bash(Show build config and scripts) · Bash(Check latest Jackson 2 and 3 versions on Maven Central)

### ⏺ Claude

No JSON library is on the classpath yet, so this step needs a dependency. Here's my proposal before I write any tests.

**Dependency:** add `tools.jackson.core:jackson-databind:3.3.0` to `pom.xml`, compile scope. It's the current release. In Jackson 3, `JsonMapper` is immutable and its exceptions are unchecked. The other option is Jackson 2.x (latest 2.23.0); I'd only pick it if you prefer the older API.

**Shape the tests will target:**
- `record Level(BigDecimal price, BigDecimal size)`.
- `EntryScreen.screenSide(JsonNode side) → List<Level>`, which keeps valid entries in input order.
- Tests write each side as a JSON string. They parse it with the same `JsonMapper` the program will use, built with `USE_BIG_DECIMAL_FOR_FLOATS` so that `0.1` and `1e2` reach us as exact decimals rather than doubles.
- A "JSON number" check is `node.isNumber()`, so `"100"`, `null` and `true` fail it.

**Not in this step:** duplicate-key detection. The tree model silently keeps the last value for a repeated key. That's fine here, because entries are arrays and have no keys. We'll handle A6 when we build parsing.

Add jackson-databind 3.3.0 to `pom.xml`, then write the tests on that shape?

### ❯ Tomas · 10:13

Use jackson-databind 3.3.0 and that shape. Two additions to the tests:
- an integer price and size is kept and converted to BigDecimal exactly
- compare BigDecimals by value (compareTo / isEqualByComparingTo), never equals, since the tree may change a number's scale
Write the tests and show them to me before implementing.

> Tools: Edit(pom.xml) · Edit(pom.xml) · Write(src/test/java/com/example/obsi/EntryScreenTest.java) · Bash(Drop non-spec comments and show test file and pom diff)

### ⏺ Claude

I've added the dependency to `pom.xml` and written the tests in `src/test/java/com/example/obsi/EntryScreenTest.java`. Nothing is implemented yet, so the tests don't compile and haven't been run.

They need three things from the implementation: `Level`, `EntryScreen.screenSide`, and a shared `Json.MAPPER` (the program's `JsonMapper`, built with `USE_BIG_DECIMAL_FOR_FLOATS`).

```java
package com.example.obsi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Section 2, first sentence; decision A1.
class EntryScreenTest {

    @Test
    void keepsValidEntriesInInputOrder() {
        assertLevels(screen("[[100.0, 1.2], [99.8, 1.3]]"),
                level("100.0", "1.2"), level("99.8", "1.3"));
    }

    @Test
    void keepsExponentForm() {
        assertLevels(screen("[[1e2, 2.5E-1]]"), level("100", "0.25"));
    }

    @Test
    void convertsIntegersExactly() {
        assertLevels(screen("[[100, 3], [12345678901234567890, 1]]"),
                level("100", "3"), level("12345678901234567890", "1"));
    }

    @Test
    void convertsDecimalsExactlyWithoutGoingThroughDouble() {
        assertLevels(screen("[[100.12345678901234567890, 0.1]]"),
                level("100.12345678901234567890", "0.1"));
    }

    @Test
    void emptySideGivesNoLevels() {
        assertTrue(screen("[]").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[[0, 1]]", "[[0.0, 1]]", "[[-0.0, 1]]", "[[100, 0]]", "[[100, 0e0]]",
            "[[-100, 1]]", "[[100, -1]]", "[[-1e-9, 1]]",
            "[[\"100\", 1]]", "[[100, \"1\"]]",
            "[[null, 1]]", "[[100, null]]",
            "[[true, 1]]", "[[100, false]]",
            "[[[100], 1]]", "[[100, {\"size\": 1}]]",
            "[[]]", "[[100]]", "[[100, 1, 2]]",
            "[100]", "[{\"price\": 100, \"size\": 1}]", "[null]", "[\"100,1\"]"
    })
    void dropsInvalidEntry(String side) {
        assertTrue(screen(side).isEmpty(), () -> "expected no levels from " + side);
    }

    @Test
    void mixedSideKeepsOnlyValidEntriesInOrder() {
        var side = """
                [[100, 1], ["99", 1], [99, 0], [98.5, 2], [97], {"p": 1},
                 [96, 1, 1], [null, 1], [95, 3e0]]
                """;
        assertLevels(screen(side),
                level("100", "1"), level("98.5", "2"), level("95", "3"));
    }

    private static List<Level> screen(String sideJson) {
        return EntryScreen.screenSide(Json.MAPPER.readTree(sideJson));
    }

    private static Level level(String price, String size) {
        return new Level(new BigDecimal(price), new BigDecimal(size));
    }

    private static void assertLevels(List<Level> actual, Level... expected) {
        assertEquals(expected.length, actual.size(), () -> "levels: " + actual);
        for (int i = 0; i < expected.length; i++) {
            var e = expected[i];
            var a = actual.get(i);
            int at = i;
            assertEquals(0, e.price().compareTo(a.price()),
                    () -> "price at " + at + ": expected " + e.price() + ", got " + a.price());
            assertEquals(0, e.size().compareTo(a.size()),
                    () -> "size at " + at + ": expected " + e.size() + ", got " + a.size());
        }
    }
}
```

Beyond your list I added a few cases:
- **Exact decimals:** a 20-digit decimal, which fails if any value passes through a double.
- **Big integer:** a 20-digit integer, which takes a different number type in the JSON tree.
- **More zeros and negatives:** `-0.0`, `0e0` and `-1e-9`.
- **More non-numeric values:** a nested array, an object or `null` as an entry, and a string as an entry.
- **Empty side:** gives an empty list. Rejecting a side that isn't an array belongs to the book screen (A1), not here.

There's no AssertJ on the classpath, so I compare values with `compareTo` instead of `isEqualByComparingTo`.

### ❯ Tomas · 10:24

Tests look right. Implement Level, EntryScreen.screenSide and Json.MAPPER. Don't run the tests, I'll run them myself.

One adjustment to the comment rule i mentioned before: short comments that group test cases (like the "// zero or negative" ones you removed) are fine. Put those back.

> Tools: Edit(src/test/java/com/example/obsi/EntryScreenTest.java) · Write(src/main/java/com/example/obsi/Level.java) · Write(src/main/java/com/example/obsi/Json.java) · Write(src/main/java/com/example/obsi/EntryScreen.java) · Bash(Compile main and test sources without running tests) · Write(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-working-style.md) · Bash(Add working-style memory to index)

### ⏺ Claude

`Level`, `EntryScreen.screenSide` and `Json.MAPPER` are implemented, and the test-group comments are back. I compiled the main and test sources (`./mvnw test-compile`) to check the Jackson 3 API names, and they compile. I haven't run the tests.

- **`Level.java`:** a record of `price` and `size` as `BigDecimal`.
- **`Json.java`:** `MAPPER` is a `JsonMapper` built with `USE_BIG_DECIMAL_FOR_FLOATS`.
- **`EntryScreen.java`:** `screenSide` keeps an entry only if it's a 2-element array where both values are JSON numbers with a value above zero. It converts them with `decimalValue()` and returns an unmodifiable list in input order.

One addition you didn't ask for: `screenSide` throws `IllegalArgumentException` if the side itself isn't an array. Under A1 a non-array side excludes the book, so the caller has to check that first.

I've also saved your working rules to memory, including the comment exception for test groups.

### ❯ Tomas · 10:55

I made some changes to EntryScreenTest (used out-of-order prices in keepsValidEntriesInInputOrder (the old ones were already descending, so a sort would have passed), added a test for tiny positive values (1e-9), and added a test that a non-array side throws IllegalArgumentException)

Next: screening a book (section 2, second sentence, plus decisions A1 and A2). Tests first:
- a valid book, with levels that aren't sorted
- bids or asks missing or not an array
- a book that isn't an object (listed as "books[i]")
- an empty side after entry screening
- a crossed book (bid > ask) and a locked book (bid = ask)
- a missing, empty or non-string exchange name (listed as "books[i]")
- a book that lost some entries but still has both sides is NOT excluded
Show me the tests before you implement anything

> Tools: Write(src/test/java/com/example/obsi/BookScreenTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/BookScreenTest.java`. Nothing is implemented yet.

**Shape the tests target:**
- `record Book(String exchange, List<Level> bids, List<Level> asks)`, with `bestBid()` returning the max bid price and `bestAsk()` the min ask price.
- `BookScreen.screen(JsonNode book, int index)` returns a `BookScreen.Result`. That's a sealed interface with two cases: `Accepted(Book book)` or `Excluded(String label)`.
- The label is the exchange name when the name is valid, otherwise `"books[i]"`.
- The JSON in the tests uses single quotes for readability; a helper turns them into double quotes.

```java
package com.example.obsi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BookScreenTest {

    @Test
    void acceptsValidBookWithUnsortedLevels() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[99.0, 1], [100.0, 2], [99.5, 3]],
                 'asks': [[101.0, 1], [100.4, 2], [100.8, 3]]}
                """);
        assertEquals("Alpha", book.exchange());
        assertEquals(3, book.bids().size());
        assertEquals(3, book.asks().size());
        assertValue("100.0", book.bestBid());
        assertValue("100.4", book.bestAsk());
    }

    @Test
    void acceptsBookThatLostSomeEntriesButKeepsBothSides() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[100, 1], ['99', 1], [99, 0]],
                 'asks': [[101, 1], [0, 1], [102]]}
                """);
        assertEquals(1, book.bids().size());
        assertEquals(1, book.asks().size());
    }

    @Test
    void bestPricesUseOnlyScreenedEntries() {
        var book = accepted("""
                {'exchange': 'Alpha',
                 'bids': [[100, 1], [102, 0]],
                 'asks': [[101, 1], [99, -1]]}
                """);
        assertValue("100", book.bestBid());
        assertValue("101", book.bestAsk());
    }

    @Test
    void ignoresUnknownFields() {
        var book = accepted("""
                {'exchange': 'Alpha', 'venue': {'id': 7},
                 'bids': [[100, 1]], 'asks': [[101, 1]]}
                """);
        assertEquals("Alpha", book.exchange());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // missing
            "{'exchange': 'Alpha', 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]]}",
            "{'exchange': 'Alpha'}",
            // not an array
            "{'exchange': 'Alpha', 'bids': null, 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': {}, 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': 'x', 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': 5}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': true}",
            // empty after entry screening
            "{'exchange': 'Alpha', 'bids': [], 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': []}",
            "{'exchange': 'Alpha', 'bids': [[0, 1], ['100', 1]], 'asks': [[101, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[101]]}",
            // crossed
            "{'exchange': 'Alpha', 'bids': [[100.6, 1]], 'asks': [[100.5, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[99, 1], [100.6, 1]], 'asks': [[101, 1], [100.5, 1]]}",
            // locked, including equal values at different scales
            "{'exchange': 'Alpha', 'bids': [[100.5, 1]], 'asks': [[100.5, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100.5, 1]], 'asks': [[100.50, 1]]}",
            "{'exchange': 'Alpha', 'bids': [[100, 1]], 'asks': [[1e2, 1]]}"
    })
    void excludesBookUnderItsName(String book) {
        assertExcluded(book, 2, "Alpha");
    }

    @ParameterizedTest
    @ValueSource(strings = {"100", "'Alpha'", "[]", "[{'exchange': 'Alpha'}]", "null", "true"})
    void excludesNonObjectBookAsIndex(String book) {
        assertExcluded(book, 3, "books[3]");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // missing
            "{'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // empty
            "{'exchange': '', 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // not a string
            "{'exchange': null, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': 7, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': true, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': ['Alpha'], 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            "{'exchange': {'name': 'Alpha'}, 'bids': [[100, 1]], 'asks': [[101, 1]]}",
            // bad name and another problem
            "{'exchange': '', 'asks': [[101, 1]]}",
            "{'bids': [[100.6, 1]], 'asks': [[100.5, 1]]}"
    })
    void excludesBookWithBadNameAsIndex(String book) {
        assertExcluded(book, 0, "books[0]");
    }

    private static Book accepted(String book) {
        var result = BookScreen.screen(Json.MAPPER.readTree(json(book)), 0);
        return assertInstanceOf(BookScreen.Accepted.class, result).book();
    }

    private static void assertExcluded(String book, int index, String label) {
        var result = BookScreen.screen(Json.MAPPER.readTree(json(book)), index);
        assertEquals(label, assertInstanceOf(BookScreen.Excluded.class, result).label());
    }

    private static String json(String singleQuoted) {
        return singleQuoted.replace('\'', '"');
    }

    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + ", got " + actual);
    }
}
```

**Beyond your list:**
- **Hidden cross:** the first entries look fine, but the real best bid is above the real best ask.
- **Locked at different scales:** `100.5` vs `100.50`, and `100` vs `1e2`. A check using `equals()` would miss these.
- **Dropped entries don't count:** a zero-size bid above the ask doesn't cross the book.
- **Unknown fields:** a book with extra fields is still accepted (A4).
- **Bad name plus another problem:** the book is still labelled `"books[i]"`.

**Not in this step:**
- Duplicate exchange names across books, which fail the run (A2). That needs every book, so it belongs to the step that screens the whole snapshot.
- Duplicate keys inside a book (A6), which we'll handle at parsing.

Question: is a whitespace-only name like `"  "` empty, so the book is excluded as `"books[i]"`? As written, only `""` counts as empty and `"  "` passes as a name.

### ❯ Tomas · 11:12

Tests look good. My answer and two changes:
- A whitespace-only name ("  ") counts as empty: exclude the book as "books[i]" (use isBlank). Don't trim valid names; keep them exactly as given. Add a test for "  ".
- In acceptsBookThatLostSomeEntriesButKeepsBothSides, also assert the kept levels' values (100/1 and 101/1), not just the counts.
- In excludesNonObjectBookAsIndex, take each book from inside an array (readTree("[" + book + "]").get(0)), since in real input a book is always an array element.
Then implement Book and BookScreen.

> Tools: Bash(Show test sections to edit) · Read(src/test/java/com/example/obsi/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/BookScreenTest.java) · Write(src/main/java/com/example/obsi/Book.java) · Write(src/main/java/com/example/obsi/BookScreen.java) · Bash(Compile main and test sources without running tests) · Bash(Compile main and test sources, report exit code) · Edit(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-input-decisions.md)

### ⏺ Claude

I made the three test changes and implemented `Book` and `BookScreen`. Main and test sources compile (`./mvnw test-compile`). I haven't run the tests.

**Test changes:**
- **Blank name:** `"  "` is now in the bad-name cases and must be excluded as `"books[0]"`.
- **Kept values:** `acceptsBookThatLostSomeEntriesButKeepsBothSides` now also checks that the kept levels are 100/1 and 101/1.
- **Array element:** `excludesNonObjectBookAsIndex` reads each book as the first element of a wrapping array.

**`Book.java`:** `bestBid()` returns the highest bid price and `bestAsk()` the lowest ask price, compared by value.

**`BookScreen.screen(book, index)`** works in this order:
1. A book that isn't an object is excluded as `books[i]`.
2. A name that is missing, not a string, or blank (`isBlank`) is excluded as `books[i]`. A valid name is kept exactly as given, without trimming.
3. If `bids` or `asks` is missing or not an array, the book is excluded under its name.
4. Each side is screened with `EntryScreen.screenSide`. If either side ends up empty, or best bid ≥ best ask (compared with `compareTo`), the book is excluded under its name.
5. Otherwise the book is accepted.

Nothing yet tests that a name like `" Alpha "` is kept without trimming. Should I add that test?

### ❯ Tomas · 11:20

Change of decision on names: strip surrounding whitespace with String.strip() before any check. A name that's blank after stripping is excluded as "books[i]". Use the stripped name everywhere, including the duplicate-name check later, so " Alpha " and "Alpha" count as duplicates. Add a test: " Alpha " is accepted as "Alpha".

> Tools: Edit(src/main/java/com/example/obsi/BookScreen.java) · Edit(src/test/java/com/example/obsi/BookScreenTest.java)

### ⏺ Claude

I put a stray key in that test by mistake, so I'm fixing it. I'm also reordering the name check so it strips first and then checks, as you specified.

> Tools: Edit(src/test/java/com/example/obsi/BookScreenTest.java) · Edit(src/main/java/com/example/obsi/BookScreen.java) · Edit(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-input-decisions.md) · Bash(Compile sources and show the new test) · Edit(src/test/java/com/example/obsi/BookScreenTest.java)

### ⏺ Claude

Exchange names are now stripped with `String.strip()` before any check. Main and test sources compile; I haven't run the tests.

- **`BookScreen.java`:** the name must be a string, is then stripped, and if it's empty after stripping the book is excluded as `books[i]`. The stripped name is used both for accepted books (`Book.exchange()`) and for books excluded under their name (`Excluded.label()`). So the later duplicate-name check can compare those values directly, and `" Alpha "` and `"Alpha"` will count as duplicates.
- **`BookScreenTest.java`:** new test `stripsSurroundingWhitespaceFromName`, where `" Alpha "` is accepted as `"Alpha"`. The existing `"  "` case is still excluded as `books[0]`.

I've updated the saved name decision in memory to match.

### ❯ Tomas · 18:57

Next: the median and PED screen (section 2, from the mid-price formula onward). It takes the books that passed book screening; only those count toward the median. Mids and the even-count median are halves, which are exact in BigDecimal, so use no MathContext there. Compare without dividing: |mid - median| * 100 > limit * median, with the limit stored as 5 (percent) in a named constant. The screen is stateless (no re-entry state between snapshots) and swappable (an interface), because a later --new-ped flag adds a second rule.
Tests first:
- odd and even number of books (even: average of the middle two)
- a single book (PED 0, passes)
- no books: nothing kept, nothing excluded, no error
- PED exactly 5% passes; just above 5% is excluded
- two books with mids 100 and 120: the median is 110, each is about 9.1% away, both excluded
- excluded books keep input order
- the sample's mids (Alpha 100.20, Beta 100.25, Delta 150.00): only Delta is excluded
Show me the tests before you implement anything

> Tools: Write(src/test/java/com/example/obsi/BaselineDeviationScreenTest.java) · Bash(Remove explanatory comments from the new test, keep group comments) · Read(src/test/java/com/example/obsi/BaselineDeviationScreenTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/BaselineDeviationScreenTest.java`. Nothing is implemented yet.

**Shape the tests target:**
- **`DeviationScreen` interface:** one method, `Result apply(List<Book> books)`, with `record Result(List<Book> kept, List<Book> excluded)`. Both lists keep input order.
- **`BaselineDeviationScreen` implements it:**
  - `static final BigDecimal LIMIT_PERCENT = 5`.
  - A package-private `static BigDecimal median(List<BigDecimal>)`, so the median can be tested on its own.
  - The rule: `|mid − median| × 100 > LIMIT_PERCENT × median` excludes a book.
- **`Book.mid()`** (new): `(bestBid + bestAsk) / 2`, with no MathContext. A future `--new-ped` rule can reuse it.

```java
class BaselineDeviationScreenTest {

    private final DeviationScreen screen = new BaselineDeviationScreen();

    @Test
    void limitIsFivePercent() {
        assertValue("5", BaselineDeviationScreen.LIMIT_PERCENT);
    }

    // median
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

    // screen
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

    // boundary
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

    // order
    @Test
    void keptAndExcludedKeepInputOrder() {
        var result = screen.apply(List.of(
                withMid("High", "200"), withMid("A", "100"), withMid("Low", "10"),
                withMid("B", "100"), withMid("C", "101")));
        assertNames(result.kept(), "A", "B", "C");
        assertNames(result.excluded(), "High", "Low");
    }

    // sample input
    @Test
    void sampleExcludesOnlyDelta() {
        var result = screen.apply(List.of(
                book("Alpha", "100.0", "100.4"),
                book("Beta", "100.2", "100.3"),
                book("Delta", "149.0", "151.0")));
        assertNames(result.kept(), "Alpha", "Beta");
        assertNames(result.excluded(), "Delta");
    }

    // helpers: book(name, bid, ask) with one level of size 1 per side;
    // withMid(name, m) = book(name, m - 0.5, m + 0.5); decimals(...); assertNames(...);
    // assertValue(...) compares with compareTo
}
```

**Expected numbers:**
- **Even count:** mids 95, 100, 110, 120 give a median of 105. 100 and 110 are 4.76% away and pass; 95 (9.5%) and 120 (14.3%) are excluded.
- **Exactly 5%:** the median is 100.25, which isn't a round number, so this exercises the multiply-instead-of-divide comparison. 105.2625 and 95.2375 are exactly 5% away: 5.0125 × 100 = 501.25 = 5 × 100.25.
- **Just above:** one extra 0.00000001 on either side gives 501.250001 > 501.25, so both are excluded.
- **Order:** the median is 100, and High and Low are excluded in input order, not mid order.

`Result.excluded` holds `Book`s rather than names. The caller maps them to labels for the output.

### ❯ Tomas · 18:59

Tests look right. Implement DeviationScreen, BaselineDeviationScreen and Book.mid()

> Tools: Write(src/main/java/com/example/obsi/DeviationScreen.java) · Write(src/main/java/com/example/obsi/BaselineDeviationScreen.java) · Edit(src/main/java/com/example/obsi/Book.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`DeviationScreen`, `BaselineDeviationScreen` and `Book.mid()` are implemented. Main and test sources compile (`./mvnw test-compile`); I haven't run the tests.

- **`Book.mid()`:** returns `(bestBid + bestAsk) / 2`. It divides with no MathContext, which is exact because halving a decimal always terminates.
- **`DeviationScreen`:** the interface, with `Result apply(List<Book>)` and `record Result(List<Book> kept, List<Book> excluded)`.
- **`BaselineDeviationScreen`:**
  - **Constants:** `LIMIT_PERCENT = 5`.
  - **`median`:** sorts a copy of the values. It takes the middle value for an odd count, or the average of the middle two for an even count, again without a MathContext. It throws `IllegalArgumentException` on an empty list.
  - **`apply`:**
    - **Rule:** excludes a book when `|mid − median| × 100 > LIMIT_PERCENT × median`, comparing with `compareTo`. There's no division, so exactly 5% passes.
    - **Order:** books are added to `kept` or `excluded` in input order, and the returned lists are unmodifiable.
    - **No books:** returns two empty lists without computing a median.
    - **No state:** the class keeps no fields between calls.

### ❯ Tomas · 19:01

Add one test for median throws IllegalArgumentException on an empty list

> Tools: Edit(src/test/java/com/example/obsi/BaselineDeviationScreenTest.java) · Edit(src/test/java/com/example/obsi/BaselineDeviationScreenTest.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

I added `medianOfNoValuesThrows` to `BaselineDeviationScreenTest`, in the median group. It checks that `median(List.of())` throws `IllegalArgumentException`. The tests compile; I haven't run them.

### ❯ Tomas · 19:10

Next: consolidation (section 3, first paragraph). It takes the books kept by the deviation screen. Group prices by numeric value, not BigDecimal.equals, so 100.0 and 100.00 end up as one level (i think we could use a TreeMap for this since it compares with compareTo, keyed by price). Tests first:
- equal prices across books are summed
- duplicate prices inside one book are summed
- 100.0 and 100.00 in different books form one level
- bids sorted high to low, asks low to high
- a single book passes through, sorted
- the sample's Alpha + Beta gives:
  bids 100.2/0.8, 100.0/1.2, 99.8/2.3, 99.1/2.0, 99.0/2.0, 98.1/2.0, 98.0/2.0
  asks 100.3/0.8, 100.4/1.1, 100.6/2.4, 101.1/2.0, 101.2/2.0, 102.0/2.0, 102.1/2.0
Show me the tests before you implement anything.

> Tools: Write(src/test/java/com/example/obsi/ConsolidationTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/ConsolidationTest.java`. Nothing is implemented yet.

**Shape the tests target:** `Consolidation.consolidate(List<Book>)` returns `record ConsolidatedBook(List<Level> bids, List<Level> asks)`. The uncrossing step will work on that record. A TreeMap keyed by price fits: it groups keys with `compareTo`, so 100.0 and 100.00 share one key. Bids would use a reverse-order map.

```java
class ConsolidationTest {

    // summing
    @Test
    void sumsEqualPricesAcrossBooks() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100/1"), side("101/1")),
                book("B", side("100/2"), side("101/0.5"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/1.5");
    }

    @Test
    void sumsDuplicatePricesInsideOneBook() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100/1", "100/2"), side("101/1", "101/4"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/5");
    }

    @Test
    void groupsPricesByValueNotScale() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("100.0/1"), side("101.0/1")),
                book("B", side("100.00/2"), side("1.01e2/2"))));
        assertLevels(book.bids(), "100/3");
        assertLevels(book.asks(), "101/3");
    }

    // ordering
    @Test
    void sortsBidsHighToLowAndAsksLowToHigh() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("99/1", "101/1"), side("105/1", "103/1")),
                book("B", side("100/1"), side("104/1"))));
        assertLevels(book.bids(), "101/1", "100/1", "99/1");
        assertLevels(book.asks(), "103/1", "104/1", "105/1");
    }

    @Test
    void singleBookPassesThroughSorted() {
        var book = Consolidation.consolidate(List.of(
                book("A", side("99.5/2", "100/1", "99/3"), side("101/1", "102/2", "100.5/3"))));
        assertLevels(book.bids(), "100/1", "99.5/2", "99/3");
        assertLevels(book.asks(), "100.5/3", "101/1", "102/2");
    }

    // sample input
    @Test
    void sampleAlphaPlusBeta() {
        var book = Consolidation.consolidate(List.of(
                book("Alpha",
                        side("100.0/1.2", "99.8/1.3", "99.0/2.0", "98.0/2.0"),
                        side("100.4/1.1", "100.6/1.4", "101.2/2.0", "102.0/2.0")),
                book("Beta",
                        side("100.2/0.8", "99.8/1.0", "99.1/2.0", "98.1/2.0"),
                        side("100.3/0.8", "100.6/1.0", "101.1/2.0", "102.1/2.0"))));
        assertLevels(book.bids(),
                "100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0");
        assertLevels(book.asks(),
                "100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0");
    }

    // helpers: side("p/s", ...) builds levels from "price/size" strings;
    // assertLevels compares count, then each price and size with compareTo
}
```

**About the tests:**
- Several cases use unsorted input, so they fail if the code only concatenates the books.
- `groupsPricesByValueNotScale` also merges `101.0` with `1.01e2` on the ask side.
- `assertLevels` compares by value, so it doesn't matter which scale the merged key keeps.

Question: consolidating an empty list never happens, because the run fails first when no book survives. Should `consolidate` throw `IllegalArgumentException` on an empty list, with a test like the one for median, or just return empty sides?

### ❯ Tomas · 19:11

Tests look right. On the empty list: throw IllegalArgumentException, with a test, same as median. The pipeline reports "no book survives" before consolidation is ever reached. Then implement Consolidation and ConsolidatedBook

> Tools: Edit(src/test/java/com/example/obsi/ConsolidationTest.java) · Edit(src/test/java/com/example/obsi/ConsolidationTest.java) · Write(src/main/java/com/example/obsi/ConsolidatedBook.java) · Write(src/main/java/com/example/obsi/Consolidation.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`Consolidation` and `ConsolidatedBook` are implemented, and the empty-list test is added. Main and test sources compile; I haven't run the tests.

- **`ConsolidationTest`:** new test `noBooksThrows`, which checks that `consolidate(List.of())` throws `IllegalArgumentException`.
- **`ConsolidatedBook`:** a record of `bids` and `asks`.
- **`Consolidation.consolidate`:**
  - It throws `IllegalArgumentException` on an empty list.
  - It builds one TreeMap per side, keyed by price: reverse order for bids, natural order for asks.
  - It adds each level's size with `TreeMap.merge`. Keys are grouped by `compareTo`, so 100.0 and 100.00 become one level.
  - It returns each side as an unmodifiable list in map order.

When two prices merge, the level keeps the scale of the first one seen, so 100.0 stays 100.0 even after 100.00 is added. Only the value matters downstream, and the tests compare by value.

### ❯ Tomas · 19:17

Next: uncrossing (section 3, second paragraph). It takes a ConsolidatedBook and returns one. Check a residual size of zero with signum() == 0, not equals(BigDecimal.ZERO), since equals compares scale. This is the first step that can make the calculation fail. First propose in a few bullets how calculation failures are represented (they need a reason for the failure output, and the section 6 failures will reuse it), and wait for my OK. Then tests first:
- a book that isn't crossed is unchanged
- a partial fill: the smaller level is removed, the larger keeps its remainder
- equal sizes: both levels are removed
- crossing that spans several levels and needs several iterations
- a locked book (best bid = best ask) is uncrossed too
- one side runs out -> calculation failure; both sides run out together -> failure
- a residual of 0.0 is still removed (e.g. sizes 1.0 and 1 leave 0.0)
For each test, show how you derived the expected book

### ⏺ Claude

A proposal for representing calculation failures:

- **One unchecked exception.** `CalculationException extends RuntimeException` carries a `FailureReason`. A step that can fail (uncrossing now, Eq. 2 later) throws it. `Main` catches it once at the top, writes the failure JSON to stderr and exits nonzero. The alternative is a sealed success/failure type, but then every step has to pass failures along by hand. Exceptions keep the steps simple, since each failure ends the run.
- **`FailureReason` is an enum of the section 6 cases,** each with a fixed short message for the output:
  - `NO_BOOK_SURVIVES`, "no constituent book survives screening"
  - `UNCROSSING_EXHAUSTED`, "uncrossing exhausted one side of the book"
  - `NO_UTILIZED_DEPTH`, "no mid-spread cutoff crossing (Eq. 2 set is empty)"
  - Input errors (`MALFORMED_INPUT`, `INVALID_CALCULATION_TIME`, `DUPLICATE_EXCHANGE`, and the pre-parse errors from A5) go in the same enum, so the output code has one path for every failure.
- **Tests check the enum value, not the message text.** Wording can change without breaking tests.
- **`IllegalArgumentException` stays for programming errors only.** Examples are `median` or `consolidate` called with nothing. These are bugs, never a failure the user sees.
- **One open point:** whether a reason can add detail to its message, such as which argument was unknown. I'd allow an optional detail string on the exception and leave the enum message fixed.

OK to go ahead with this representation? Once you approve it, I'll write the uncrossing tests, with how each expected book was derived.

### ❯ Tomas · 19:21

Ok, including the optional detail string. One note: keep calculationTime out of the exception and the enum. The entry point echoes it whenever it was read and valid, and uses null only when it's missing or invalid or the input couldn't be read. We'll implement that at the output step. Go ahead with the uncrossing tests

> Tools: Write(src/test/java/com/example/obsi/UncrossingTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/UncrossingTest.java`. Nothing is implemented yet.

**Shape the tests target:**
- `Uncrossing.uncross(ConsolidatedBook)` returns a new `ConsolidatedBook`.
- When a side runs out it throws `CalculationException`, whose `reason()` is `FailureReason.UNCROSSING_EXHAUSTED`.
- `assertLevels` compares each price and size with `compareTo`.

```java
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

@Test void failsWhenBidSideRunsOut()       { assertExhausted(book(side("101/1"), side("100/2", "102/1"))); }
@Test void failsWhenAskSideRunsOut()       { assertExhausted(book(side("101/3", "99/1"), side("100/1"))); }
@Test void failsWhenBothSidesRunOutTogether() { assertExhausted(book(side("101/1"), side("100/1"))); }
@Test void failsWhenSideRunsOutAfterSeveralIterations() {
    assertExhausted(book(side("102/1", "101/1"), side("100/1.5", "101/1")));
}
```

(In the file the four failure tests are formatted normally.)

**How each expected book was derived.** Each step compares the best bid with the best ask and takes the smaller of their sizes (q) off both.

- **Not crossed:** 100 < 101 at the start, so nothing changes.
- **Partial fill, ask smaller:**
  1. 101 ≥ 100, q = min(3, 1) = 1. The bid 101 drops to 3 − 1 = 2. The ask 100 drops to 0 and is removed.
  2. 101 < 102, stop.
  - Result: bids 101/2, 99/1; asks 102/2.
- **Partial fill, bid smaller:**
  1. 101 ≥ 100, q = 1. The bid 101 drops to 0 and is removed. The ask 100 drops to 2.
  2. 99 < 100, stop.
  - Result: bids 99/1; asks 100/2, 102/1.
- **Equal sizes:**
  1. 101 ≥ 100, q = 2. Both drop to 0 and are removed.
  2. 99 < 102, stop.
- **Several levels:**
  1. 103/1 vs 99/1.5: q = 1. Bid 103 is removed; ask 99 drops to 0.5.
  2. 102/2 vs 99/0.5: q = 0.5. Ask 99 is removed; bid 102 drops to 1.5.
  3. 102/1.5 vs 100/1: q = 1. Ask 100 is removed; bid 102 drops to 0.5.
  4. 102/0.5 vs 101.5/2: q = 0.5. Bid 102 is removed; ask 101.5 drops to 1.5.
  5. 101 < 101.5, stop after 4 iterations.
  - Result: bids 101/1, 98/1; asks 101.5/1.5, 104/1.
- **Locked:**
  1. 100 ≥ 100, q = 0.4. The ask is removed; the bid drops to 0.6.
  2. 100 < 101, stop.
- **Locked at different scales:** the same as locked, but the bid is `100.0` against an ask of `100`. A check using `equals` would treat these as different prices and miss the lock.
- **Zero residual:**
  1. 101/1.0 vs 100/1: q = 1. The residuals are 1.0 − 1 = `0.0` and 1 − 1.0 = `0.0`. Both have `signum() == 0` and are removed. `equals(ZERO)` would be false for both, because the scale differs.
  2. 99 < 102, stop.
- **Bid side runs out:** 101/1 vs 100/2, q = 1. The only bid is removed, so the bid side is empty and the run fails.
- **Ask side runs out:** 101/3 vs 100/1, q = 1. The only ask is removed, so the run fails.
- **Both sides run out together:** 101/1 vs 100/1, q = 1. Both are removed and both sides are empty, so the run fails.
- **Runs out after several iterations:**
  1. 102/1 vs 100/1.5: q = 1. Bid 102 is removed; ask 100 drops to 0.5.
  2. 101/1 vs 100/0.5: q = 0.5. Ask 100 is removed; bid 101 drops to 0.5.
  3. 101/0.5 vs 101/1 (locked): q = 0.5. Bid 101 is removed. The bid side is empty, so the run fails.

I added three cases beyond your list: locked at different scales, a partial fill in each direction, and a run-out after several iterations.

### ❯ Tomas · 19:31

Tests and derivations check out. Implement Uncrossing, CalculationException and FailureReason

> Tools: Write(src/main/java/com/example/obsi/FailureReason.java) · Write(src/main/java/com/example/obsi/CalculationException.java) · Write(src/main/java/com/example/obsi/Uncrossing.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`FailureReason`, `CalculationException` and `Uncrossing` are implemented. Main and test sources compile; I haven't run the tests.

- **`FailureReason`:** an enum with a fixed message for each value. It has the values from the proposal you approved: `MALFORMED_INPUT`, `INVALID_CALCULATION_TIME`, `DUPLICATE_EXCHANGE`, `NO_BOOK_SURVIVES`, `UNCROSSING_EXHAUSTED` and `NO_UTILIZED_DEPTH`. The pre-parse reasons (A5) aren't in yet; I'll add them at the argument-handling step, once their names are settled.
- **`CalculationException`:** unchecked. It has `reason()` and `detail()`, where the detail is optional. Its message is the reason's message, followed by `": " + detail` when there is one. It doesn't carry `calculationTime`.
- **`Uncrossing.uncross`:**
  - Each side is a deque.
  - **Loop:** while the best bid ≥ the best ask (`compareTo`), it takes both best levels off, subtracts the smaller size from each, and puts back any level whose residual has `signum() != 0`.
  - **Exhaustion:** if either side is empty after the loop, it throws `UNCROSSING_EXHAUSTED`.
  - **Result:** a new `ConsolidatedBook` with unmodifiable lists; the input book isn't modified.

A `ConsolidatedBook` that has an empty side before uncrossing starts also throws `UNCROSSING_EXHAUSTED`. That can't happen in the pipeline, because every book that survives screening has both sides.

### ❯ Tomas · 19:37

Next: the price-volume curves (section 4, Eq. 1a-1e) on the uncrossed book. Take v as a BigDecimal and implement Eq. 1c/1d as written, with s as a named constant 1. Cumulative sums are exact BigDecimal additions compared with compareTo, and midPV is a half with no MathContext. Propose how "undefined" (v beyond the total depth) is represented, since utilized depth will need it. Midspread (Eq. 1f) comes in the next step. Tests first:
- cumulative size exactly equal to v picks that level (sample: bid cumulative at 100.0 is 0.8 + 1.2 = 2.0, so bidPV(2) = 100.0)
- cumulative just below v moves to the next level (sample: ask cumulative 1.9 < 2, so askPV(2) = 100.6)
- the ceiling: askPV(1.5) equals askPV(2)
- v beyond total depth is undefined (sample: v = 13, total depth 12.3)
- the sample for v = 1..12:
  askPV 100.4, 100.6, 100.6, 100.6, 101.1, 101.1, 101.2, 101.2, 102.0, 102.0, 102.1, 102.1
  bidPV 100.0, 100.0, 99.8, 99.8, 99.1, 99.1, 99.0, 99.0, 98.1, 98.1, 98.0, 98.0
  midPV 100.2, 100.3, 100.2, 100.2, 100.1, 100.1, 100.1, 100.1, 100.05, 100.05, 100.05, 100.05
For each expected value, show how you derived it

> Tools: Write(src/test/java/com/example/obsi/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/PriceVolumeCurvesTest.java)

### ⏺ Claude

**How "undefined" is represented:** each curve returns `Optional<BigDecimal>`, empty when the curve is undefined at v. midPV is defined only when both askPV and bidPV are. Utilized depth can then check `isPresent()` at v_i and v_{i+1}. I wrote the tests on this basis; if you'd rather have something else, they need changing.

**Shape the tests target:** `new PriceVolumeCurves(ConsolidatedBook)`, with:
- `static final BigDecimal SPACING = 1`
- `unspacedAskPV(v)` and `unspacedBidPV(v)` for Eq. 1a/1b. These are package-private, so the ceiling can be tested on its own.
- `askPV(v)`, `bidPV(v)` and `midPV(v)` for Eq. 1c–1e.

The tests are in `src/test/java/com/example/obsi/PriceVolumeCurvesTest.java`. Nothing is implemented yet.

```java
private static final PriceVolumeCurves SAMPLE = new PriceVolumeCurves(new ConsolidatedBook(
        side("100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0"),
        side("100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0")));

@Test void spacingIsOne() { assertValue("1", PriceVolumeCurves.SPACING); }

@Test void cumulativeSizeEqualToVPicksThatLevel() { assertValue("100.0", SAMPLE.bidPV(v("2"))); }

@Test void cumulativeSizeJustBelowVMovesToNextLevel() { assertValue("100.6", SAMPLE.askPV(v("2"))); }

@Test void spacedCurveUsesCeilingOfV() {
    assertValue("100.4", SAMPLE.unspacedAskPV(v("1.5")));
    assertValue("100.6", SAMPLE.askPV(v("1.5")));
    assertEquals(0, SAMPLE.askPV(v("2")).orElseThrow().compareTo(SAMPLE.askPV(v("1.5")).orElseThrow()));
}

@Test void vBeyondTotalDepthIsUndefined() {
    assertTrue(SAMPLE.askPV(v("13")).isEmpty());
    assertTrue(SAMPLE.bidPV(v("13")).isEmpty());
    assertTrue(SAMPLE.midPV(v("13")).isEmpty());
}

@Test void vEqualToTotalDepthIsUndefinedOnceSpaced() {
    assertValue("102.1", SAMPLE.unspacedAskPV(v("12.3")));
    assertTrue(SAMPLE.askPV(v("12.3")).isEmpty());
}

@Test void midIsUndefinedWhenOnlyOneSideIsDefined() {
    var curves = new PriceVolumeCurves(new ConsolidatedBook(side("99/2"), side("101/5")));
    assertValue("101", curves.askPV(v("3")));
    assertTrue(curves.bidPV(v("3")).isEmpty());
    assertTrue(curves.midPV(v("3")).isEmpty());
}

@ParameterizedTest
@CsvSource({
        "1,  100.4, 100.0, 100.2",   "2,  100.6, 100.0, 100.3",
        "3,  100.6, 99.8,  100.2",   "4,  100.6, 99.8,  100.2",
        "5,  101.1, 99.1,  100.1",   "6,  101.1, 99.1,  100.1",
        "7,  101.2, 99.0,  100.1",   "8,  101.2, 99.0,  100.1",
        "9,  102.0, 98.1,  100.05",  "10, 102.0, 98.1,  100.05",
        "11, 102.1, 98.0,  100.05",  "12, 102.1, 98.0,  100.05"
})
void sampleCurves(String v, String ask, String bid, String mid) { ... }
```

(In the file the CSV rows are one per line.)

**Derivation.** The sample book is the same before and after uncrossing, because 100.2 < 100.3. Cumulative sizes:

| Level | Ask price | Ask cumulative | Bid price | Bid cumulative |
|---|---|---|---|---|
| 1 | 100.3 | 0.8 | 100.2 | 0.8 |
| 2 | 100.4 | 0.8 + 1.1 = 1.9 | 100.0 | 0.8 + 1.2 = 2.0 |
| 3 | 100.6 | 1.9 + 2.4 = 4.3 | 99.8 | 2.0 + 2.3 = 4.3 |
| 4 | 101.1 | 6.3 | 99.1 | 6.3 |
| 5 | 101.2 | 8.3 | 99.0 | 8.3 |
| 6 | 102.0 | 10.3 | 98.1 | 10.3 |
| 7 | 102.1 | 12.3 | 98.0 | 12.3 |

Eq. 1a/1b pick the first level where the cumulative size is ≥ v, with the cumulative size before it < v. For whole-number v, ⌈v⌉ = v.

| v | askPV (why) | bidPV (why) | midPV |
|---|---|---|---|
| 1 | 0.8 < 1 ≤ 1.9 → 100.4 | 0.8 < 1 ≤ 2.0 → 100.0 | (100.4 + 100.0) / 2 = 100.2 |
| 2 | 1.9 < 2 ≤ 4.3 → 100.6 | 0.8 < 2 ≤ 2.0 → 100.0 | (100.6 + 100.0) / 2 = 100.3 |
| 3 | 1.9 < 3 ≤ 4.3 → 100.6 | 2.0 < 3 ≤ 4.3 → 99.8 | (100.6 + 99.8) / 2 = 100.2 |
| 4 | 1.9 < 4 ≤ 4.3 → 100.6 | 2.0 < 4 ≤ 4.3 → 99.8 | 100.2 |
| 5 | 4.3 < 5 ≤ 6.3 → 101.1 | 4.3 < 5 ≤ 6.3 → 99.1 | (101.1 + 99.1) / 2 = 100.1 |
| 6 | 4.3 < 6 ≤ 6.3 → 101.1 | 4.3 < 6 ≤ 6.3 → 99.1 | 100.1 |
| 7 | 6.3 < 7 ≤ 8.3 → 101.2 | 6.3 < 7 ≤ 8.3 → 99.0 | (101.2 + 99.0) / 2 = 100.1 |
| 8 | 6.3 < 8 ≤ 8.3 → 101.2 | 6.3 < 8 ≤ 8.3 → 99.0 | 100.1 |
| 9 | 8.3 < 9 ≤ 10.3 → 102.0 | 8.3 < 9 ≤ 10.3 → 98.1 | (102.0 + 98.1) / 2 = 100.05 |
| 10 | 8.3 < 10 ≤ 10.3 → 102.0 | 8.3 < 10 ≤ 10.3 → 98.1 | 100.05 |
| 11 | 10.3 < 11 ≤ 12.3 → 102.1 | 10.3 < 11 ≤ 12.3 → 98.0 | (102.1 + 98.0) / 2 = 100.05 |
| 12 | 10.3 < 12 ≤ 12.3 → 102.1 | 10.3 < 12 ≤ 12.3 → 98.0 | 100.05 |
| 13 | 12.3 < 13, no level left → undefined | same → undefined | undefined |

**The other tests:**
- **Ceiling:** the unspaced curve at 1.5 gives 0.8 < 1.5 ≤ 1.9 → 100.4. The spaced curve uses ⌈1.5⌉ = 2, giving 100.6, which equals askPV(2).
- **v equal to total depth (added):** the unspaced curve at 12.3 gives 10.3 < 12.3 ≤ 12.3 → 102.1. The spaced curve uses ⌈12.3⌉ = 13, which is undefined.
- **One side defined (added):** bids total 2 and asks total 5. At v = 3, askPV = 101 (0 < 3 ≤ 5), bidPV is undefined (2 < 3), so midPV is undefined.

Question: as written, Eq. 1a gives no level for v ≤ 0, because no cumulative sum is below v. Eq. 2 only samples v ≥ 1, so this never comes up in the pipeline. Should v ≤ 0 return empty, as the formula implies, or throw `IllegalArgumentException` like other calls that can't happen? Either way I'll add a test.

### ❯ Tomas · 19:42

Tests and derivation check out. Optional is fine. For v <= 0, throw IllegalArgumentException with a test, same as median and consolidate. A non-positive v can only come from a bug in the caller, and returning empty would hide it as "undefined". Then implement PriceVolumeCurves

> Tools: Edit(src/test/java/com/example/obsi/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/PriceVolumeCurvesTest.java) · Write(src/main/java/com/example/obsi/PriceVolumeCurves.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`PriceVolumeCurves` is implemented, and the v ≤ 0 test is added. Main and test sources compile; I haven't run the tests.

- **Test `nonPositiveVThrows`:** for v = `0`, `0.0`, `-0.5` and `-1`, all five curve methods throw `IllegalArgumentException`. I included `-0.5` because the ceiling would turn it into 0, so it checks that the guard runs before spacing.
- **`PriceVolumeCurves`:**
  - **Eq. 1a/1b:** `unspacedAskPV` and `unspacedBidPV` add up level sizes exactly in BigDecimal. They return the price of the first level whose running total is ≥ v (`compareTo`), or empty if the side runs out first.
  - **Eq. 1c/1d:** `askPV` and `bidPV` first space v as `s⌈v/s⌉`, using `divide(SPACING, 0, CEILING) × SPACING`, with `SPACING = 1`.
  - **Eq. 1e:** `midPV` is `(ask + bid) / 2` with no MathContext, and is empty if either side is undefined.
  - **Guard:** every method checks `v.signum() > 0` before spacing, so the error message shows the v the caller passed.
  - **Comments:** each method points to its equation.

Each call scans its side from the top. That's fine for books this size.

### ❯ Tomas · 19:49

Next: utilized depth (Eq. 1f and Eq. 2), using PriceVolumeCurves. Put D = 0.005 in a named constant. Compare without dividing: midSV <= D becomes askPV <= (1 + D) * midPV, and midSV > D becomes askPV > (1 + D) * midPV. Sample v_i = i * SPACING for i = 1, 2, 3...; a candidate v_i counts only when the curves are defined at both v_i and v_(i+1). An empty set throws CalculationException with NO_UTILIZED_DEPTH. Tests first:
- the sample gives v_T = 4: midSV(4) = 0.4/100.2 ≈ 0.0040 <= D and midSV(5) = 1.0/100.1 ≈ 0.0100 > D, with no other crossing
- several crossings: v_T is the largest
- midSV exactly equal to D at v counts as <= D; exactly D at v + 1 is not > D
- the last defined v can't be a candidate (v + 1 is undefined)
- no crossing before the curves end -> NO_UTILIZED_DEPTH
- depth too small for two consecutive samples -> NO_UTILIZED_DEPTH
For each expected value, show how you derived it

> Tools: Write(src/test/java/com/example/obsi/UtilizedDepthTest.java) · Edit(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-working-style.md)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/UtilizedDepthTest.java`. Nothing is implemented yet. Writing them turned up a problem with the "several crossings" case, which I explain after the derivations.

**Shape the tests target:**
- `UtilizedDepth.of(PriceVolumeCurves)` returns v_T as a `BigDecimal`, and throws `CalculationException(NO_UTILIZED_DEPTH)` when there's none.
- `MID_SPREAD_CUTOFF = 0.005`.
- A sample v counts as within the cutoff when askPV ≤ 1.005 × midPV, and above it when askPV > 1.005 × midPV.

Every test book uses size 1 per level, so v = k reads level k, except the sample and the two depth tests.

```java
@Test void cutoffIsHalfPercent() { assertValue("0.005", UtilizedDepth.MID_SPREAD_CUTOFF); }

@Test void sampleGivesFour() {
    var curves = curves(
            side("100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0"),
            side("100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0"));
    assertValue("4", UtilizedDepth.of(curves));
}

@Test void severalCrossingsGiveTheLargest() {
    var curves = curves(
            side("99.8/1", "99.7/1", "99.6/1", "99.5/1", "99.4/1", "99.3/1"),
            side("100.2/1", "101.0/1", "100.1/1", "101.2/1", "100.0/1", "101.5/1"));
    assertValue("5", UtilizedDepth.of(curves));
}

@Test void midSpreadExactlyAtCutoffCountsAsWithin() {
    assertValue("1", UtilizedDepth.of(curves(side("199/1", "198/1"), side("201/1", "202/1"))));
}

@Test void midSpreadExactlyAtCutoffAtNextSampleIsNotAbove() {
    assertNoUtilizedDepth(curves(side("199.5/1", "199/1"), side("200.5/1", "201/1")));
}

@Test void lastDefinedSampleIsNotACandidate() {
    assertNoUtilizedDepth(curves(side("99.9/1", "99.8/1"), side("100.1/1", "100.2/1")));
}

@Test void noCrossingBeforeCurvesEnd() {
    assertNoUtilizedDepth(curves(side("99/1", "98/1", "97/1"), side("101/1", "102/1", "103/1")));
}

@Test void depthForOnlyOneSample() { assertNoUtilizedDepth(curves(side("99.9/1.5"), side("100.1/1.5"))); }

@Test void depthForNoSample()      { assertNoUtilizedDepth(curves(side("99.9/0.5"), side("100.1/0.5"))); }
```

**Derivations.** "Limit" below means 1.005 × midPV.

**Sample, v_T = 4.** The curve values are from the previous step:

| v | askPV | midPV | limit | within? | midSV |
|---|---|---|---|---|---|
| 1 | 100.4 | 100.2 | 100.701 | 100.4 ≤ 100.701 yes | 0.2/100.2 ≈ 0.0020 |
| 2 | 100.6 | 100.3 | 100.8015 | yes | 0.3/100.3 ≈ 0.0030 |
| 3 | 100.6 | 100.2 | 100.701 | yes | 0.4/100.2 ≈ 0.0040 |
| 4 | 100.6 | 100.2 | 100.701 | yes | ≈ 0.0040 |
| 5 | 101.1 | 100.1 | 100.6005 | 101.1 > 100.6005 no | 1.0/100.1 ≈ 0.0100 |
| 6 | 101.1 | 100.1 | 100.6005 | no | ≈ 0.0100 |
| 7, 8 | 101.2 | 100.1 | 100.6005 | no | ≈ 0.0110 |
| 9, 10 | 102.0 | 100.05 | 100.55025 | no | ≈ 0.0195 |
| 11, 12 | 102.1 | 100.05 | 100.55025 | no | ≈ 0.0205 |
| 13 | undefined | | | | |

The candidates are v = 1 to 11, since v = 12 has no defined v = 13. The only switch from within to above is 4 → 5, so v_T = 4.

**Several crossings, v_T = 5:**

| v | ask | bid | mid | limit | within? |
|---|---|---|---|---|---|
| 1 | 100.2 | 99.8 | 100.0 | 100.5 | yes |
| 2 | 101.0 | 99.7 | 100.35 | 100.85175 | no → v = 1 is a candidate |
| 3 | 100.1 | 99.6 | 99.85 | 100.34925 | yes |
| 4 | 101.2 | 99.5 | 100.35 | 100.85175 | no → v = 3 is a candidate |
| 5 | 100.0 | 99.4 | 99.7 | 100.1985 | yes |
| 6 | 101.5 | 99.3 | 100.4 | 100.902 | no → v = 5 is a candidate |
| 7 | undefined | | | | |

The largest of {1, 3, 5} is 5.

**midSV exactly D at v, v_T = 1.** For midSV to equal D exactly, ask/bid must equal 1.005/0.995 = 201/199.
- v = 1: ask 201, bid 199, mid 200, limit 201. 201 ≤ 201, so it's within (midSV = 1/200 = 0.005).
- v = 2: ask 202, bid 198, mid 200. 202 > 201, so it's above.
- If the code used `<` instead of `≤`, v = 1 wouldn't count and the run would fail.

**midSV exactly D at v + 1, fails:**
- v = 1: ask 200.5, bid 199.5, mid 200, limit 201. 200.5 ≤ 201, within.
- v = 2: ask 201, bid 199, mid 200. 201 ≤ 201 is within, not above.
- v = 3 is undefined, so there's no candidate. If the code used `≥` for "above", it would return 1.

**Last defined sample, fails:**
- v = 1: ask 100.1, mid 100.0, limit 100.5, within.
- v = 2: ask 100.2, within.
- v = 3 is undefined, so v = 2 isn't a candidate. If the code treated "undefined" as above the cutoff, it would return 2.

**No crossing, fails:** every v has mid 100 and limit 100.5. The asks 101, 102 and 103 are all above it.

**Depth for only one sample, fails:** both sides total 1.5. At v = 1 the book is within (100.1 ≤ 100.5). v = 2 is undefined because 2 > 1.5.

**Depth for no sample, fails:** both sides total 0.5, so v = 1 is already undefined.

**The problem: "several crossings" can't happen in a valid book.** midSV = ask/mid − 1 = (a − b)/(a + b). It rises as the ask a rises (∂/∂a = 2b/(a+b)² > 0) and as the bid b falls (∂/∂b = −2a/(a+b)² < 0). In an uncrossed consolidated book, the ask never falls as v grows and the bid never rises. So midSV never decreases, and there's at most one crossing.

To get three crossings, `severalCrossingsGiveTheLargest` puts its asks out of order (100.2, 101.0, 100.1, …). `ConsolidatedBook` doesn't enforce ordering, so the test can build that book. It does exercise the `max` in Eq. 2 as written, but on input the pipeline can never produce.

Keep that test, or drop it?

### ❯ Tomas · 19:56

Derivations check out, and your monotonicity argument is right. Keep the test: Eq. 2 is written as a maximum, and the test stops anyone from simplifying it to "first crossing". Rename it so its purpose is clear (something like takesLargestCrossingOnUnorderedCurves). Then implement UtilizedDepth

> Tools: Edit(src/test/java/com/example/obsi/UtilizedDepthTest.java) · Write(src/main/java/com/example/obsi/UtilizedDepth.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

I renamed the test to `takesLargestCrossingOnUnorderedCurves` and implemented `UtilizedDepth`. Main and test sources compile; I haven't run the tests.

- **Constants:** `MID_SPREAD_CUTOFF = 0.005`, plus a private `CUTOFF_FACTOR = 1 + D = 1.005`.
- **Within the cutoff:** for each sample v, a helper returns empty if askPV or midPV is undefined. Otherwise it returns whether askPV ≤ 1.005 × midPV, compared with `compareTo`. "Above" is the negation, askPV > 1.005 × midPV, so a midSV of exactly D only ever counts as within.
- **`of(curves)`:**
  - It walks v = s, 2s, 3s, … and stops as soon as v or v + s is undefined.
  - It records v whenever v is within and v + s is above. It keeps going after a crossing, so the last one recorded is the largest, as Eq. 2's maximum requires.
  - With no candidate, it throws `NO_UTILIZED_DEPTH`.
- **Termination:** the loop always ends, because the curves are undefined beyond the book's total depth.

### ❯ Tomas · 20:03

Next: the weights and the index value (section 5, Eq. 3). It takes the curves and v_T as inputs. Put the 0.3 in lambda = 1 / (0.3 * v_T) in a named constant, and the published precision (2 decimals) in another. Sample v = s, 2s, ..., v_T, as in utilized depth. Implementation:
- weights lambda * e^(-lambda * v) computed with StrictMath.exp
- convert each weight exactly with new BigDecimal(double)
- numerator = sum of midPV(v) * w and NF = sum of w, both exact BigDecimal sums
- one division with MathContext.DECIMAL128, then setScale(2, RoundingMode.HALF_UP)
Expose the unrounded value as well as the published one, for testing. Tests first:
- v_T = 1 gives exactly midPV(1)
- all mids equal to 100.225 publish 100.23 for every v_T from 1 to 60 (a HALF_UP tie)
- the sample with v_T = 4: unrounded within 1e-10 of 100.2254812795646, published 100.23
For each expected value, show how you derived it

> Tools: Bash(Recompute sample weights and index with exact decimal sums) · Write(src/test/java/com/example/obsi/IndexValueTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/IndexValueTest.java`. Nothing is implemented yet.

**Shape the tests target:**
- `IndexValue.compute(PriceVolumeCurves curves, BigDecimal utilizedDepth)` returns `record Result(BigDecimal unrounded, BigDecimal published)`.
- `LAMBDA_DEPTH_FACTOR = 0.3`, as a double because λ is computed in double.
- `PUBLISHED_SCALE = 2`.

```java
@Test void constants() {
    assertEquals(0.3, IndexValue.LAMBDA_DEPTH_FACTOR);
    assertEquals(2, IndexValue.PUBLISHED_SCALE);
}

@Test void utilizedDepthOneGivesExactlyFirstMid() {
    var result = IndexValue.compute(SAMPLE, new BigDecimal("1"));
    assertValue("100.2", result.unrounded());
    assertValue("100.20", result.published());
    assertEquals(2, result.published().scale());
}

@ParameterizedTest
@MethodSource("depthsOneToSixty")            // IntStream.rangeClosed(1, 60)
void equalMidsAtHalfUpTiePublishRoundedUp(int utilizedDepth) {
    var flat = curves(side("100.0/60"), side("100.45/60"));
    var result = IndexValue.compute(flat, BigDecimal.valueOf(utilizedDepth));
    assertValue("100.225", result.unrounded());
    assertValue("100.23", result.published());
}

@Test void sampleWithUtilizedDepthFour() {
    var result = IndexValue.compute(SAMPLE, new BigDecimal("4"));
    var error = result.unrounded().subtract(new BigDecimal("100.2254812795646")).abs();
    assertTrue(error.compareTo(new BigDecimal("1e-10")) <= 0, ...);
    assertValue("100.23", result.published());
}
```

`SAMPLE` is the uncrossed sample book from the curve tests.

**Derivations:**

**v_T = 1.**
- There's one weight, w₁ = λe^(−λ), with λ = 1/0.3.
- The numerator is midPV(1) × w₁ and NF is w₁.
- midPV(1) = 100.2 (from the curve table), so the quotient is exactly 100.2. It has 4 digits, well within DECIMAL128's 34, so it isn't rounded.
- Published: `100.20`, at scale 2. I added the scale check because the output prints this value.

**All mids 100.225, v_T = 1 to 60.**
- The book is bid 100.0/60 and ask 100.45/60, so midPV(v) = (100.0 + 100.45) / 2 = 100.225 for every v up to 60.
- With exact sums, numerator = Σ 100.225 × wᵥ = 100.225 × Σ wᵥ = 100.225 × NF. That holds whatever the weights are, so the quotient is exactly 100.225.
- 100.225 is an exact tie at 2 decimals, and HALF_UP gives 100.23.
- The test also checks that the unrounded value is exactly 100.225. Any error that crept in from going through double would show up there, and with a value like 100.22499… it would publish 100.22.

**Sample, v_T = 4.**
- λ = 1/(0.3 × 4). In double, 0.3 × 4 = 1.2, so λ = 0.8333333333333334.

| v | e^(−λv) | wᵥ = λe^(−λv) | midPV |
|---|---|---|---|
| 1 | 0.4345982085070782 | 0.3621651737558985 | 100.2 |
| 2 | 0.1888756028375618 | 0.1573963356979682 | 100.3 |
| 3 | 0.0820849986238988 | 0.06840416551991567 | 100.2 |
| 4 | 0.0356739933472524 | 0.029728327789376997 | 100.2 |

- NF = Σ wᵥ ≈ 0.61769400276315939.
- Numerator = Σ midPV × wᵥ ≈ 61.908678710438368.
- OBSI = numerator / NF ≈ **100.22548127956462**.
- A shortcut check: every mid is 100.2 except v = 2, which is 0.1 higher. So OBSI = 100.2 + 0.1 × w₂/NF = 100.2 + 0.1 × 0.25481279564619349 = 100.225481279564619.
- Published: the third decimal is 5 followed by nonzero digits, so it rounds up to **100.23** (not a tie).

I checked these numbers in Python, using exact decimal conversions of the double weights. Python's `math.exp` may differ from `StrictMath.exp` in the last bit; the 1e-10 tolerance covers that and the remaining digits.

### ❯ Tomas · 20:06

Tests and derivations check out. Implement IndexValue

> Tools: Write(src/main/java/com/example/obsi/IndexValue.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`IndexValue` is implemented. Main and test sources compile; I haven't run the tests.

- **Constants:** `LAMBDA_DEPTH_FACTOR = 0.3` and `PUBLISHED_SCALE = 2`.
- **`compute(curves, utilizedDepth)`:**
  1. Computes λ = 1 / (0.3 × v_T) in double.
  2. For each v = s, 2s, …, v_T, computes the weight λ × `StrictMath.exp(−λv)` and converts it exactly with `new BigDecimal(double)`.
  3. Adds midPV(v) × w to the numerator and w to NF. Both are exact BigDecimal sums.
  4. Makes one division with `MathContext.DECIMAL128`. The published value is that result with `setScale(2, HALF_UP)`.
  5. Returns `Result(unrounded, published)`.
- **NF is never zero:** λv is at most 1/0.3 ≈ 3.33, so no weight rounds to 0.

I added two guards, both for bugs in the caller, like the earlier ones; neither has a test yet:
- **Non-positive v_T** throws `IllegalArgumentException`.
- **Undefined midPV(v) for some v ≤ v_T** also throws `IllegalArgumentException`. That can't happen with a v_T from `UtilizedDepth`, because it requires the curves to be defined up to v_T + 1.

Should I add tests for those two guards?

### ❯ Tomas · 20:09

Yes, add tests for both guards

> Tools: Edit(src/test/java/com/example/obsi/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/IndexValueTest.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

I added both guard tests to `IndexValueTest`. They compile; I haven't run them.

- **`nonPositiveUtilizedDepthThrows`:** checks that a v_T of `0`, `0.0` or `-1` throws `IllegalArgumentException`.
- **`undefinedMidAtOrBelowUtilizedDepthThrows`:** uses a book with 2 units on each side, bid 100.0 and ask 100.4. midPV(1) and midPV(2) are both 100.2. midPV(3) is undefined because the cumulative size is 2 < 3, so v_T = 3 throws `IllegalArgumentException` when the loop reaches v = 3.

### ❯ Tomas · 20:14

Next: wire the calculation into one pipeline (sections 2-6). Plan first, in a few bullets, and wait for my OK. Inputs: the books JSON array (top-level parsing is the next step) and a DeviationScreen, passed in so --new-ped can plug in another rule. Output: the published value, the utilized depth and the excluded exchanges; failures throw CalculationException. Requirements:
- each book keeps its input index, so excludedExchanges lists structural and PED exclusions together in input order
- duplicate exchange names fail the run with DUPLICATE_EXCHANGE (A2), compared on stripped names across all books with a usable name, accepted or excluded; "books[i]" labels are not names
- no book left after the screens -> NO_BOOK_SURVIVES
Note: uncrossing can't exhaust a side here, since every book is uncrossed on its own, so the lowest bid and the highest ask are never consumed. That failure stays covered by UncrossingTest only. Tests, after the plan:
- the sample end to end, read from data/sample-input.json: 100.23, depth 4, excluded [Gamma, Delta]
- a PED-excluded book that comes before a structurally excluded one keeps input order
- no book survives, including two books that are both PED-excluded (mids 100 and 120)
- an empty Eq. 2 set reaches the pipeline as NO_UTILIZED_DEPTH
- duplicate names, including " Alpha " vs "Alpha", fail with DUPLICATE_EXCHANGE
- a book excluded under a padded name is listed by its stripped name
- two books that cross after merging are uncrossed before the curves (show how you derived the expected value)

### ⏺ Claude

Your note on uncrossing holds. Any ask level belongs to some book e, and is at least e's best ask, which is above e's best bid, which is at least the lowest bid overall. So the lowest bid is strictly below every ask and is never consumed. The same argument works for the highest ask.

**Plan:**
- **Entry point:** `ObsiCalculation.calculate(JsonNode books, DeviationScreen screen)` returns `record CalculationResult(BigDecimal value, BigDecimal utilizedDepth, List<String> excludedExchanges)`, where `value` is the published 2-decimal value. A `books` node that isn't an array throws `IllegalArgumentException`, because top-level validation belongs to the next step.
- **Order of steps:**
  1. Screen each book with `BookScreen.screen(book, i)`.
  2. Check for duplicate names.
  3. Run `screen.apply(accepted)`.
  4. Throw `NO_BOOK_SURVIVES` if nothing is kept.
  5. Then `consolidate` → `uncross` → `new PriceVolumeCurves` → `UtilizedDepth.of` → `IndexValue.compute`.

  The duplicate check runs before the deviation screen, because it's an input error and should win over the other failures.
- **A change to `BookScreen.Excluded`:** today it carries only the label, so a book named literally `"books[3]"` would look the same as an unnamed book. I'd change it to `Excluded(int index, Optional<String> exchange)` and keep `label()` as a method that returns the name or `"books[i]"`. `BookScreenTest` only calls `label()`, so it needs no change.
- **Duplicate check:** collect the stripped names of accepted books plus excluded books that have a name. The first repeat throws `CalculationException(DUPLICATE_EXCHANGE, name)`, with the name as the detail.
- **Input order of exclusions:** each exclusion is recorded as an (index, label) pair. Structural exclusions take their index from `Excluded`. PED exclusions take theirs from a name→index map of the accepted books; names are unique once the duplicate check has passed. The pairs are sorted by index and the labels are output.
- **Sample test:** reads `data/sample-input.json` relative to the project root, which is the working directory when Maven runs tests. It passes `.get("books")` and `new BaselineDeviationScreen()`.

**Questions:**
1. Are duplicate names compared case-sensitively? Under my plan, `"Alpha"` and `"alpha"` are two different exchanges.
2. Should the `DUPLICATE_EXCHANGE` failure include the duplicated name as its detail?

Go ahead with this plan, including the change to `BookScreen.Excluded`?

### ❯ Tomas · 20:24

I agree with the plan, including the change to BookScreen.Excluded. Answers:
1. Case-sensitive: "Alpha" and "alpha" are different names. We strip surrounding whitespace but don't normalize case.
2. Yes, include the duplicated name as the detail.
Go ahead with the tests.

> Tools: Write(src/test/java/com/example/obsi/ObsiCalculationTest.java)

### ⏺ Claude

The tests are in `src/test/java/com/example/obsi/ObsiCalculationTest.java`. Nothing is implemented yet.

**Shape the tests target:** `ObsiCalculation.calculate(JsonNode books, DeviationScreen)` returns `ObsiCalculation.CalculationResult(value, utilizedDepth, excludedExchanges)`.

**Helpers:**
- `good(name)` is a valid book: bids 99.9/1 and 99.0/5, asks 100.1/1 and 101.0/5.
- `calculate(...)` builds the books array from single-quoted JSON and runs it with `BaselineDeviationScreen`.
- `assertFails(reason, ...)` and `assertDuplicate(name, ...)` check the reason, plus the detail for duplicates.

```java
@Test void sampleEndToEnd() throws Exception {
    var input = Json.MAPPER.readTree(Files.readString(Path.of("data/sample-input.json")));
    var result = ObsiCalculation.calculate(input.get("books"), BASELINE);
    assertValue("100.23", result.value());
    assertEquals(2, result.value().scale());
    assertValue("4", result.utilizedDepth());
    assertEquals(List.of("Gamma", "Delta"), result.excludedExchanges());
}

@Test void pedExclusionBeforeStructuralExclusionKeepsInputOrder() {
    var result = calculate(
            "{'exchange': 'Far', 'bids': [[149, 1]], 'asks': [[151, 1]]}",
            good("A"),
            "{'exchange': 'Bad', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
            good("B"));
    assertValue("100.00", result.value());
    assertValue("2", result.utilizedDepth());
    assertEquals(List.of("Far", "Bad"), result.excludedExchanges());
}

@Test void noBookSurvivesStructuralScreen() {
    assertFails(NO_BOOK_SURVIVES,
            "{'exchange': 'A', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
            "{'exchange': 'B', 'asks': [[100, 1]]}");
}
@Test void noBookSurvivesWhenBothArePedExcluded() {
    assertFails(NO_BOOK_SURVIVES,
            "{'exchange': 'A', 'bids': [[99.5, 10]], 'asks': [[100.5, 10]]}",
            "{'exchange': 'B', 'bids': [[119.5, 10]], 'asks': [[120.5, 10]]}");
}
@Test void noBookSurvivesWithNoBooks() { assertFails(NO_BOOK_SURVIVES); }

@Test void emptyEq2SetFailsWithNoUtilizedDepth() {
    assertFails(NO_UTILIZED_DEPTH, "{'exchange': 'A', 'bids': [[99.9, 2]], 'asks': [[100.1, 2]]}");
}

@Test void duplicateNamesFail()           { assertDuplicate("Alpha", good("Alpha"), good("Beta"), good("Alpha")); }
@Test void paddedNameDuplicatesPlainName() { assertDuplicate("Alpha", good(" Alpha "), good("Alpha")); }
@Test void duplicateAmongExcludedBooksFailsBeforeNoBookSurvives() {
    assertDuplicate("Alpha",
            "{'exchange': 'Alpha', 'bids': [[101, 1]], 'asks': [[100, 1]]}",
            "{'exchange': 'Alpha', 'asks': [[100, 1]]}");
}
@Test void namesDifferingOnlyInCaseAreNotDuplicates() {
    assertEquals(List.of(), calculate(good("Alpha"), good("alpha")).excludedExchanges());
}
@Test void indexLabelIsNotAName() {
    var result = calculate(good("books[1]"), "{'bids': [[99.9, 1]], 'asks': [[100.1, 1]]}");
    assertEquals(List.of("books[1]"), result.excludedExchanges());
}

@Test void bookExcludedUnderPaddedNameIsListedStripped() {
    var result = calculate(good("Alpha"), "{'exchange': ' Gamma ', 'bids': [[101, 1]], 'asks': [[100, 1]]}");
    assertEquals(List.of("Gamma"), result.excludedExchanges());
}

@Test void booksThatCrossAfterMergingAreUncrossedBeforeTheCurves() {
    var result = calculate(
            "{'exchange': 'X', 'bids': [[100.0, 1], [99.0, 5]], 'asks': [[100.4, 1], [101.0, 5]]}",
            "{'exchange': 'Y', 'bids': [[100.6, 0.5], [99.5, 5]], 'asks': [[100.8, 1], [101.5, 5]]}");
    assertValue("100.40", result.value());
    assertValue("1", result.utilizedDepth());
    assertEquals(List.of(), result.excludedExchanges());
}
```

**Derivations:**

**k good books give v_T = k and a value of 100.00.**
- Merged, k good books have bids 99.9/k and 99.0/5k, and asks 100.1/k and 101.0/5k.
- For v ≤ k, mid = 100 and the ask 100.1 ≤ 1.005 × 100 = 100.5, so it's within the cutoff.
- For v = k+1 to 6k, mid = 100 and the ask 101 > 100.5, so it's above.
- So v_T = k, every mid is 100, and the value is 100.00.

**PED before structural.**
- The structurally valid mids are Far 150, A 100 and B 100, so the median is 100.
- Far is 50% away and is excluded by PED. Bad is crossed and is excluded structurally.
- In input order that's [Far, Bad]. A and B make 2 good books, so v_T = 2 and the value is 100.00.

**No book survives.**
- In the structural case, A is crossed and B has no bids.
- In the PED case, the mids are 100 and 120, the median is 110, and each is 9.1% away.

**No books at all.** An empty array is the right type, so A1 doesn't make it an input error. I'm treating it as `NO_BOOK_SURVIVES`. Tell me if you'd rather it be an input error.

**Empty Eq. 2 set.**
- With one book, the median is its own mid, so it passes PED.
- At v = 1 and 2, the mid is 100 and the ask 100.1 ≤ 100.5, so both are within.
- v = 3 is undefined because the depth is 2, so there's no crossing.

**Duplicates.**
- **Plain duplicate:** indexes 0 and 2 are both "Alpha".
- **Padded name:** " Alpha " is stripped to "Alpha", so the detail is the stripped name.
- **Both duplicates excluded:** one is crossed and one has no bids. The run would otherwise fail with `NO_BOOK_SURVIVES`, so this also checks that the duplicate check comes first.
- **Case:** "Alpha" and "alpha" are 2 good books, so nothing is excluded.
- **Index label vs name:** the book at index 0 is literally named "books[1]". The book at index 1 has no name, so its label is "books[1]" too. That's not a duplicate, because labels aren't names. The result has v_T = 1 and excluded ["books[1]"].

**Padded name excluded.** " Gamma " is crossed, so it's excluded and listed as "Gamma".

**Cross after merging, 100.40.**
- Each book is uncrossed on its own: X has 100.0 < 100.4 and Y has 100.6 < 100.8.
- PED: the mids are 100.2 and 100.7, and the median is 100.45. Each is 0.25 away: 25 ≤ 5 × 100.45 = 502.25, so both pass.
- Merged: bids 100.6/0.5, 100.0/1, 99.5/5, 99.0/5; asks 100.4/1, 100.8/1, 101.0/5, 101.5/5.
- Uncrossing: 100.6 ≥ 100.4, q = 0.5. Bid 100.6 is removed and ask 100.4 drops to 0.5. Then 100.0 < 100.4, so it stops.
- Cumulative sizes: asks 0.5 (100.4), 1.5 (100.8), 6.5 (101.0), 11.5 (101.5); bids 1 (100.0), 6 (99.5), 11 (99.0).
- v = 1:
  - Ask: 0.5 < 1 ≤ 1.5, so 100.8. Bid: 1 ≥ 1, so 100.0.
  - Mid 100.4, limit 1.005 × 100.4 = 100.902. 100.8 ≤ 100.902, within.
- v = 2:
  - Ask: 1.5 < 2 ≤ 6.5, so 101.0. Bid: 1 < 2 ≤ 6, so 99.5.
  - Mid 100.25, limit 100.75125. 101.0 > 100.75125, above.
- So v_T = 1 and the value is midPV(1) = **100.40**.
- Skipping the uncrossing would give a different answer:
  - At v = 1 the ask would be 100.4 and the bid 100.0, for a mid of 100.2, within.
  - At v = 2 the ask would be 100.8 and the bid 99.5, for a mid of 100.15. The limit is 100.65075, so above.
  - That gives v_T = 1 and a value of **100.20**, so the test detects missing uncrossing.

### ❯ Tomas · 20:32

Tests and derivations check out. An empty books array stays NO_BOOK_SURVIVES, as decided earlier (it's the right type, so it isn't an input error). Implement ObsiCalculation and the BookScreen.Excluded change

> Tools: Read(src/main/java/com/example/obsi/BookScreen.java) · Edit(src/main/java/com/example/obsi/BookScreen.java) · Write(src/main/java/com/example/obsi/ObsiCalculation.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

`ObsiCalculation` is implemented, and `BookScreen.Excluded` is changed. Main and test sources compile; I haven't run the tests.

- **`BookScreen.Excluded`:** now `Excluded(int index, Optional<String> exchange)`. Its `label()` method returns the stripped name, or `"books[i]"` when there's no usable name. The screening logic hasn't changed. `BookScreenTest` compiles unchanged because it only calls `label()`.
- **`ObsiCalculation.calculate(books, deviationScreen)`:**
  - **Input check:** a `books` node that isn't an array throws `IllegalArgumentException`.
  - **Screening:** each book is screened with its index. Accepted and named-excluded books add their stripped name to a set. The first repeat throws `DUPLICATE_EXCHANGE` with the name as the detail. This happens during screening, before the deviation screen, so it wins over `NO_BOOK_SURVIVES`. Unnamed books add nothing, so `"books[i]"` labels never count as names.
  - **Exclusions in input order:** structural exclusions go into a TreeMap keyed by index. PED exclusions are added to the same map, using a name→index map of the accepted books; names are unique at that point. The TreeMap's values give `excludedExchanges` in input order.
  - **No survivors:** if nothing is kept after the deviation screen, it throws `NO_BOOK_SURVIVES`. That covers an empty `books` array too.
  - **Calculation:** consolidate → uncross → curves → `UtilizedDepth.of` → `IndexValue.compute`. The result holds the published value, v_T and the exclusion list.

### ❯ Tomas · 20:43

Make these small changes in ObsiCalculation without changing behavior for the existing tests:
1. Before calling deviationScreen.apply(...), if no book was accepted, throw CalculationException(FailureReason.NO_BOOK_SURVIVES). Keep the existing check after the deviation screen too.
2. Treat a null books node the same as a non-array: throw IllegalArgumentException("books must be a JSON array").
Add tests for both cases

> Tools: Edit(src/main/java/com/example/obsi/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/ObsiCalculation.java) · Edit(src/test/java/com/example/obsi/ObsiCalculationTest.java) · Bash(Compile main and test sources without running tests)

### ⏺ Claude

I made both changes in `ObsiCalculation` and added tests for them. Everything compiles; I haven't run the tests.

1. **No accepted books:** `calculate` now throws `NO_BOOK_SURVIVES` before calling `deviationScreen.apply` when no book was accepted. The check after the deviation screen is still there.
2. **Null `books`:** a null `books` node now throws `IllegalArgumentException("books must be a JSON array")`, the same as a non-array.

New tests in `ObsiCalculationTest`:
- **`noAcceptedBookFailsWithoutCallingTheDeviationScreen`** passes in a deviation screen that throws `AssertionError` if it's called. It runs that screen with a single crossed book and with an empty `books` array, and expects `NO_BOOK_SURVIVES` both times. So it fails if the early check is removed.
- **`nullBooksThrows`** calls `calculate(null, …)` and checks for `IllegalArgumentException` with exactly that message.

Existing tests should behave the same: the cases where no book survives still fail with the same reason, just earlier, and the duplicate check still runs first.

*Local command: `/restart` (20:56)*

### ❯ Tomas · 22:50

Let's do some refactor before parsing and output. Restructuring only: no behavior changes, no changed expected values, all tests passing after each step. We'll go one step at a time.
Code standard from now on:
- Each method does esentially one thing. Methods that compute or transform are verbs, queries and accessors can be nouns. Few parameters.
- Names say what things are, with no abbreviations except the spec's own (askPV, v_T, PED).
- Named constants for meaningful numbers and strings, obvious literals (0, 1, the 2 in a midpoint) stay inline.
- Immutable by default: records, unmodifiable collections, never modify an input.
- No null returns, use Optional for a value that may be absent, but not for fields or parameters.
- Fail fast: IllegalArgumentException for programming errors, the domain exception for failures the user sees. Never swallow an exception.
- Package-private by default, public only what another package needs.
- Readable over clever, no abstractions we don't need yet, no dead code.
- Tests: one behavior per test, named after that behavior, with inputs written out in full.
No changes yet, I'll send the first step next.

> Tools: Read(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-working-style.md) · Write(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-code-standard.md) · Bash(Add code-standard memory to index)

### ⏺ Claude

Got it; no changes until you send the first step. I've saved the standard to memory so it applies in later sessions too.

Places where the current code already conflicts with it:
- **Optional as a field:** `BookScreen.Excluded` stores its name in `Optional<String> exchange`.
- **Public without need:** `Level`, `Book`, `ConsolidatedBook`, `FailureReason` and `CalculationException`, along with their accessors and constructors, are public even though everything is in one package.
- **Inputs not copied:** records that hold lists (`Book`, `ConsolidatedBook`, `DeviationScreen.Result`) don't copy them, so a caller can pass in a list that can still be modified.
- **Tests that check more than one behavior:**
  - `BookScreenTest.acceptsValidBookWithUnsortedLevels` asserts both the levels and the best prices.
  - `ObsiCalculationTest.noAcceptedBookFailsWithoutCallingTheDeviationScreen` covers both the crossed-book case and the empty-array case.
  - `PriceVolumeCurvesTest.nonPositiveVThrows` checks five methods in one test.
  - The helpers `side`, `level` and `assertLevels` are copied across several test classes.

One question: "all tests passing after each step" means someone runs them. So far you've run the tests yourself. Should I run `./mvnw test` after each refactor step and show you the result, or keep leaving that to you?

### ❯ Tomas · 22:55

I'll keep running the tests myself. Your findings are noted, we'll handle each one in its own step later

Step 1 only, test code only: remove duplicated test helpers.
- Create two package-private classes in the calculation test package: TestData for building inputs, and ObsiAssertions for custom assertions.
- TestData: level("price/size"), side(...), json(singleQuoted), curves(bids, asks), and the consolidated sample book as one named constant.
- ObsiAssertions: assertValue (BigDecimal and Optional overloads) and assertLevels.
- Use one form everywhere: EntryScreenTest switches from level(price, size) and assertLevels(Level...) to the "price/size" string form.
- Keep helpers used by a single test class where they are (accepted, assertExcluded, withMid, assertNames, good, assertFails, assertExhausted, the book(...) builders).
- Keep each test's own inputs written out in full.
Don't touch main code.

> Tools: Bash(List test files and their helper methods) · Bash(Show repo status and file layout) · Bash(Show all test files) · Read(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/6790eb8c-35fb-465b-928c-e90a5f14cc1e/tool-re...) · Write(src/test/java/com/example/obsi/calculation/TestData.java) · Write(src/test/java/com/example/obsi/calculation/ObsiAssertions.java)

### ⏺ Claude

I'm creating the shared helpers `TestData` and `ObsiAssertions`; next I'll switch each test class over to them.

> Tools: Edit(src/test/java/com/example/obsi/calculation/ObsiAssertions.java) · Read(src/test/java/com/example/obsi/calculation/BaselineDeviationScreenTest.java) · Read(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Read(src/test/java/com/example/obsi/calculation/ConsolidationTest.java) · Read(src/test/java/com/example/obsi/calculation/EntryScreenTest.java) · Read(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Read(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Read(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Read(src/test/java/com/example/obsi/calculation/UncrossingTest.java) · Read(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java)

### ⏺ Claude

Now the edits, one file at a time. BaselineDeviationScreenTest:

> Tools: Edit(src/test/java/com/example/obsi/calculation/BaselineDeviationScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BaselineDeviationScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/ConsolidationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ConsolidationTest.java)

### ⏺ Claude

EntryScreenTest, switching to the "price/size" form:

> Tools: Edit(src/test/java/com/example/obsi/calculation/EntryScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/EntryScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/EntryScreenTest.java)

### ⏺ Claude

IndexValueTest and ObsiCalculationTest:

> Tools: Edit(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java)

### ⏺ Claude

PriceVolumeCurvesTest, UncrossingTest and UtilizedDepthTest:

> Tools: Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/UncrossingTest.java) · Edit(src/test/java/com/example/obsi/calculation/UncrossingTest.java) · Edit(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java) · Edit(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java) · Edit(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java)

### ⏺ Claude

Compiling, then checking for leftover duplicates and unused imports:

> Tools: Bash(Compile tests, find duplicate helpers and unused imports)

### ⏺ Claude

Step 1 is done: the duplicated test helpers now live in one place each. Only test code changed. The tests compile, and I checked there are no leftover copies of the helpers and no unused imports. I haven't run the tests.

- **`TestData`** (new): `level("price/size")`, `side(...)`, `json(singleQuoted)`, `curves(bids, asks)`, and `SAMPLE_CONSOLIDATED_BOOK`.
- **`ObsiAssertions`** (new): `assertValue` for `BigDecimal` and for `Optional<BigDecimal>`, and `assertLevels(actual, "price/size"...)`. I renamed its loop variables from `e`/`a`/`at` to `expectedLevel`/`actualLevel`/`levelPosition` to fit the no-abbreviations rule.
- **Test classes:**
  - **All nine:** their own copies of these helpers are removed and they use the shared ones through static imports.
  - **`EntryScreenTest`:** now writes expected levels in the `"price/size"` form, with the same values as before.
  - **`IndexValueTest`, `PriceVolumeCurvesTest`, `UtilizedDepthTest`:** build their sample curves from `SAMPLE_CONSOLIDATED_BOOK`.
  - **`PriceVolumeCurvesTest`:** `midIsUndefinedWhenOnlyOneSideIsDefined` uses `curves(...)` instead of building the curves inline.
  - **`ObsiCalculationTest.books`:** uses `json(...)` instead of its own quote replacement.

Kept where they were, as you asked:
- the helpers used by a single class (`accepted`, `assertExcluded`, `withMid`, `assertNames`, `decimals`, `good`, `assertFails`, `assertDuplicate`, `assertExhausted`, `v`, `screen`, the `book(...)` builders)
- the expected levels in `ConsolidationTest.sampleAlphaPlusBeta`, which are still written out in full

`BookScreenTest.acceptsBookThatLostSomeEntriesButKeepsBothSides` still checks each kept level's price and size with separate `assertValue` calls; `assertLevels(book.bids(), "100/1")` would check the same thing in one call. I left it unchanged because it wasn't in this step.

### ❯ Tomas · 23:18

I made a few test changes myself (added SAMPLE_CURVES to TestData and used it in the curve, depth and index tests, rewrote ObsiAssertions.assertLevels with assertAll so every mismatched level is reported, used assertLevels in
acceptsBookThatLostSomeEntriesButKeepsBothSides, and changed paddedNameDuplicatesPlainName to use "Beta", so the duplicate tests don't all use the same name)

Step 2 only, test code only:
- Split noAcceptedBookFailsWithoutCallingTheDeviationScreen into two tests: one for a single crossed book, one for an empty books array.
- In PriceVolumeCurvesTest.nonPositiveVThrows, wrap the five checks in assertAll so every failing method is reported.
Don't touch main code.

> Tools: Bash(Show the test to split and imports) · Read(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Read(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Bash(Compile tests and show changed files)

### ⏺ Claude

Step 2 is done. Only `ObsiCalculationTest` and `PriceVolumeCurvesTest` changed, and they compile. I haven't run the tests.

- **`ObsiCalculationTest`:** `noAcceptedBookFailsWithoutCallingTheDeviationScreen` is now two tests:
  - `singleCrossedBookFailsWithoutCallingTheDeviationScreen`
  - `emptyBooksFailsWithoutCallingTheDeviationScreen`

  Both expect `NO_BOOK_SURVIVES`. The deviation screen that fails if called is now a shared constant, `SCREEN_THAT_MUST_NOT_RUN`, so both tests use it without repeating it.
- **`PriceVolumeCurvesTest.nonPositiveVThrows`:** the five `assertThrows` checks are wrapped in `assertAll`, so every method that fails to throw is reported.

Your edits renamed `sampleCurves` in `PriceVolumeCurvesTest` to `SAMPLE_CURVESCurves`. It looks like a find-and-replace of `SAMPLE` also caught the test name. I left it, since it wasn't part of this step. Should I rename it back to `sampleCurves`?

### ❯ Tomas · 23:29

Step 3 only: one place for the section 7 parameters, and named constants for strings.
- Create a package-private final class ObsiParameters holding the section 7 values: PED_LIMIT_PERCENT (5), MID_SPREAD_CUTOFF (0.005), SPACING (1), LAMBDA_DEPTH_FACTOR (0.3) and PUBLISHED_SCALE (2). Remove these constants from BaselineDeviationScreen, UtilizedDepth, PriceVolumeCurves and IndexValue, and use ObsiParameters instead.
- Keep derived values private where they're used (HUNDRED, the 1 + D cutoff factor).
- In BookScreen, put the field names "exchange", "bids" and "asks" in private constants, and the "books[i]" label format in a named constant.
- Replace the four constant tests (limitIsFivePercent, cutoffIsHalfPercent, spacingIsOne, constants) with one ObsiParametersTest that checks every value against section 7.
No behavior changes.

> Tools: Bash(Show files to change and constant usages) · Bash(Find all usages of the constants and the constant tests) · Read(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Read(src/main/java/com/example/obsi/calculation/UtilizedDepth.java) · Read(src/main/java/com/example/obsi/calculation/PriceVolumeCurves.java) · Read(src/main/java/com/example/obsi/calculation/IndexValue.java) · Read(src/main/java/com/example/obsi/calculation/BookScreen.java) · Write(src/main/java/com/example/obsi/calculation/ObsiParameters.java) · Edit(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Edit(src/main/java/com/example/obsi/calculation/UtilizedDepth.java) · Edit(src/main/java/com/example/obsi/calculation/UtilizedDepth.java) · Edit(src/main/java/com/example/obsi/calculation/PriceVolumeCurves.java) · Edit(src/main/java/com/example/obsi/calculation/PriceVolumeCurves.java) · Edit(src/main/java/com/example/obsi/calculation/IndexValue.java) · Edit(src/main/java/com/example/obsi/calculation/IndexValue.java) · Edit(src/main/java/com/example/obsi/calculation/IndexValue.java)

### ⏺ Claude

Now BookScreen's string constants:

> Tools: Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java)

### ⏺ Claude

Now the tests: remove the four constant tests and add ObsiParametersTest.

> Tools: Read(src/test/java/com/example/obsi/calculation/BaselineDeviationScreenTest.java) · Read(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Read(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Read(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java) · Edit(src/test/java/com/example/obsi/calculation/BaselineDeviationScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/PriceVolumeCurvesTest.java) · Edit(src/test/java/com/example/obsi/calculation/IndexValueTest.java) · Edit(src/test/java/com/example/obsi/calculation/UtilizedDepthTest.java) · Write(src/test/java/com/example/obsi/calculation/ObsiParametersTest.java) · Bash(Compile and check for unused imports in main and test) · Bash(Check main sources for unused imports)

### ⏺ Claude

Step 3 is done. Main and test sources compile, and no imports were left unused. I haven't run the tests.

- **`ObsiParameters`** (new, package-private): holds `PED_LIMIT_PERCENT = 5`, `MID_SPREAD_CUTOFF = 0.005`, `SPACING = 1`, `LAMBDA_DEPTH_FACTOR = 0.3` and `PUBLISHED_SCALE = 2`. Each keeps the type it had before.
- **Constants removed from the step classes:**
  - **`BaselineDeviationScreen`** loses `LIMIT_PERCENT`; `HUNDRED` stays private there.
  - **`UtilizedDepth`** loses `MID_SPREAD_CUTOFF`; `CUTOFF_FACTOR` (1 + D) stays private and is now built from `ObsiParameters.MID_SPREAD_CUTOFF`.
  - **`PriceVolumeCurves`** loses `SPACING`, and **`IndexValue`** loses `LAMBDA_DEPTH_FACTOR` and `PUBLISHED_SCALE`.

  All of them now read these values as `ObsiParameters.X`.
- **`BookScreen`:** new private constants `EXCHANGE_FIELD`, `BIDS_FIELD`, `ASKS_FIELD` and `INDEX_LABEL_FORMAT = "books[%d]"`. The label is built with `String.format(Locale.ROOT, …)`. Without `Locale.ROOT`, `%d` follows the default locale and some locales print non-ASCII digits, which would change the label.
- **Tests:**
  - `limitIsFivePercent`, `cutoffIsHalfPercent`, `spacingIsOne` and `constants` are removed.
  - The new `ObsiParametersTest` has one test per value: `pedLimitIsFivePercent`, `midSpreadCutoffIsHalfPercent`, `spacingIsOne`, `lambdaDepthFactorIsPointThree` and `publishedScaleIsTwoDecimals`.

### ❯ Tomas · 23:35

Step 4 only: each method does one thing. Restructuring only, no behavior changes. Targets:
- ObsiCalculation.calculate should read as a short sequence of named steps (screen the books, check duplicate names, apply the deviation screen, compute the index).
- BookScreen.screen: extract the name reading and the checks (sides present, crossed book) into small well-named methods.
- IndexValue.compute: extract lambda and the weight at a given v.
First give me a short plan listing each new method with its name and signature, and wait for my OK. Keep parameters to two or fewer where you can. If a step needs to return several things, propose a small record rather than many parameters.

> Tools: Bash(Show the current pipeline code)

### ⏺ Claude

Here's the plan for step 4. Nothing has changed yet.

**`ObsiCalculation.calculate` becomes four named steps:**
```java
static CalculationResult calculate(JsonNode books, DeviationScreen deviationScreen) {
    var screened = screenBooks(books);
    requireUniqueNames(screened);
    var survivors = applyDeviationScreen(screened, deviationScreen);
    return computeIndex(survivors);
}
```
New private methods:
- `List<BookScreen.Result> screenBooks(JsonNode books)`: throws `IllegalArgumentException` on null or non-array, then screens each book with its index. Results stay in input order, so a result's position is its index.
- `void requireUniqueNames(List<BookScreen.Result> screened)`: walks the results in input order and throws `DUPLICATE_EXCHANGE` at the first repeated name.
- `Optional<String> exchangeName(BookScreen.Result result)`: the book's name for an accepted result, the optional name for an excluded one.
- `Survivors applyDeviationScreen(List<BookScreen.Result> screened, DeviationScreen deviationScreen)`: throws `NO_BOOK_SURVIVES` before and after the deviation screen, as now.
- `List<Book> acceptedBooks(List<BookScreen.Result> screened)`
- `List<String> excludedExchanges(List<BookScreen.Result> screened, List<Book> pedExcluded)`: walks the results in input order. It takes an excluded result's label, and an accepted book's name if that book is in `pedExcluded`. This replaces the TreeMap and the name→index map.
- `CalculationResult computeIndex(Survivors survivors)`: consolidate → uncross → curves → v_T → value, then builds the result.
- New `private record Survivors(List<Book> kept, List<String> excludedExchanges)`, which copies both lists.

Why behavior stays the same:
- **Duplicates:** `BookScreen.screen` never throws. So screening every book first and then checking names in input order reports the same first duplicate as the current interleaved loop. The duplicate check still runs before both `NO_BOOK_SURVIVES` checks.
- **Exclusions:** PED-excluded books are a subset of the accepted ones, and names are unique by then. So walking the results in input order gives the same list as the TreeMap.

**`BookScreen.screen`:**
```java
static Result screen(JsonNode book, int index) {
    var exchange = exchangeName(book);
    if (exchange.isEmpty()) return unnamed(index);
    if (!hasSideArrays(book)) return named(index, exchange.get());
    var screened = screenSides(book, exchange.get());
    if (hasEmptySide(screened) || isCrossedOrLocked(screened)) return named(index, exchange.get());
    return new Accepted(screened);
}
```
New private methods:
- `Optional<String> exchangeName(JsonNode book)`: empty if the book isn't an object, the name isn't a string, or it's blank after stripping. Otherwise the stripped name.
- `boolean hasSideArrays(JsonNode book)`: `bids` and `asks` are both arrays. It would use `path(...)`, where a missing field gives a node whose `isArray()` is false, so the explicit null checks go away with the same result.
- `Book screenSides(JsonNode book, String exchange)`: runs `EntryScreen.screenSide` on both sides.
- `boolean hasEmptySide(Book book)`
- `boolean isCrossedOrLocked(Book book)`: best bid ≥ best ask. It's only called after `hasEmptySide`, which keeps `bestBid()`/`bestAsk()` from running on an empty side.

**`IndexValue.compute`:**
- `private static double lambda(BigDecimal utilizedDepth)`: returns `1 / (LAMBDA_DEPTH_FACTOR × v_T)`.
- `private static BigDecimal weight(double lambda, BigDecimal v)`: returns `new BigDecimal(λ × StrictMath.exp(−λv))`.

`compute` keeps the guard, the loop with the two sums, the division and the rounding. Your list didn't include it, but the loop would read better with one more method, `midPV(curves, v)`, which throws `IllegalArgumentException` when midPV is undefined. I'd only add it if you want it.

Every new method has two parameters or fewer; the one record is `Survivors`.

OK to go ahead, and should I add `midPV(curves, v)`?

### ❯ Tomas · 23:38

I agree with the plan, with two changes:
- Rename Survivors to Constituents: it holds the excluded exchanges too, and "constituent" is the spec's word.
- Yes, add the helper, named requireMidPV(curves, v), so the name says it throws when the value is undefined.
Go ahead

> Tools: Read(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Read(src/main/java/com/example/obsi/calculation/BookScreen.java) · Read(src/main/java/com/example/obsi/calculation/IndexValue.java) · Write(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/IndexValue.java) · Bash(Compile and check for unused imports)

### ⏺ Claude

Step 4 is done: `ObsiCalculation`, `BookScreen` and `IndexValue` are restructured, and main and test sources compile. I haven't run the tests.

- **`ObsiCalculation.calculate`** now reads as four steps: `screenBooks` → `requireUniqueNames` → `applyDeviationScreen` → `computeIndex`.
  - Helpers: `exchangeName(result)`, `acceptedBooks(screened)` and `excludedExchanges(screened, pedExcluded)`.
  - The new private record `Constituents(kept, excludedExchanges)` copies both lists.
  - The TreeMap and the name→index map are gone. Exclusions come from walking the screened results in input order.
- **`BookScreen.screen`** now uses `exchangeName(book)`, `hasSideArrays(book)`, `screenSides(book, exchange)`, `hasEmptySide(book)` and `isCrossedOrLocked(book)`. Fields are read with `path(...)`, so the explicit null checks are gone; a missing field still counts as not an array.
- **`IndexValue.compute`** now uses `lambda(utilizedDepth)`, `weight(lambda, v)` and `requireMidPV(curves, v)`. The guard, the two exact sums, the single division and the rounding are unchanged.

There's one difference, and only for a faulty `DeviationScreen`. If a screen reported as excluded a book that was never passed to it, the old code threw a `NullPointerException` from the TreeMap. The new code ignores that book. `BaselineDeviationScreen` only returns books it was given, so nothing changes in practice. I can add an explicit `IllegalArgumentException` for that case if you want.

### ❯ Tomas · 23:46

Not now on the faulty deviation screen: we'll add that check, with a test, in the step that documents the DeviationScreen contract.
A few methods still mix levels of abstraction. Each method should either orchestrate named steps or do one piece of low-level work. Restructuring only, no behavior changes.
- ObsiCalculation.applyDeviationScreen: extract requireSurvivors(books), used for both NO_BOOK_SURVIVES checks.
- ObsiCalculation.excludedExchanges: extract exclusionLabel(result, pedExcludedNames) returning Optional<String> (a switch over the sealed Result), so the method becomes a stream over the screened results.
- IndexValue.compute: extract weightedMeanOfMid(curves, utilizedDepth) for the loop and publish(unrounded) for the rounding, so compute reads: guard, mean, result.
- Uncrossing.uncross: extract the fill of the two best levels and the exhaustion check into well-named methods.
- EntryScreen.screenSide: extract isValidEntry(entry).
Aim for methods of a few lines at one level of abstraction; don't split further than that.

> Tools: Bash(Show Uncrossing and EntryScreen) · Read(src/main/java/com/example/obsi/calculation/Uncrossing.java) · Read(src/main/java/com/example/obsi/calculation/EntryScreen.java) · Bash(Check JsonNode stream methods in Jackson 3.3) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Read(src/main/java/com/example/obsi/calculation/IndexValue.java) · Edit(src/main/java/com/example/obsi/calculation/IndexValue.java) · Write(src/main/java/com/example/obsi/calculation/Uncrossing.java) · Write(src/main/java/com/example/obsi/calculation/EntryScreen.java) · Bash(Compile and check for unused imports)

### ⏺ Claude

All five extractions are in. Main and test sources compile and no imports were left unused; I haven't run the tests.

- **`ObsiCalculation`:**
  - `requireSurvivors(books)` throws `NO_BOOK_SURVIVES` on an empty list and otherwise returns the list. `applyDeviationScreen` uses it before and after the deviation screen.
  - `exclusionLabel(result, pedExcludedNames)` is a switch over the sealed `Result`. An excluded result gives its label; an accepted book gives its name only if PED excluded it. `excludedExchanges` is now a stream over the screened results.
- **`IndexValue.compute`** is now the guard, then `weightedMeanOfMid(curves, utilizedDepth)` for the loop and the division, then a `Result` built with `publish(unrounded)` for the HALF_UP rounding.
- **`Uncrossing.uncross`** is now a loop of `fillBestLevels(bids, asks)` while `bestLevelsCross(bids, asks)`, followed by `requireBothSides(bids, asks)`.
  - `fillBestLevels` puts back what's left of each level through `residual(level, filled)`. That method returns `Optional.empty()` when the size left has `signum() == 0`.
  - The deques are the method's own copies, so the input book still isn't modified.
- **`EntryScreen.screenSide`** keeps its guard and then streams the side through `isValidEntry(entry)` and `level(entry)`. It uses `JsonNode.valueStream()`, which Jackson 3.3 provides and which keeps array order.

`BookScreen.java` also shows as modified in `git status`. That's the step 4 change, which hasn't been committed yet; I didn't touch the file in this step.

## Friday 11 December 2026

### ❯ Tomas · 17:32

I made a few changes myself (renamed EntryScreen.level to toLevel, rewrote ObsiCalculation.acceptedBooks as a stream with an acceptedBook(result) switch matching exclusionLabel, and renamed some locals
Step 5 only: readability. Restructuring only, no behavior changes.
- BaselineDeviationScreen.apply: replace the ternary-add with Collectors.partitioningBy over a well-named predicate (like deviatesTooFar(book, median)), it keeps input order within each list.
- UtilizedDepth: replace Optional<Boolean> and the nullable utilized local with something clearer, like a small private enum for the spread at a sample (within the cutoff, above it, undefined). The loop should read as "find the last v that is within while v + s is above".
- Rename UtilizedDepth.of to UtilizedDepth.compute, matching IndexValue.compute, and update the callers and tests.

> Tools: Read(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Read(src/main/java/com/example/obsi/calculation/UtilizedDepth.java) · Bash(Find callers of UtilizedDepth.of) · Edit(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Write(src/main/java/com/example/obsi/calculation/UtilizedDepth.java) · Bash(Rename UtilizedDepth.of to compute, compile, check imports)

### ⏺ Claude

Step 5 is done. Main and test sources compile and no imports were left unused; I haven't run the tests.

- **`BaselineDeviationScreen.apply`** now splits the books with `Collectors.partitioningBy`, using a new predicate `deviatesTooFar(book, median)`. That predicate holds the `|mid − median| × 100 > 5 × median` comparison. The `true` list is the excluded books and the `false` list the kept ones. Each keeps input order, and each is copied into an unmodifiable list.
- **`UtilizedDepth`:**
  - **No more `Optional<Boolean>` or nullable local:** a private enum `Spread` (`WITHIN_CUTOFF`, `ABOVE_CUTOFF`, `UNDEFINED`) replaces the `Optional<Boolean>`. An `Optional<BigDecimal> lastCrossing` replaces the nullable local.
  - **The loop** walks v while the spread is defined at both v and v + s, and records v whenever `crossesCutoff(curves, v)` holds (within the cutoff at v, above it at v + s). Helpers: `isDefinedHereAndNext`, `crossesCutoff`, `spreadAt` and `next(v)`.
  - **Stopping point:** the loop stops at the same point as before, the first v where v or v + s is undefined. A crossing still needs both samples to be defined.
  - **Cost:** each sample's spread is now worked out up to four times instead of once. That's negligible at these depths, but I can cache it if you'd rather.
- **Rename:** `UtilizedDepth.of` is now `UtilizedDepth.compute`. The caller in `ObsiCalculation.computeIndex` and the four calls in `UtilizedDepthTest` are updated.

`Consolidation.java` also shows as modified in `git status`. I didn't touch it in this step, so I assume that's your edit.

### ❯ Tomas · 17:39

I renamed the partition map in BaselineDeviationScreen.apply so the kept and excluded groups are named.

Step 6 only: the DeviationScreen contract, as discussed earlier.
- In ObsiCalculation.applyDeviationScreen, enforce the contract right after calling the screen: kept and excluded together must be exactly the given books, each once. If not, throw IllegalArgumentException with a clear message. Put the check in its own well-named method.
- Tests in ObsiCalculationTest, using small DeviationScreen lambdas: a screen that excludes a book it wasn't given, one that drops a book, and one that returns a book twice all fail with IllegalArgumentException.

> Tools: Read(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Bash(Show DeviationScreen, Book and test file structure) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Read(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Bash(Compile main and test sources) · Edit(src/test/java/com/example/obsi/calculation/ObsiCalculationTest.java) · Bash(Compile main and test sources)

### ⏺ Claude

The DeviationScreen contract is now enforced, with three tests. Main and test sources compile; I haven't run the tests.

- **`ObsiCalculation.requireEachBookOnce(given, deviation)`** runs right after the screen is called, in `applyDeviationScreen`, before the second `requireSurvivors`. The rule: put `kept` and `excluded` together; the count must equal the number of books given, and as a set they must equal the books given.
  - **Why that's enough:** names are unique by this point, so the given books are distinct. Matching count plus matching set then means each book appears exactly once.
  - **Equality:** books are compared with `Book`'s record equality, so a screen that returns a changed copy of a book is rejected too.
  - **On failure:** it throws `IllegalArgumentException("deviation screen must return each given book exactly once, as kept or excluded; given N books, returned M")`.
- **Tests** (each runs `good("A")` and `good("B")` through a small lambda screen):
  - **`deviationScreenThatExcludesABookItWasNotGivenThrows`:** keeps A and excludes a `Stranger` book. The count matches, so this exercises the set comparison.
  - **`deviationScreenThatDropsABookThrows`:** keeps only B.
  - **`deviationScreenThatReturnsABookTwiceThrows`:** keeps A and B, and excludes A as well.

The tests only check the exception type, not the message. I can add a message check if you want one.

### ❯ Tomas · 17:44

Step 7 only:
- Add an ObsiException constructor that also takes a cause (reason, detail, cause), so a parsing failure can keep the original Jackson exception. Add a test that the cause is kept.
- Reword the NO_UTILIZED_DEPTH message for the output, without spec equation numbers, something like "no utilized depth: the mid-spread curve never crosses the cutoff".

> Tools: Bash(Check whether the exception was renamed) · Bash(Show exception and reason enum, find message-dependent tests)

### ⏺ Claude

There's no `ObsiException` in the code; the domain exception is still `CalculationException`. I'm adding the constructor there. I'll ask about renaming at the end.

> Tools: Read(src/main/java/com/example/obsi/calculation/CalculationException.java) · Read(src/main/java/com/example/obsi/calculation/FailureReason.java) · Edit(src/main/java/com/example/obsi/calculation/CalculationException.java) · Edit(src/main/java/com/example/obsi/calculation/FailureReason.java) · Write(src/test/java/com/example/obsi/calculation/CalculationExceptionTest.java) · Bash(Compile main and test sources)

### ⏺ Claude

I added the constructor that keeps a cause and reworded the `NO_UTILIZED_DEPTH` message. Main and test sources compile; I haven't run the tests.

There's no `ObsiException` in the code, so the constructor went on the existing domain exception, `CalculationException`.

- **`CalculationException(reason, detail, cause)`** is the new constructor. The two existing constructors now call it, with a null cause and, for the one-argument constructor, a null detail. A private `message(reason, detail)` helper builds the message the same way as before.
- **`FailureReason.NO_UTILIZED_DEPTH`** now reads "no utilized depth: the mid-spread curve never crosses the cutoff". No test checks this text.
- **`CalculationExceptionTest.keepsTheCause`** gets a real `JacksonException` from `Json.MAPPER.readTree("{")` and passes it as the cause. It then checks that `getCause()` returns that same exception.

Should `CalculationException` be renamed to `ObsiException`? Once parsing failures go through it, it'll cover input errors as well as calculation failures, so the new name would fit.

### ❯ Tomas · 17:49

I hadn't done the rename yet. I've now renamed CalculationException to ObsiException, and its test to ObsiExceptionTest.

Step 8 only: immutability. No behavior changes.
- Records holding lists copy them in a compact constructor with List.copyOf: Book, ConsolidatedBook, DeviationScreen.Result and ObsiCalculation.CalculationResult.
- BookScreen.Excluded stores Optional<String> as a field. Replace it with two cases of the sealed Result: a named exclusion holding the exchange name, and an unnamed one holding the input index. Both implement a small sealed Excluded interface with label(), which returns the name or "books[i]". Nothing reads the index outside label(), so the named case doesn't need it. Code that only needs the label keeps using the interface, the duplicate-name check handles the cases explicitly.
First give me a short plan of the new types and which methods change, and wait for my OK

> Tools: Bash(Show BookScreen and all uses of Excluded)

### ⏺ Claude

Here's the plan for step 8. Nothing has changed yet.

**Records that copy their lists** (a compact constructor with `List.copyOf`):
- `Book(exchange, bids, asks)` copies `bids` and `asks`.
- `ConsolidatedBook(bids, asks)` copies `bids` and `asks`.
- `DeviationScreen.Result(kept, excluded)` copies `kept` and `excluded`.
- `ObsiCalculation.CalculationResult(value, utilizedDepth, excludedExchanges)` copies `excludedExchanges`.

`List.copyOf` costs nothing on lists that are already unmodifiable. It also rejects null lists and null elements. That's the only change in behavior, and it only applies to calls that were already a bug.

Two copies become redundant once the records copy, so I'd remove them:
- the `List.copyOf` calls in `BaselineDeviationScreen.apply`
- the `List.copyOf(...)` on `excludedExchanges` in `ObsiCalculation`, where `Constituents` already copies

The `List.copyOf(deque)` calls in `Uncrossing` stay, because they turn the working deques into lists.

**`BookScreen` result types:**
```java
sealed interface Result permits Accepted, Excluded {}
record Accepted(Book book) implements Result {}

sealed interface Excluded extends Result permits NamedExclusion, UnnamedExclusion {
    String label();
}
record NamedExclusion(String exchange) implements Excluded {
    public String label() { return exchange; }
}
record UnnamedExclusion(int index) implements Excluded {
    public String label() { return String.format(Locale.ROOT, INDEX_LABEL_FORMAT, index); }
}
```

**Methods that change:**
- **`BookScreen.screen(book, index)`** keeps its signature. It returns `new UnnamedExclusion(index)` or `new NamedExclusion(exchange)`, and the `unnamed(...)` and `named(...)` helpers are removed.
- **`ObsiCalculation.exchangeName(result)`**, used by the duplicate-name check, switches over all three cases. `Accepted(book)` gives the book's name, `NamedExclusion(exchange)` gives that name, and `UnnamedExclusion _` gives empty.
- **Unchanged:** `ObsiCalculation.acceptedBook` and `exclusionLabel` still switch on `Accepted` and `Excluded`, using `Excluded.label()`. The switch stays exhaustive because `Excluded` is sealed.
- **Tests:** they need no changes, because `BookScreenTest` only checks `assertInstanceOf(BookScreen.Excluded.class, …).label()`.

Optional: `BookScreenTest` could also check which case it gets, `NamedExclusion` or `UnnamedExclusion`. Today it only checks the label, so a book named "books[0]" and an unnamed book at index 0 can't be told apart there. I'd leave that for a test step unless you want it now.

OK to go ahead?

### ❯ Tomas · 17:52

I agree with the plan. Yes to the optional test change, now make the BookScreenTest helpers also check the case, NamedExclusion for books excluded under their name and UnnamedExclusion for books labelled "books[i]", so every existing case checks it without new tests

> Tools: Bash(Show files to change) · Read(src/main/java/com/example/obsi/calculation/Book.java) · Read(src/main/java/com/example/obsi/calculation/ConsolidatedBook.java) · Read(src/main/java/com/example/obsi/calculation/DeviationScreen.java) · Read(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Read(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java) · Read(src/main/java/com/example/obsi/calculation/BookScreen.java) · Read(src/test/java/com/example/obsi/calculation/BookScreenTest.java)

### ⏺ Claude

Records first:

> Tools: Edit(src/main/java/com/example/obsi/calculation/Book.java) · Edit(src/main/java/com/example/obsi/calculation/ConsolidatedBook.java) · Edit(src/main/java/com/example/obsi/calculation/DeviationScreen.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/BaselineDeviationScreen.java)

### ⏺ Claude

Now the BookScreen result types:

> Tools: Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java)

### ⏺ Claude

Now the BookScreenTest helpers:

> Tools: Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Bash(Compile and check for unused imports)

### ⏺ Claude

The record nested in the interface is implicitly public, so its compact constructor must be public too:

> Tools: Edit(src/main/java/com/example/obsi/calculation/DeviationScreen.java) · Bash(Compile and check for unused imports)

### ⏺ Claude

Step 8 is done. Main and test sources compile, and no imports were left unused. I haven't run the tests.

- **Records copy their lists** with `List.copyOf` in a compact constructor:
  - `Book`: `bids` and `asks`.
  - `ConsolidatedBook`: `bids` and `asks`.
  - `DeviationScreen.Result`: `kept` and `excluded`. Its constructor has to be `public`, because a record nested in an interface is implicitly public.
  - `ObsiCalculation.CalculationResult`: `excludedExchanges`.
- **Redundant copies removed:** `BaselineDeviationScreen.apply` now passes the partition lists straight to `Result`. The plan also mentioned a copy of `excludedExchanges` in `ObsiCalculation`, but there wasn't one left to remove.
- **`BookScreen`:**
  - `Excluded` is now a sealed interface with `label()`, implemented by `NamedExclusion(String exchange)` and `UnnamedExclusion(int index)`.
  - `screen` creates those directly, and the `named` and `unnamed` helpers are gone.
  - No field holds an `Optional` any more. `Optional` is still used as a method return value in `exchangeName(JsonNode)`.
- **`ObsiCalculation.exchangeName(result)`** now switches over `Accepted`, `NamedExclusion` and `UnnamedExclusion`. `acceptedBook` and `exclusionLabel` still use the `Excluded` interface.
- **`BookScreenTest`:**
  - `assertExcluded` is split into `assertExcludedUnderName`, which expects a `NamedExclusion`, and `assertExcludedAsIndex`, which expects an `UnnamedExclusion`.
  - `excludesNonObjectBookAsIndex` now expects an `UnnamedExclusion`.

  Every existing exclusion case now checks which kind of exclusion it gets as well as the label. There are no new tests.

### ❯ Tomas · 17:55

Step 9 only: visibility. No behavior changes.
Nothing outside the calculation package uses it yet, so make everything package-private: remove public from Level, Book, ConsolidatedBook, FailureReason and ObsiException, and from their methods and constructors, wherever Java allows it (record accessors, and members of the record nested in DeviationScreen, must stay public). When we build parsing and output, we'll make public exactly the entry points the io package and Main need

> Tools: Bash(List public declarations and outside uses) · Bash(Remove public modifiers, list remaining ones, compile)

### ⏺ Claude

Step 9 is done: everything in the calculation package is package-private except where Java requires `public`. Main and test sources compile; I haven't run the tests.

- **`Level`, `Book`, `ConsolidatedBook`:** the records are package-private, and so are the compact constructors of `Book` and `ConsolidatedBook` and `Book`'s `bestBid()`, `bestAsk()` and `mid()`.
- **`FailureReason`:** the enum and `message()` are package-private.
- **`ObsiException`:** the class, its three constructors, `reason()` and `detail()` are package-private.

The four `public` modifiers left are all ones Java requires:
- **`DeviationScreen.Result`'s compact constructor:** a record nested in an interface is implicitly public.
- **`BaselineDeviationScreen.apply`:** it implements an interface method.
- **`NamedExclusion.label()` and `UnnamedExclusion.label()`:** they implement the `Excluded` interface method.

Record accessors are still public, as Java generates them.

### ❯ Tomas · 18:08

Back to features. Next: input parsing, in a new package com.example.obsi.io. Plan first, and wait for my OK.

The input is one JSON object with calculationTime (an ISO-8601 UTC string) and books (an array). Decisions to apply:
- A1: top-level problems fail the run with MALFORMED_INPUT: invalid JSON, a value that isn't an object, trailing content after it, and calculationTime or books missing or of the wrong type. Keep the Jackson exception as the cause where there is one, and name the field in the detail.
- A3: a calculationTime string that doesn't end in Z or doesn't parse with Instant.parse fails with INVALID_CALCULATION_TIME. Keep the original string for the output.
- A4: ignore fields the contract doesn't list.
- Book-level problems stay with the screens: pass the books array to ObsiCalculation as is.
Duplicate JSON keys (A6) are the next step, not this one.

In the plan, cover:
- what the parser returns (like a small record with the calculationTime string and the books node)
- where ObsiException and FailureReason should live now that two packages use them, and where Json goes
- the smallest set of types and methods that need to be public

Tests, after the plan: the sample file parses, invalid JSON, a top-level array, trailing content after the object, calculationTime and books each missing and of the wrong type, "+00:00" and "+01:00" rejected, ".000Z" accepted and kept unchanged, an unknown top-level field is ignored

> Tools: Bash(Find where Json and JsonNode are used) · Bash(Find files using Json.MAPPER and JsonNode)

### ⏺ Claude

Here's the plan for input parsing. Nothing has changed yet.

**New types in `com.example.obsi.io`:**
- `public record ParsedInput(String calculationTime, JsonNode books)`. `calculationTime` is the original string, unchanged. `books` is the array node exactly as parsed, passed on to `ObsiCalculation`.
- `public final class InputParser` with one entry point, `public static ParsedInput parse(String json)`. Reading the file stays outside the parser; the A5 errors (no path, unreadable file) belong to the CLI step.
  - **Checks, in order:**
    1. Read the JSON tree. Invalid JSON or trailing content throws `MALFORMED_INPUT`, with the `JacksonException` as the cause.
    2. The root must be an object, otherwise `MALFORMED_INPUT`, detail "input must be a JSON object". That covers an array, `null` or empty input.
    3. `calculationTime` must be present and a string; `books` must be present and an array. Otherwise `MALFORMED_INPUT`, with a detail naming the field, such as "calculationTime is missing", "calculationTime must be a string" or "books must be an array".
    4. The `calculationTime` format must match A3: `endsWith("Z")` and `Instant.parse` succeeds. Otherwise `INVALID_CALCULATION_TIME`, with the original string as the detail and the `DateTimeParseException` as the cause when there is one.
  - **Unknown fields are ignored (A4):** the parser only reads the two fields it needs.
  - **Structure before time:** all structure checks run before the time format check, so an input with a bad time and no `books` fails with `MALFORMED_INPUT`.
  - **Lowercase z:** `Instant.parse` accepts a lowercase `z` (it's case-insensitive), but the `endsWith("Z")` check rejects it, which matches A3's "ends in Z".

**Where things live:**
- **`ObsiException` and `FailureReason` stay in `calculation`, made public.** `io` will depend on `calculation` anyway: the output step formats `CalculationResult`. So `io → calculation` is a dependency we're going to have regardless, and `Main` depends on both, with no cycle. The alternative is a separate `com.example.obsi.failure` package for the two types, which is cleaner in name only.
- **`Json` moves to `io` as package-private** and becomes the parser's mapper, with `USE_BIG_DECIMAL_FOR_FLOATS` and `FAIL_ON_TRAILING_TOKENS` enabled explicitly. Only tests in `calculation` use `Json.MAPPER` today, so they'd get `TestData.tree(String json)` built on a test mapper with the same decimal setting. An `io` test would check that the parser keeps decimals exact, so that setting is tested where it's configured.

**The smallest public surface for this step:**
- **`io`:** `InputParser.parse(String)` and `ParsedInput`.
- **`calculation.ObsiException`:** the class, the `(reason, detail)` and `(reason, detail, cause)` constructors, and `reason()` and `detail()`. The `io` tests need the two accessors.
- **`calculation.FailureReason`:** the enum. `message()` stays package-private until the output step needs it.
- **Later:** `ObsiCalculation.calculate`, `CalculationResult` and `BaselineDeviationScreen` become public when `Main` wires everything together.

**Tests (`InputParserTest`), written after your OK:**
- the sample file parses, with its time and a books array of 4
- invalid JSON, a top-level array, and trailing content after the object, each with the cause kept
- each of the two fields missing or of the wrong type, with a detail naming the field
- `+00:00` and `+01:00` rejected
- `.000Z` accepted and kept unchanged
- an unknown top-level field ignored
- floats kept exact

Should a bad time be reported before a structural problem instead, or do structure checks go first as planned?

### ❯ Tomas · 18:16

I agree with the plan. A single InputParser.parse(String) returning ParsedInput, with structure checks before the time format.

One decision behind it: the failure output's calculationTime is null for any input error (non-conforming input per the contract: malformed input, an invalid time, duplicate exchange names, and later the command-line errors) and echoes the time only for calculation failures on valid input (no book survives, uncrossing exhausted, no utilized depth). So the order of the parser's checks doesn't affect the output. We'll mark which reasons are input errors at the output step.

Add tests for an empty input, and for a bad time together with missing books (whichever check fails first, it's MALFORMED_INPUT or INVALID_CALCULATION_TIME, and both are input errors)

> Tools: Write(src/test/java/com/example/obsi/io/InputParserTest.java) · Edit(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-input-decisions.md)

### ⏺ Claude

I've written `src/test/java/com/example/obsi/io/InputParserTest.java`. Nothing is implemented yet, so it doesn't compile. I also saved your decision on when the failure output echoes `calculationTime` to memory.

```java
@Test void parsesSampleFile()                       // time "2026-10-27T12:00:00Z", books.size() == 4
@Test void keepsDecimalsExact()                     // bids[0][0] == 100.12345678901234567890 by compareTo
@Test void acceptsFractionalSecondsAndKeepsThemUnchanged()   // "…12:00:00.000Z" returned as is
@Test void ignoresUnknownTopLevelField()            // extra 'version': {'major': 2}

@Test void invalidJsonIsMalformedAndKeepsTheCause()          // "{'calculationTime': " → cause is JacksonException
@ParameterizedTest {"", "   "}
      void emptyInputIsMalformed(String input)
@ParameterizedTest {"[]", "null", "'2026-10-27T12:00:00Z'", "7"}
      void topLevelValueThatIsNotAnObjectIsMalformed(String input)   // detail "input must be a JSON object"
@Test void trailingContentAfterTheObjectIsMalformedAndKeepsTheCause()   // "{…} {}" → JacksonException cause

@Test void missingCalculationTimeIsMalformed()      // detail "calculationTime is missing"
@ParameterizedTest {"123", "null", "true", "{}", "['2026-10-27T12:00:00Z']"}
      void calculationTimeThatIsNotAStringIsMalformed(String value)  // detail "calculationTime must be a string"
@Test void missingBooksIsMalformed()                // detail "books is missing"
@ParameterizedTest {"{}", "null", "'Alpha'", "5"}
      void booksThatIsNotAnArrayIsMalformed(String value)            // detail "books must be an array"
@Test void badTimeWithMissingBooksIsMalformed()     // '+01:00' time, no books → MALFORMED_INPUT, "books is missing"

@ParameterizedTest {"…+00:00", "…+01:00", "…12:00:00z"}
      void timeNotEndingInZIsInvalid(String time)   // INVALID_CALCULATION_TIME, detail = the original string
@Test void timeEndingInZThatDoesNotParseIsInvalidAndKeepsTheCause()   // "2026-13-27T12:00:00Z" → DateTimeParseException cause
```

The helpers are local to the class:
- `parse(singleQuoted)` turns single quotes into double quotes and calls `InputParser.parse`.
- `assertMalformed` and `assertInvalidTime` check the reason and return the exception, so a test can also check its detail or cause.

**Choices built into the tests:**
- **JSON `null` counts as the wrong type, not as missing.** `"calculationTime": null` gives "calculationTime must be a string", and `"books": null` gives "books must be an array".
- **Lowercase `z` is rejected** with `INVALID_CALCULATION_TIME`, as the plan said.
- **The empty-input test only checks the reason.** Jackson 3 may return an empty tree for `""` or may throw; either way it's `MALFORMED_INPUT`. The detail would be "input must be a JSON object" in the first case, or Jackson's exception would be the cause in the second.
- **Added beyond your list:**
  - a time that ends in `Z` but doesn't parse, which keeps the `DateTimeParseException` as the cause
  - the decimal-exactness check
  - top-level `null`, string and number values alongside the array

Once you OK these tests, I'll do the rest of the plan:
1. Make `ObsiException` and `FailureReason` public as planned.
2. Move `Json` to `io`.
3. Add `TestData.tree` and switch the four `calculation` test classes to it.
4. Implement `InputParser` and `ParsedInput`.

### ❯ Tomas · 18:19

Tests look good, go ahead with the rest of the plan

> Tools: Bash(Show ObsiException, TestData and Json.MAPPER uses)

---

*The context window filled up here. Claude Code compacted the conversation and Claude continued from an automatic summary (not reproduced).*

---

> Tools: Bash(Probe Jackson empty-input behavior and show test imports) · Bash(Probe Jackson behavior with the project classpath)

### ⏺ Claude

Jackson 3 gives a `MissingNode` for empty input, so no null check is needed, and trailing-token checks are already on by default (I'll still enable it explicitly, as planned).

> Tools: Bash(Make exception types public, remove old Json, switch tests to tree()) · Bash(Check import placement in two tests) · Bash(Remove blank line between static imports) · Edit(src/test/java/com/example/obsi/calculation/TestData.java) · Edit(src/test/java/com/example/obsi/calculation/TestData.java) · Write(src/main/java/com/example/obsi/io/Json.java) · Write(src/main/java/com/example/obsi/io/ParsedInput.java) · Write(src/main/java/com/example/obsi/io/InputParser.java) · Bash(Compile, check unused imports and leftover Json uses)

### ⏺ Claude

Input parsing is implemented, and the rest of the plan is done. Main and test sources compile, and no imports are left unused. I haven't run the tests.

**New in `com.example.obsi.io`:**
- **`ParsedInput(String calculationTime, JsonNode books)`** is a public record.
- **`InputParser.parse(String)`** is public and runs the checks in this order:
  1. **`readTree`:** a `JacksonException` becomes `MALFORMED_INPUT` with detail "input is not valid JSON", and the Jackson exception is kept as the cause. That covers invalid JSON and trailing content.
  2. **`requireObject`:** anything that isn't an object gives "input must be a JSON object". Jackson 3 returns a `MissingNode` for `""` and `"   "`, so empty input ends up here too, not in the previous step. I checked this against the library; it needed no special handling.
  3. **`requireString` and `requireArray`:** both use `requirePresent`, so you get "… is missing" first and then "… must be a string" or "… must be an array". `calculationTime` is checked before `books`.
  4. **`requireUtcInstant`:** the time must end in `Z` and pass `Instant.parse`. Otherwise it fails with `INVALID_CALCULATION_TIME`, with the original string as the detail and the `DateTimeParseException` as the cause when there is one.
- **`Json`** is package-private and enables `USE_BIG_DECIMAL_FOR_FLOATS` and `FAIL_ON_TRAILING_TOKENS`. Jackson 3 already turns the trailing-token check on by default, but I kept it explicit, as planned.

**Changes in `calculation`:**
- **`FailureReason`** is now public; `message()` stays package-private.
- **`ObsiException`** is now public:
  - Public: the class, the `(reason, detail)` and `(reason, detail, cause)` constructors, `reason()` and `detail()`.
  - Still package-private: the `(reason)` constructor.
- **`calculation/Json.java` is deleted** with `git rm`, so the deletion is already staged.

**Test changes:**
- `TestData.tree(String json)` uses a private test mapper with the same decimal setting.
- `BookScreenTest`, `EntryScreenTest`, `ObsiCalculationTest` and `ObsiExceptionTest` call it in place of `Json.MAPPER.readTree`.

`ParsedInput.books` is a Jackson `JsonNode`, which can't be made immutable. Nothing modifies it after parsing, so I left it as planned.

### ❯ Tomas · 18:38

Next, duplicate JSON keys (A6). Plan first, no code yet.

Rule:
- A duplicate key anywhere inside books[i], at any depth, excludes that book (spec section 2: "structure cannot be read"). It is listed by name, or as books[i] if the book's own "exchange" key is duplicated or the name is invalid.
- A duplicate anywhere else fails the run with MALFORMED_INPUT.

Constraints: no global STRICT_DUPLICATE_DETECTION (it would fail the run for a book-level duplicate), a separate streaming pass after readTree succeeds, calculation must not depend on io, books excluded this way still count in the duplicate-name check, as named exclusions do now.

In the plan: where detection lives, how "book i is unreadable" reaches the book screen (compare options, recommend one), and the test list. Include the same key in sibling books (not a duplicate) and a duplicate nested inside an ignored field.

### ⏺ Claude

Here's the plan for duplicate keys (A6). Nothing has changed yet.

**Where detection lives**

Detection goes in `io`, in a new package-private class `DuplicateKeyScan` with one method, `scan(String json)`.
- **Second pass:** `InputParser.parse` calls it right after `readTree` succeeds and before `requireObject`. Running it first means every later check sees a tree where each key had one value. That matters because `readTree` keeps only the last value of a duplicated key.
- **How it reads the input:** it streams the JSON with `Json.MAPPER.createParser(json)` and keeps a stack with one key set per open object. It tracks the top-level object, the array under its `books` key, and which element of that array it's in.
- **On a repeated key:**
  - Inside `books[i]`, at any depth, it records the book's index i and keeps scanning.
  - Anywhere else, including inside an ignored top-level field, it throws `MALFORMED_INPUT` with detail `duplicate key: <name>`. A second `books` or `calculationTime` key fails here, before anything reads either value.
- **Key comparison:** keys are compared exactly as decoded, so `"\u0065xchange"` equals `"exchange"`, and `"Exchange"` doesn't.
- **What it returns:** a map from book index to one of two kinds of duplicate:
  - **`EXCHANGE_KEY`:** the book's own `exchange` key is repeated.
  - **`INSIDE_BOOK`:** any other key is repeated, including an `exchange` key inside a nested object.
  
  If a book has both, `EXCHANGE_KEY` wins.

**How "book i is unreadable" reaches the book screen**

1. **A calculation-owned type carried with the books (recommended).** `io` reports which books have duplicate keys, and `calculation` decides what that means for screening.
   - **New types in `calculation`:**
     - `public enum KeyDuplication { NONE, INSIDE_BOOK, EXCHANGE_KEY }`
     - `public record BooksInput(JsonNode books, Map<Integer, KeyDuplication> duplicates)`. Its constructor checks that `books` is an array and that every index is in range, and throws an IAE otherwise. The existing "books must be a JSON array" IAE moves here from `screenBooks`. It also copies the map.
   - **What changes:**
     - `ParsedInput(String calculationTime, BooksInput books)`
     - `ObsiCalculation.calculate(BooksInput, DeviationScreen)`
     - `BookScreen.screen(BookEntry)`, which keeps the two-parameter limit. `BookEntry(int index, JsonNode book, KeyDuplication duplication)` is a new package-private record.
   - **Screening order:**
     1. If the duplicate is `EXCHANGE_KEY`, or the name is invalid, the book is an `UnnamedExclusion` (listed as `books[i]`).
     2. Otherwise, if it's `INSIDE_BOOK`, it's a `NamedExclusion`.
     3. Otherwise the existing checks run unchanged.
   - **Duplicate names:** books excluded for duplicate keys go through the duplicate-name check like any other named exclusion, with no extra code.
   - **Cost:** `calculation` doesn't depend on `io`, and the dependency only runs from `io` to `calculation`.
2. **`io` rewrites the tree.** It would replace each unreadable book with a node the current screen already excludes: sides removed, or a non-object for the exchange-key case. No `calculation` change is needed, but `io` would then encode the screening rules and modify the parsed tree. The real reason for the exclusion would be lost, and it would break silently if the screen rules change.
3. **`io` filters the books out and passes exclusion labels separately.** `io` would then repeat `BookScreen`'s naming rules: strip, blank check, `books[i]`. `ObsiCalculation` would also have to merge the two lists back into input order and the duplicate-name check.

I recommend option 1.

**Tests**

`DuplicateKeyScanTest` (in `io`), checking the returned map or the failure:
- **Run fails with `MALFORMED_INPUT` and the key as detail:**
  - `calculationTime` given twice
  - `books` given twice
  - an unknown top-level key given twice
  - a duplicate nested inside an ignored top-level field, `{"meta": {"a": 1, "a": 2}}`
  - a duplicate inside an object in a top-level array that isn't `books`
- **Not duplicates, empty map:**
  - the same keys in sibling books, which is the normal case
  - the same key in two sibling nested objects within one book
  - the same key at different depths of one book: `exchange` at the top and in `venue.exchange`
  - keys that differ only by case
- **`INSIDE_BOOK`:**
  - `bids` given twice in `books[1]`, giving `{1: INSIDE_BOOK}`
  - a duplicate nested inside an ignored field of a book, `venue: {id, id}`
  - a duplicate deep inside the book (object within an array within an object)
  - `exchange` given twice inside a nested object
  - a duplicate inside a non-object book element, such as `[{"a": 1, "a": 2}]`
- **`EXCHANGE_KEY`:**
  - the book's own `exchange` given twice
  - `exchange` given twice plus another duplicate
  - an escaped key that decodes to `exchange`
- **Several books:** duplicates in books 0 and 2 give both indices.

`InputParserTest`:
- a top-level duplicate fails before the field checks (duplicated `books` where the last value is valid)
- a book-level duplicate doesn't fail the run, and `ParsedInput` carries the map

`BooksInputTest`:
- a non-array or null books node throws an IAE (moved from `ObsiCalculationTest`)
- a negative index throws an IAE
- an index of `size` or more throws an IAE

`BookScreenTest`: the existing cases pass `NONE` through the helpers. New cases:
- `INSIDE_BOOK` on an otherwise valid book gives a `NamedExclusion` "Alpha"
- `INSIDE_BOOK` with a blank name gives an `UnnamedExclusion` `books[i]`
- `EXCHANGE_KEY` on an otherwise valid book gives an `UnnamedExclusion` `books[i]`

`ObsiCalculationTest`:
- an unreadable book is listed in input order among structural and deviation-screen exclusions
- an unreadable named book with the same name as an accepted book gives `DUPLICATE_EXCHANGE`
- an `EXCHANGE_KEY` book whose last `exchange` value matches another book doesn't give `DUPLICATE_EXCHANGE`
- an unreadable book that is the only book gives `NO_BOOK_SURVIVES`

OK to go ahead with option 1?

### ❯ Tomas · 18:44

Go ahead with option 1, with these changes:
- Add a scan test: a "books" key that isn't top-level, e.g. {"meta": {"books": [{"a": 1, "a": 2}]}}, fails with MALFORMED_INPUT (not treated as a book).
- Drop BookEntry; use screen(JsonNode book, int index, KeyDuplication duplication). Three parameters is fine.
- Give BooksInput a duplicationAt(int index) query that returns NONE when absent, so the map holds only real duplicates and callers don't repeat the default.
- Drop the case-only and escaped-key scan tests; they test Jackson's decoding, not our code.

> Tools: Bash(Show current calculation tests and entry point)

### ⏺ Claude

I'll write the tests first, as usual, and show them before implementing.

> Tools: Write(src/test/java/com/example/obsi/io/DuplicateKeyScanTest.java) · Write(src/test/java/com/example/obsi/calculation/BooksInputTest.java)

### ⏺ Claude

Now the existing test classes: BookScreenTest, ObsiCalculationTest, InputParserTest.

> Tools: Bash(Pass NONE through existing BookScreenTest calls) · Edit(src/test/java/com/example/obsi/calculation/BookScreenTest.java) · Bash(Update ObsiCalculationTest for BooksInput and add duplicate-key tests)

### ⏺ Claude

Now InputParserTest:

> Tools: Bash(Update InputParserTest for BooksInput and add duplicate tests)

### ⏺ Claude

The A6 tests are written but not implemented yet, so they don't compile. Two small additions to the plan:
- `BooksInput`'s JSON field is named `array`, not `books`, to avoid `input.books().books()`.
- `BooksInput` rejects an explicit `NONE` in the map, so the map only ever holds real duplicates.

**`io/DuplicateKeyScanTest` (new)**

`DuplicateKeyScan.scan(String)` returns a `Map<Integer, KeyDuplication>`.

Outside the books, the run fails with `MALFORMED_INPUT` and detail `duplicate key: <name>`:
- `duplicateCalculationTimeFailsTheRun`
- `duplicateBooksFailsTheRun`
- `duplicateUnknownTopLevelKeyFailsTheRun`: a duplicate unknown top-level key (`version`).
- `duplicateInsideIgnoredTopLevelFieldFailsTheRun`: `{'meta': {'a': 1, 'a': 2}}`.
- `duplicateInsideTopLevelArrayOtherThanBooksFailsTheRun`: `{'meta': [{'a': 1, 'a': 2}]}`.
- `booksKeyThatIsNotTopLevelIsNotTreatedAsBooks`: `{'meta': {'books': [{'a': 1, 'a': 2}]}}`. This is the test you asked for.
- `topLevelDuplicateAfterABookDuplicateStillFailsTheRun`: the scan doesn't stop after recording a book.

No duplicates, empty map:
- `sameKeysInSiblingBooksAreNotDuplicates`
- `sameKeyInSiblingNestedObjectsOfOneBookIsNotADuplicate`: `venue.id` and `operator.id`.
- `sameKeyAtDifferentDepthsOfOneBookIsNotADuplicate`: `exchange` and `venue.exchange`.

Inside a book, the book is recorded in the map:
- `duplicateSideMarksThatBookOnly`: gives `{1: INSIDE_BOOK}`.
- `duplicateInsideIgnoredFieldOfBookMarksTheBook`: `venue: {id, id}`.
- `duplicateDeepInsideBookMarksTheBook`: `venue.feeds[0].meta.x` twice.
- `duplicateExchangeInsideNestedObjectIsInsideBook`: a nested `exchange` gives `INSIDE_BOOK`, not `EXCHANGE_KEY`.
- `duplicateInsideBookThatIsNotAnObjectMarksTheBook`: `[[{'a': 1, 'a': 2}]]`.
- `duplicateExchangeKeyOfBookIsExchangeKey`
- `duplicateExchangeKeyWinsOverOtherDuplicatesInEitherOrder`: parameterized, with the other duplicate appearing before and after the `exchange` duplicate.
- `duplicatesInSeveralBooksMarkEachOfThem`: gives `{0: INSIDE_BOOK, 2: EXCHANGE_KEY}`.

**`calculation/BooksInputTest` (new)**
- `duplicationAtReturnsRecordedDuplication`
- `duplicationAtReturnsNoneForBookWithoutDuplicates`
- `nullBooksThrows` and `booksThatIsNotAnArrayThrows`: both throw an IAE with "books must be a JSON array". These replace `ObsiCalculationTest.nullBooksThrows`, which I removed.
- `negativeIndexThrows`, `indexAtSizeThrows` and `recordedNoneThrows`: each throws an IAE.

**`BookScreenTest`**

Existing calls now pass `KeyDuplication.NONE`. New tests:
- `duplicateKeyInsideValidBookExcludesItUnderItsName`: `NamedExclusion` "Alpha".
- `duplicateKeyInsideBookWithBlankNameExcludesItAsIndex`: `UnnamedExclusion` "books[2]".
- `duplicateExchangeKeyExcludesValidBookAsIndex`: `UnnamedExclusion` "books[2]".

**`ObsiCalculationTest`**

`books(...)` now builds a `BooksInput` with no duplicates, and a new `calculate(Map, String...)` helper takes the duplicates map. New tests:
- `bookWithDuplicateKeyIsListedInInputOrderAmongOtherExclusions`: books Far, A, Unreadable (marked `INSIDE_BOOK`), Bad, B. Expected result: 100.00, v_T 2, excluded `[Far, Unreadable, Bad]`. That's the same result as the existing Far/Bad test, since Unreadable drops out before the deviation screen.
- `bookWithDuplicateKeyCountsInTheDuplicateNameCheck`: `DUPLICATE_EXCHANGE` "Alpha".
- `bookWithDuplicateExchangeKeyHasNoNameForTheDuplicateNameCheck`: two books both named "Alpha", the first marked `EXCHANGE_KEY`. The run succeeds with excluded `["books[0]"]`.
- `onlyBookWithDuplicateKeyFailsWithNoBookSurvives`

**`InputParserTest`**

Existing tests now read the books through `books().array()`. New tests:
- `topLevelDuplicateFailsBeforeFieldChecks`: `'books': 5, 'books': []`. The last value is valid, so only the scan can catch this. It fails with "duplicate key: books".
- `bookDuplicateDoesNotFailTheRunAndIsCarriedToTheBooks`: `duplicationAt(0)` is `NONE` and `duplicationAt(1)` is `INSIDE_BOOK`.

OK to implement?

### ❯ Tomas · 18:48

I agree, with one change in ObsiCalculationTest: the array-building line is duplicated between books(...) and calculate(Map, ...). Add books(Map, String...) as the single builder, and make books(String...) and calculate(String...) delegate with Map.of(). Then implement

> Tools: Bash(Make books(Map, String...) the single builder; show screen()) · Bash(Check Jackson 3 streaming API names) · Write(src/main/java/com/example/obsi/calculation/KeyDuplication.java) · Write(src/main/java/com/example/obsi/calculation/BooksInput.java) · Edit(src/main/java/com/example/obsi/calculation/BookScreen.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Edit(src/main/java/com/example/obsi/calculation/ObsiCalculation.java) · Write(src/main/java/com/example/obsi/io/DuplicateKeyScan.java) · Bash(Wire the scan into InputParser, compile, check imports) · Bash(Remove unused import and recompile)

### ⏺ Claude

Fixing a leftover blank line from the removed import, then I'm done.

> Tools: Bash(Remove the double blank line and recompile)

### ⏺ Claude

Duplicate-key handling (A6) is in. Main and test sources compile and no imports are left unused; I haven't run the tests. In `ObsiCalculationTest`, `books(Map, String...)` is now the only builder, and `books(String...)` and `calculate(String...)` delegate with `Map.of()`.

**`calculation`**
- **`KeyDuplication`** is a public enum with `NONE`, `INSIDE_BOOK` and `EXCHANGE_KEY`.
- **`BooksInput(JsonNode array, Map<Integer, KeyDuplication> duplicates)`** is a public record:
  - Its constructor throws an IAE if `array` isn't a JSON array, if an index is out of range, or if a book is recorded as `NONE`. It also copies the map.
  - `duplicationAt(index)` returns `NONE` for any book not in the map.
- **`BookScreen.screen(book, index, duplication)`:**
  - `EXCHANGE_KEY` or an invalid name gives an `UnnamedExclusion`.
  - Otherwise `INSIDE_BOOK` or missing sides give a `NamedExclusion`.
  - The remaining checks are unchanged.
- **`ObsiCalculation.calculate(BooksInput, DeviationScreen)`:** `screenBooks` passes each book's duplication to the screen. The array check moved into `BooksInput`.

**`io`**
- **`DuplicateKeyScan.scan(String)`** is package-private.
  - **How it reads:** a streaming parser with one key set per object. Only the array under the top-level `books` key is treated as books.
  - **Inside `books[i]`:** a repeated key at the book's own level records `EXCHANGE_KEY` if the key is `exchange`, and `INSIDE_BOOK` otherwise. Anything deeper, or inside a book that isn't an object, records `INSIDE_BOOK`. `EXCHANGE_KEY` wins over `INSIDE_BOOK` whichever comes first.
  - **Anywhere else:** a repeated key throws `MALFORMED_INPUT` with detail "duplicate key: <name>".
  - **Return value:** an unmodifiable map.
- **`InputParser.parse`** now runs `readTree`, then the scan, then the structure checks, then the time check, and returns `ParsedInput(calculationTime, new BooksInput(books, duplicates))`.
- **`InputParser.BOOKS_FIELD`** is now package-private, so the scan uses the same constant.

### ❯ Tomas · 18:54

Two InputParserTest cases fail (emptyInputIsMalformed, "" and "   "): readTree returns a MissingNode for empty input, the scan then gets a null first token and switch(null) throws an NPE. Fix the order, requireObject(readTree(json)) first, then DuplicateKeyScan.scan(json), then the field checks. The scan now only sees objects, so remove the non-object branch in scanInput

> Tools: Bash(Reorder parse checks, drop non-object scan branch, compile)

### ⏺ Claude

I fixed the order, so the two failing empty-input cases should now pass. Main and test sources compile; I haven't run the tests.

- **`InputParser.parse`** now runs `requireObject(readTree(json))` first, then `DuplicateKeyScan.scan(json)`, then the field and time checks. Empty input fails in `requireObject` with "input must be a JSON object" before the scan runs.
- **`DuplicateKeyScan.scanInput`** no longer has the non-object branch. It reads the first token and calls `scanTopLevelObject()`.

The scan now assumes it's given an object, but nothing checks that. If it were called directly with a top-level array, it would return an empty map rather than fail. I could add an IAE in `scanInput` when the first token isn't `START_OBJECT`, plus a test, which would fit the fail-fast rule. Should I add it?

### ❯ Tomas · 18:58

Yes, add it. An IAE in scanInput when the first token isn't START_OBJECT, plus a scan test for a top-level array. It's a programming error, not bad input, so IAE rather than ObsiException

> Tools: Bash(Add the object guard and its test, then compile)

### ⏺ Claude

I added the guard and its test. Main and test sources compile; I haven't run the tests.

- **`DuplicateKeyScan.scanInput`** now throws `IllegalArgumentException("duplicate key scan needs a JSON object")` when the first token isn't `START_OBJECT`.
- **`DuplicateKeyScanTest.topLevelArrayThrows`** scans `[{'a': 1, 'a': 2}]` and expects an IAE. The array contains a duplicate key on purpose: the test passes only if the guard fires, not if the scan reaches the duplicate and throws `ObsiException`. The test sits under a new "programming errors" group comment.

### ❯ Tomas · 19:06

Next: output and the CLI, which completes Task 1. Plan first, no code yet.

Contract (from the assessment):
- Success: one JSON object on stdout, exit 0:  {"index": "OBSI", "calculationTime": <echo>, "status": "published", "value": "100.23", "metadata": {"utilizedDepth": "4", "excludedExchanges": ["Gamma", "Delta"]}} value and utilizedDepth are decimal strings (toPlainString, value has 2 decimals).
- Failure: one JSON object on stderr, nonzero exit, nothing on stdout, no stack traces: {"index": "OBSI", "calculationTime": <echo or null>, "status": "failed", "reason": "<concise>"}
- Usage: ./run.sh <path>. --new-ped comes with Task 2, adding it should be a one-line change.

Decisions:
- A7: null time for input errors (MALFORMED_INPUT, INVALID_CALCULATION_TIME, DUPLICATE_EXCHANGE, CLI errors), echoed for NO_BOOK_SURVIVES, UNCROSSING_EXHAUSTED, NO_UTILIZED_DEPTH. FailureReason says which reasons are input errors.
- A5: missing path, extra arguments, unknown flag, missing or unreadable file: failure JSON, null time.
- Unexpected exceptions: failure JSON with a generic reason.
- reason = the FailureReason message, plus the detail when present.
- Write UTF-8 regardless of the platform locale.
- System.exit only in main; the logic takes args and both streams and returns the exit code, so tests need no subprocess.

In the plan: where output writing lives, public surface changes, exit codes, the time rule for the catch-all, and the test list (the sample end to end with exact stdout, and each failure kind's stream, exit code and time).

> Tools: Bash(Inspect run.sh, pom, FailureReason, docs)

### ⏺ Claude

Here's the plan for output and the CLI. Nothing has changed yet.

**Where things live**
- **`io.OutputFormatter`** is new: public, with static methods that return the JSON as a `String`.
  - `success(String calculationTime, CalculationResult result)`
  - `failure(String calculationTime, String reason)` and `failureWithoutTime(String reason)`. Using two methods avoids a nullable or `Optional` parameter.
  - It builds an `ObjectNode` in contract field order and writes it with the `io` mapper.
  - The value is `toPlainString()` of the published value, so "100.00" stays "100.00". `utilizedDepth` is `toPlainString()` too.
  - Output is one compact line followed by `\n`.
- **`com.example.obsi.ObsiCommand`** is new and package-private, next to `Main`. It handles everything about the process:
  - **Arguments and reading:** it parses the arguments and reads the file with `Files.readString`.
  - **Pipeline:** it runs the parser, then the calculation, then the formatter.
  - **Writing:** it picks the stream and the exit code, and writes `json.getBytes(UTF_8)` with `PrintStream.writeBytes`. The output is UTF-8 whatever the platform's `stdout.encoding` is.
  - **Entry point:** `static int run(String[] args, PrintStream stdout, PrintStream stderr)`.
  - **Test seam:** the static `run` uses an instance built with `ObsiCalculation::calculate`, passed as a JDK `BiFunction<BooksInput, DeviationRule, CalculationResult>`. Tests can build one with a throwing lambda, which is the only way to reach the catch-all and `UNCROSSING_EXHAUSTED`, since the pipeline can't trigger either.
- **`Main.main`** becomes `System.exit(ObsiCommand.run(args, System.out, System.err))`. `run.sh` already runs the jar; I'll check that `main.class` points at `Main`.

**Arguments, so `--new-ped` is one line later**
- **Option table:** `private static final Map<String, DeviationRule> RULE_OPTIONS = Map.of();`. Task 2 adds `"--new-ped", DeviationRule.NEW_PED`, plus the enum constant itself.
- **Parsing:**
  - Arguments are read left to right. Anything starting with `-`, other than a bare `-`, is an option and must be in the table. Everything else is a path.
  - Exactly one path is required. The default rule is `DeviationRule.BASELINE`.
- **Details:** "missing input path", "unknown option --fast", "unexpected argument extra.json". The first problem found is the one reported.

**Public surface changes**
- **`calculation.DeviationRule`** is a new public enum with `BASELINE`. A package-private `screen()` returns the `DeviationScreen`. This keeps `DeviationScreen` and `Book` internal.
- **`ObsiCalculation`** becomes a public class:
  - New public method: `calculate(BooksInput, DeviationRule)`, which delegates to the existing package-private `calculate(BooksInput, DeviationScreen)`. The contract tests keep using lambdas through the existing method.
- **`CalculationResult`** becomes public.
- **`FailureReason`:**
  - New public method: `isInputError()`, backed by a constructor flag. It's true for `MALFORMED_INPUT`, `INVALID_CALCULATION_TIME`, `DUPLICATE_EXCHANGE` and the two new CLI reasons.
  - New reasons:
    - `INVALID_ARGUMENTS`, "invalid arguments"
    - `UNREADABLE_INPUT`, "cannot read input file". The detail is the path as given, and the `IOException` is the cause.
  - `message()` stays package-private. The reason text is `ObsiException.getMessage()`, which is already message plus ": " plus detail.
- **Input file errors:**
  - A file that isn't valid UTF-8 (`CharacterCodingException`) gives `MALFORMED_INPUT`, "input is not valid UTF-8".
  - Any other `IOException`, or an `InvalidPathException`, gives `UNREADABLE_INPUT`. That covers a missing file, a directory or no permission.

**Exit codes**

| Code | When |
|---|---|
| 0 | published |
| 1 | calculation failure on valid input (`NO_BOOK_SURVIVES`, `UNCROSSING_EXHAUSTED`, `NO_UTILIZED_DEPTH`) |
| 2 | input error (`isInputError()`), including A5 |
| 3 | internal error |

**The time rule for the catch-all**

Any other `RuntimeException` gives reason "internal error", with no detail, so no exception text or stack trace leaks. The time is echoed if the input had already parsed, because the time is known to be valid by then, and is null before that. That matches A7, where null means the input didn't conform; a bug isn't the input's fault. Errors such as `OutOfMemoryError` aren't caught.

**Tests**

`ObsiCommandTest`:
- **How they run:** files go in a `@TempDir`, and both streams are captured as UTF-8. Every failure test checks that stdout is empty.
- **Success, exit 0, stderr empty:**
  - the sample end to end, with exact stdout:
    `{"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published","value":"100.23","metadata":{"utilizedDepth":"4","excludedExchanges":["Gamma","Delta"]}}\n`
  - `.000Z` echoed unchanged
  - no exclusions, which gives `"excludedExchanges":[]`
  - a non-ASCII exchange name in `excludedExchanges` written as UTF-8 bytes (`ö` is `C3 B6`)
- **Input errors, exit 2, `"calculationTime":null`:**

  | Case | Expected reason |
  |---|---|
  | no arguments | "invalid arguments: missing input path" |
  | two paths | "invalid arguments: unexpected argument …" |
  | `--fast` alone | "invalid arguments: unknown option --fast" |
  | `--fast` with a valid path | "invalid arguments: unknown option --fast" |
  | missing file | "cannot read input file: <path>" |
  | a directory | "cannot read input file: <path>" |
  | invalid UTF-8 | "malformed input: input is not valid UTF-8" |
  | invalid JSON | "malformed input: input is not valid JSON" |
  | a duplicate top-level key | "malformed input: duplicate key: books" |
  | a `+01:00` time | the time message, followed by the time |
  | a duplicate exchange name | "duplicate exchange name: Alpha" |

- **Calculation failures, exit 1, time echoed:**
  - `NO_BOOK_SURVIVES`, end to end
  - `NO_UTILIZED_DEPTH`, end to end
  - `UNCROSSING_EXHAUSTED`, through the seam
- **Internal error, exit 3:** the seam throws `IllegalStateException("secret")`. The output is `"reason":"internal error"`, "secret" doesn't appear, and the time is echoed.

`OutputFormatterTest`:
- the exact success line
- the exact failure line with a time, and with `null`
- a value of 100.00 written as "100.00"
- a `utilizedDepth` of `1E+1` written as "10"

`FailureReasonTest`: parameterized, checking which reasons are input errors and which aren't.

Exit codes 1, 2 and 3 are my recommendation. The simpler option is 1 for every failure.

Should failures use exit codes 1, 2 and 3 by kind, or 1 for every failure?

### ❯ Tomas · 19:13

I agree. Use exit codes 1, 2 and 3 by kind. Go ahead

### ⏺ Claude

Tests first, as usual.

> Tools: Bash(Check main class property and build script) · Bash(List pom plugins and jar settings) · Write(src/test/java/com/example/obsi/ObsiCommandTest.java) · Write(src/test/java/com/example/obsi/io/OutputFormatterTest.java) · Write(src/test/java/com/example/obsi/calculation/FailureReasonTest.java) · Edit(~/.claude/projects/-Users-tomasperezsegura-Projects-obsi-index/memory/obsi-input-decisions.md)

### ⏺ Claude

I've written the tests but nothing is implemented yet, so they don't compile. I also saved the exit-code decision to memory.

**One problem outside the plan:** `run.sh` runs `java -jar target/obsi-index.jar`, but the jar contains only our classes and its manifest has no `Class-Path`. So `./run.sh` would fail with `NoClassDefFoundError` for Jackson. I suggest adding `maven-shade-plugin` to `pom.xml` so the jar includes Jackson.

**`ObsiCommandTest` (new, in `com.example.obsi`)**
- **How it runs:**
  - The streams are `PrintStream`s that use Latin-1, standing in for a non-UTF-8 locale. Output is decoded as UTF-8, so a test fails if the command writes in the stream's own charset.
  - Every failure goes through `assertFailure(run, exitCode, time, reason)`. It checks the exit code, that stdout is empty, and the exact stderr line, with `null` or the quoted time.
- **Published, exit 0, exact stdout, stderr empty:**
  - `sampleIsPublishedOnStdout`
  - `calculationTimeIsEchoedUnchanged`: the `.000Z` time.
  - `noExclusionsGiveAnEmptyList`: books A and B give 100.00, v_T 2 and `[]`.
  - `nonAsciiExchangeNameIsWrittenAsUtf8`: `["Börse"]`.
  - `defaultDeviationRuleIsBaseline`: uses the seam to record the rule passed to the calculation.
- **Command-line errors, exit 2, null time:**
  - `noArgumentsFail`
  - `twoPathsFail`
  - `unknownOptionFails`, with `--fast` and `-x`
  - `unknownOptionFailsEvenWithAValidPath`
  - `missingFileFails`
  - `bareDashIsAPathNotAnOption`
  - `directoryFails`
- **Input errors, exit 2, null time:**
  - `fileThatIsNotUtf8Fails`
  - `invalidJsonFails`
  - `topLevelDuplicateKeyFails`
  - `invalidCalculationTimeFails`
  - `duplicateExchangeNameFails`
- **Calculation failures, exit 1, time echoed:**
  - `noBookSurvivingFails`
  - `noUtilizedDepthFails`
  - `uncrossingExhaustedFails`, through the seam
- **Internal error, exit 3:** `unexpectedExceptionGivesInternalErrorWithoutItsMessage`. The seam throws `IllegalStateException("secret")`, and the test expects the exact line with reason "internal error" and the time echoed.

**`OutputFormatterTest` (new, in `io`)**
- `successLine`
- `valueKeepsTrailingZeros`: "100.00".
- `utilizedDepthIsWrittenWithoutExponent`: `1E+1` is written as "10".
- `failureLineWithTime`
- `failureLineWithoutTime`

**`FailureReasonTest` (new)**
- `inputErrors`: true for the five input-error reasons.
- `calculationFailures`: `EXCLUDE` mode over those five, so any reason added later lands here unless it's listed as an input error.

**Details these tests fix**
- **The formatter returns the JSON without a newline.** The command adds the `\n` when it writes.
- **The seam method is called `execute`.** The static method is `run(args, stdout, stderr)`. An instance method with the same signature can't have the same name, so the instance one is `new ObsiCommand(calculation).execute(...)`.
- **Two constructors become public:**
  - the one-argument `ObsiException(FailureReason)`, which the seam test uses
  - `CalculationResult`'s compact constructor, because a public record's canonical constructor has to be public

Should I implement it, and add `maven-shade-plugin` to `pom.xml` so `./run.sh` works?

### ❯ Tomas · 19:27

Implement it, with one change: keep ObsiException(FailureReason) package-private. In uncrossingExhaustedFails, use the public (reason, detail) constructor with a detail such as "bids" and expect the reason with it. Don't add the shade plugin yet, after I commit this, we'll do packaging as its own step

> Tools: Edit(src/test/java/com/example/obsi/ObsiCommandTest.java) · Bash(Show ObsiCalculation header) · Bash(Make the calculation entry point public, add DeviationRule and input-error flag) · Write(src/main/java/com/example/obsi/io/OutputFormatter.java) · Write(src/main/java/com/example/obsi/CommandLine.java) · Write(src/main/java/com/example/obsi/ObsiCommand.java) · Write(src/main/java/com/example/obsi/Main.java) · Bash(Compile and check for unused imports)

### ⏺ Claude

Output and the CLI are implemented, which completes Task 1 apart from packaging. Main and test sources compile, and no imports are left unused; I haven't run the tests. `uncrossingExhaustedFails` now throws with detail "bids" and expects "uncrossing exhausted one side of the book: bids". `ObsiException(FailureReason)` stays package-private.

**`calculation`**
- **`DeviationRule`** is a public enum with `BASELINE`, which holds a `BaselineDeviationScreen`. `screen()` is package-private.
- **`ObsiCalculation`** is public, with a public `calculate(BooksInput, DeviationRule)` that delegates to the package-private `calculate(BooksInput, DeviationScreen)`. `CalculationResult` and its compact constructor are public.
- **`FailureReason`** adds `INVALID_ARGUMENTS` "invalid arguments" and `UNREADABLE_INPUT` "cannot read input file", plus a public `isInputError()` backed by a constructor flag.

**`io.OutputFormatter`**
- **Methods:** `success`, `failure` and `failureWithoutTime`. Each builds an `ObjectNode` in contract field order and returns compact JSON with no newline.
- **Numbers:** written with `toPlainString()`.
- **Time:** `success` and `failure` fail fast on a null time.

**`com.example.obsi`**
- **`CommandLine(String path, DeviationRule deviationRule)`** is a package-private record with `parse(args)`:
  - **Order:** arguments are read left to right, and the first problem is reported.
  - **Options:** anything starting with `-`, other than a bare `-`, is an option and is looked up in `RULE_OPTIONS`. That map is empty for now; Task 2 adds the `--new-ped` line there.
- **`ObsiCommand`:**
  - **Entry points:** static `run(args, stdout, stderr)`, and `execute` on an instance built with a `BiFunction` calculation.
  - **Before parsing finishes:** any failure while parsing arguments, reading the file or parsing the input is written without a time. A `CharacterCodingException` gives `MALFORMED_INPUT`; any other `IOException` or an `InvalidPathException` gives `UNREADABLE_INPUT`.
  - **Calculation failures:** input errors are written without a time and exit 2. Other `ObsiException`s echo the time and exit 1.
  - **Unexpected exceptions:** they give "internal error", exit 3, with the time echoed after parsing and null before.
  - **Writing:** the line goes to stdout only on success, otherwise to stderr. It's written as UTF-8 bytes plus `\n`.
- **`Main.main`** calls `System.exit(ObsiCommand.run(args, System.out, System.err))`.

`./run.sh` won't work until the packaging step: the jar still doesn't include Jackson.

## Saturday 12 December 2026

### ❯ Tomas · 13:14

Next: packaging. Change the files only, I'll run the build

Goal (assessment): ./build.sh builds the runnable JAR, after that, ./run.sh <path> must run offline with only Java 25 installed. Right now target/obsi-index.jar doesn't contain Jackson.
- Add maven-shade-plugin (the latest release, check Maven Central) so target/obsi-index.jar includes Jackson and keeps Main as the main class. run.sh's path stays the same.
- Jackson 3's jars contain module-info and may be multi-release: make sure the shaded jar still works (keep the Multi-Release manifest entry if needed, filter module-info and signature files) and the build has no shade warnings that matter.
- build.sh: check the Java that mvnw will use.

> Tools: Bash(Check latest shade plugin, show pom and mvnw Java lookup) · Bash(Inspect Jackson jars for module-info, multi-release, services) · Bash(Show runtime classpath and module-info locations) · Bash(Find which jackson-annotations version databind 3.3.0 uses) · Bash(Inspect jackson-annotations jar)

### ⏺ Claude

Writing the shade config now: the Jackson jars have three root `module-info.class` files, `jackson-core` is multi-release (versions 17/21/23), and `LICENSE`/`NOTICE` overlap across the three jars.

> Tools: Bash(Add shade plugin to pom, rewrite build.sh Java check, validate syntax) · Bash(Check the Java version probe used by build.sh)

### ⏺ Claude

I've changed only `pom.xml` and `build.sh` and haven't run the build. I checked both files' syntax, and the Java version check in `build.sh` reads 25 on this machine. Two things to check after your build are at the end.

**`pom.xml`: `maven-shade-plugin` 3.6.2**

3.6.2 is the latest release on Maven Central. It runs in the `package` phase and replaces `target/obsi-index.jar` with the shaded jar, so `run.sh` needs no change. The unshaded jar is kept as `original-obsi-index.jar`.

- **Manifest:**
  - `Main-Class` is `${main.class}`. The jar plugin's existing setting is unchanged, so both point at the same property.
  - `Multi-Release: true` is added. `jackson-core` is multi-release, with classes under `META-INF/versions/17`, `21` and `23`. The shaded manifest only keeps our own manifest's entries, so without this line those classes would be ignored.
- **Filters on all three jars:**
  - Removed: `module-info.class` and `META-INF/versions/*/module-info.class`. Each of the three Jackson jars has one at its root.
  - Removed: signature files (`*.SF`, `*.DSA`, `*.RSA`, `*.EC`). Jackson isn't signed, so this only guards against future dependencies.
- **Overlapping resources, which would otherwise cause shade warnings:**
  - `META-INF/LICENSE`: all three jars use Apache 2.0, so I kept `jackson-databind`'s copy and dropped the other two. `jackson-core`'s third-party licenses have their own file names and stay.
  - `META-INF/NOTICE`: the three are merged with `ApacheNoticeResourceTransformer`.
  - `META-INF/services`: merged with `ServicesResourceTransformer`.
- **`createDependencyReducedPom` is false,** so the build doesn't write `dependency-reduced-pom.xml` into the project root.

**`build.sh`: the Java check now uses the same Java as `mvnw`**
- **Which Java:** `$JAVA_HOME/bin/java` if `JAVA_HOME` is set, otherwise `java` on the `PATH`. That's the order `mvnw` and Maven use.
- **Version:** read from `java.specification.version` via `-XshowSettings:properties`, which is the same across vendors. Anything below 25 fails, and the message names the Java it found and whether it came from `JAVA_HOME` or the `PATH`.
- **JDK check:** it also fails if there's no `javac` next to that `java`, since a JRE can't compile.

**After your build:**
1. Run `./mvnw -B package` without `-q` once and check the shade output for "overlapping" warnings.
2. Run `./run.sh data/sample-input.json`.

`run.sh` still uses `java` from the `PATH`. If `JAVA_HOME` points at Java 25 but the `PATH` has an older Java, the build passes and `run.sh` fails with `UnsupportedClassVersionError`.

Should `run.sh` pick Java the same way as `build.sh`?

### ❯ Tomas · 13:30

Two changes, then done:
- build.sh: remove the javac check. Maven already fails clearly on a JRE ("No compiler is provided in this environment"), and the sibling-javac test can wrongly fail, like for a  ~/bin/java symlink to a full JDK. Keep the version check.
- run.sh: yes, pick java the same way (JAVA_HOME if set, otherwise PATH). No other checks.

> Tools: Bash(Drop javac check, make run.sh honor JAVA_HOME, check syntax)

### ⏺ Claude

I made both changes. Both scripts pass a syntax check; I haven't run either.

- **`build.sh`:** the `javac` check is gone, and the "no java found" message now just says "Java 25 or newer is required". The Java lookup and the version check are unchanged.
- **`run.sh`:** it uses `$JAVA_HOME/bin/java` when `JAVA_HOME` is set, otherwise `java` from the `PATH`, then runs `exec … -jar target/obsi-index.jar "$@"` as before. It has no other checks.

### ❯ Tomas · 14:27

Next: Task 2, the --new-ped rule. Plan first, no code yet. The design is decided, I'll write proposal.md myself.

Rule (replaces only the deviation screen):
- adjusted mid m'_e = m_e / (1 + p_e), p_e = approved premium (0 if none), DECIMAL128, exact when p = 0.
- median of the adjusted mids (baseline rules), deviation = 100 × |m'_e − median| / median.
- exclude when deviation > L(T), exactly at the limit passes.
- L(T) = 1.5% in an unlock window [start, start + 48 h), else 5% on a weekend (Sat 00:00 to Mon 00:00 UTC), else 3%. T = calculationTime.
- Limits, window, weekend and a 0.03 premium cap are code constants.

Input, read only under --new-ped (otherwise ignored, as now):
- "unlockStartTimes": optional array of UTC instants ending in Z (calculationTime rule).
- "approvedPremiums": optional object, exchange name → signed fraction (0.02 = 2%). Keys stripped and matched case-sensitively like exchange names, unmatched keys ignored.
- One new input-error FailureReason (exit 2, null time) for: a field that's null or the wrong type, a bad unlock time, a premium that isn't a number or is beyond ±0.03, a key blank after stripping, two keys equal after stripping.

Wiring: --new-ped goes in RULE_OPTIONS. The screen needs T, unlocks and premiums per snapshot, but DeviationScreen gets only books and DeviationRule holds a fixed screen. Propose how to build it per snapshot without calculation depending on io.

data/new-ped.json: weekday (2026-10-27), an unlock that has already ended, publishes in both modes. The sample's books, plus normal exchanges that hold the median near 100.3, one exchange ~4% away (kept by baseline, excluded by --new-ped) and one ~3.8% above with premium 0.02 (kept only thanks to it). Give its exact output in both modes.

In the plan: the wiring, where parsing and validation live, and the test list

> Tools: Bash(Show sample input and current parameter/rule/parser shapes) · Bash(Build candidate data file and compute both modes' results with the real pipeline)

### ⏺ Claude

Both modes come out at 100.31 with depth 11, so the file wouldn't show a visible difference. I'll adjust Theta's size so `--new-ped`'s exclusion moves the value.

> Tools: Bash(Try Theta and Iota sizes to find visibly different results)

### ⏺ Claude

Theta at size 2.0 with Iota at 0.5 works: Theta's stale book pulls baseline down to 100.28, and `--new-ped` publishes 100.31. Here are the full outputs for that variant:

> Tools: Bash(Fix the chosen variant and print both outputs)

### ⏺ Claude

Here's the plan for `--new-ped`. Nothing has changed yet. The two expected outputs for `data/new-ped.json` come from the current pipeline, not by hand; how is at the end.

## Wiring

The idea is to separate the choice made on the command line from the rule built for one snapshot.

- **`io.DeviationMode`**, a new public enum with `BASELINE` and `NEW_PED`, is what the command line picks. In `CommandLine`, `RULE_OPTIONS` becomes `Map<String, DeviationMode>`, and `"--new-ped", DeviationMode.NEW_PED` is the promised one line. The mode tells the parser whether to read the two new fields.
- **`calculation.DeviationRule`** changes from an enum to a public sealed interface with two records:
  - `record Baseline()`
  - `record NewPed(Instant calculationTime, List<Instant> unlockStartTimes, Map<String, BigDecimal> approvedPremiums)`. Its compact constructor copies the list and map.

  The parser builds the rule from each snapshot, so per-snapshot data reaches the screen without `calculation` depending on `io`.
- **`ObsiCalculation.calculate(BooksInput, DeviationRule)`** keeps its signature. A new package-private `screenFor(rule)` switches over the two records:
  - `Baseline` gives the stateless `BaselineDeviationScreen`.
  - `NewPed` gives `NewPedDeviationScreen.forRule(rule)`.

  `DeviationScreen` and `Book` stay package-private.
- **`ParsedInput`** becomes `(String calculationTime, BooksInput books, DeviationRule deviationRule)`, and `InputParser.parse(String json, DeviationMode mode)` replaces `parse(String)`.
- **`ObsiCommand`:** `prepare` returns the `ParsedInput`, and the private `Request` record goes away. The command calls `calculation.apply(input.books(), input.deviationRule())`. The `BiFunction` seam keeps its types.

## The calculation side

- **Constants in `ObsiParameters`:**

  | Constant | Value |
  |---|---|
  | `UNLOCK_LIMIT_PERCENT` | 1.5 |
  | `WEEKEND_LIMIT_PERCENT` | 5 |
  | `WEEKDAY_LIMIT_PERCENT` | 3 |
  | `UNLOCK_WINDOW` | 48 hours |
  | `WEEKEND_DAYS` | Saturday and Sunday, in UTC |
  | `PREMIUM_CAP` | 0.03 |
  | `ADJUSTED_MID_PRECISION` | `DECIMAL128` |

- **`NewPedLimit.at(Instant time, List<Instant> unlockStartTimes)`** is new and package-private. It returns 1.5 if any unlock has `start ≤ T < start + 48h`, otherwise 5 if T falls on Saturday or Sunday in UTC, otherwise 3.
- **`NewPedDeviationScreen(BigDecimal limitPercent, Map<String, BigDecimal> premiums)`** is new and package-private. `forRule(NewPed)` works out the limit once from T and the unlocks.
  - `apply`: empty input gives an empty result. Otherwise it takes the median of the adjusted mids, using the existing `BaselineDeviationScreen.median`, and partitions the books in input order.
  - `adjustedMid(mid, premium)` returns the mid unchanged when the premium is zero, otherwise `mid.divide(1 + p, DECIMAL128)`. The premium is looked up by the book's (already stripped) name, defaulting to 0.
- **Shared deviation test:** both screens would use one package-private `Deviation.exceeds(value, median, limitPercent)`, which checks `|value − median| × 100 > L × median`. `BaselineDeviationScreen.deviatesTooFar` would call it too. That's a restructure only.
- **`FailureReason.INVALID_NEW_PED_INPUT`**, "invalid --new-ped input", is an input error: exit 2, null time.

## Where parsing and validation live

- **JSON shape goes in `io`,** in a new package-private `NewPedFieldsParser.parse(JsonNode input, Instant calculationTime)` that returns a `NewPed`.
  - `InputParser` calls it only in `NEW_PED` mode, after the `calculationTime` check, since it needs T.
  - In `BASELINE` mode the fields aren't read at all.
  - A missing field gives an empty list or map.
  - Errors, each `INVALID_NEW_PED_INPUT` with the detail shown:

    | Problem | Detail |
    |---|---|
    | `unlockStartTimes` null or not an array | "unlockStartTimes must be an array" |
    | an unlock time that isn't a string ending in Z that parses | "unlockStartTimes[i] is not an ISO-8601 UTC instant ending in Z" |
    | `approvedPremiums` null or not an object | "approvedPremiums must be an object" |
    | a premium that isn't a JSON number, including numeric strings | "approvedPremiums.K must be a number" |
    | a key blank after stripping | "approvedPremiums has a key that is blank after stripping" |
    | two keys equal after stripping | "approvedPremiums has two keys that strip to K" |

  - The time check is shared: `requireUtcInstant`'s test becomes a package-private helper that returns `Optional<Instant>`. Each caller throws its own reason, so `calculationTime` still fails with `INVALID_CALCULATION_TIME`.
- **The cap goes in `calculation`,** in `NewPed`'s compact constructor. It throws `ObsiException(INVALID_NEW_PED_INPUT, "approvedPremiums.K is outside [-0.03, 0.03]")`.
  - The cap is part of the rule, so all the new methodology numbers live together in `ObsiParameters`, and `io` holds none of them.
  - The error still comes out during parsing, as an input error.
  - Null arguments throw an IAE.
- **Exact duplicate keys** inside `approvedPremiums` already fail with `MALFORMED_INPUT` from `DuplicateKeyScan`, in both modes. That matches how a duplicate inside an ignored field is handled today.

## `data/new-ped.json`

The file has the sample's four books, then five new ones, plus:
```json
"unlockStartTimes": ["2026-10-24T12:00:00Z"],
"approvedPremiums": {"Iota": 0.02}
```
The unlock window is [10-24 12:00, 10-26 12:00), which ended before T on Tuesday 2026-10-27 at 12:00, so the limit is 3%.

The new books:

| Book | Bids | Asks | Mid |
|---|---|---|---|
| Epsilon | 100.2/1.0, 99.9/2.0 | 100.4/1.0, 100.7/2.0 | 100.3 |
| Zeta | 100.25/1.0, 99.95/2.0 | 100.45/1.0, 100.75/2.0 | 100.35 |
| Eta | 100.25/1.0, 99.9/2.0 | 100.55/1.0, 100.85/2.0 | 100.4 |
| Theta | 96.2/2.0 | 96.4/2.0 | 96.3 |
| Iota | 104.0/0.5 | 104.2/0.5 | 104.1 |

The other bids are at most 100.25 and the asks at least 100.3. That way only Theta and Iota cross the rest of the book when consolidated.

Eight books pass the book screen. The median is 100.325 in both modes, the average of Epsilon and Zeta. Iota's adjusted mid doesn't change the middle pair.

| Book | Mid (adjusted) | Deviation | Baseline (5%) | `--new-ped` (3%) |
|---|---|---|---|---|
| Alpha | 100.2 | 0.125% | kept | kept |
| Beta | 100.25 | 0.075% | kept | kept |
| Delta | 150 | 49.51% | excluded | excluded |
| Epsilon | 100.3 | 0.025% | kept | kept |
| Zeta | 100.35 | 0.025% | kept | kept |
| Eta | 100.4 | 0.075% | kept | kept |
| Theta | 96.3 | 4.012% | kept | excluded |
| Iota | 104.1 (102.0588…) | 3.763% (1.728%) | kept | kept only because of its premium |

Exact output:
- `./run.sh data/new-ped.json`:
  `{"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published","value":"100.28","metadata":{"utilizedDepth":"11","excludedExchanges":["Gamma","Delta"]}}`
- `./run.sh --new-ped data/new-ped.json`:
  `{"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published","value":"100.31","metadata":{"utilizedDepth":"11","excludedExchanges":["Gamma","Delta","Theta"]}}`

Theta's two stale units pull the baseline value down to 100.28.

## Tests

**`NewPedLimitTest`**
- a weekday with no unlocks gives 3
- Saturday at 00:00 gives 5
- Friday at 23:59:59.999999999 gives 3
- Sunday at 23:59:59 gives 5
- Monday at 00:00 gives 3
- T equal to an unlock start gives 1.5
- T at start + 48h − 1ns gives 1.5
- T at start + 48h, on a weekday, gives 3
- an unlock that hasn't started gives 3
- an unlock window over a weekend gives 1.5, so the unlock wins
- one active unlock among several gives 1.5
- an ended unlock on a weekday gives 3, the data file's case

**`NewPedDeviationScreenTest`**
- **Limit edges:** with limit 3 and median 100, a mid of 103 is kept and a mid of 103.000001 is excluded.
- **Adjusted mid:**
  - a zero premium returns the mid unchanged
  - 104.1 with premium 0.02 gives 102.0588235294117647058823529411765
  - 98 with premium −0.02 gives 100
- **The median uses adjusted mids:** with A at 100, and B at 102 with premium 0.02, both are kept at deviation 0.
- **Premiums keep or exclude books:**
  - mid 103.8 with premium 0.02 is kept
  - the same book without the premium is excluded
  - a negative premium can push a book out
- **Matching:**
  - a premium for an exchange that isn't in the books is ignored
  - premium keys are case-sensitive
- **Shape:**
  - empty input gives an empty result
  - kept and excluded books stay in input order

**`DeviationRuleTest`**
- premiums of exactly +0.03 and −0.03 are accepted
- ±0.0300001 throws `INVALID_NEW_PED_INPUT`, with the key in the detail

**`ObsiCalculationTest`**
- a book 4% away is excluded under `NewPed` on a weekday and kept on a Saturday
- the same book is kept under `Baseline`

**`ObsiParametersTest`:** the seven new constants.

**`FailureReasonTest`:** `INVALID_NEW_PED_INPUT` is added to the input-error list.

**`InputParserTest`**

Existing tests pass `BASELINE` through their helper. New tests:
- **Results:**
  - `NEW_PED` with neither field gives a `NewPed` with T parsed and an empty list and map
  - both fields are parsed, with the key " Iota " stripped to "Iota"
  - an empty array and an empty object are accepted
- **`BASELINE` ignores the fields:** invalid fields under `BASELINE` are ignored, and the rule is `Baseline`.
- **Field errors**, one test each, checking the detail:
  - `unlockStartTimes` null, an object, or a string
  - an unlock element that is `+00:00`, a number, or `2026-13-01T00:00:00Z`
  - `approvedPremiums` null, an array, or a number
  - a premium that is "0.02", null, or an object
  - a blank or empty key
  - " Iota" together with "Iota"
  - a premium of 0.0301 through the parser
- **Other reasons:**
  - an exact duplicate premium key gives `MALFORMED_INPUT`
  - a bad `calculationTime` together with a bad unlock gives `INVALID_CALCULATION_TIME`

**`ObsiCommandTest`**
- **The data file, exit 0:**
  - `data/new-ped.json` gives the exact baseline line
  - `--new-ped data/new-ped.json` gives the exact `--new-ped` line
  - `data/new-ped.json --new-ped`, with the flag after the path, gives the same `--new-ped` line
- **The sample under `--new-ped`:** it gives the same line as the baseline, 100.23 with `[Gamma, Delta]`.
- **Errors:** `--new-ped` with a premium of "0.02" writes to stderr with exit 2, a null time and "invalid --new-ped input: approvedPremiums.Iota must be a number".
- **The rule passed through the seam:**
  - `defaultDeviationRuleIsBaseline` now checks for a `Baseline` instance
  - a new test checks that `--new-ped` passes a `NewPed` with T, the unlocks and the premiums

## How I got the two outputs

I compiled the current code and ran `Main` on a scratch copy of the planned file; the parser already ignores the two new fields.
- **Baseline line:** the scratch copy run as is.
- **`--new-ped` line:** a baseline run over a copy without Theta. The books it keeps are exactly the ones `--new-ped` keeps (Alpha, Beta, Epsilon, Zeta, Eta, Iota): Iota is 3.74% from that file's median of 100.35, so the 5% rule keeps it. I then added Theta to the excluded list by hand.

Nothing in the repository changed for this.

OK to go ahead?

### ❯ Tomas · 14:40

I agree with the plan. One precision: test "premium is zero" with signum() == 0, not equals (0.00 must take the no-division path too). Go ahead

### ⏺ Claude

Tests first, as usual. Let me check the current test helpers.

> Tools: Bash(Show test helpers to extend) · Bash(Show baseline screen test helpers) · Write(src/test/java/com/example/obsi/calculation/NewPedLimitTest.java) · Write(src/test/java/com/example/obsi/calculation/NewPedDeviationScreenTest.java) · Write(src/test/java/com/example/obsi/calculation/DeviationRuleTest.java)

### ⏺ Claude

Now the edits to existing tests, and the data file:

> Tools: Bash(Extend parameter, failure-reason and calculation tests) · Bash(Move the new constant to the top; show InputParserTest tail) · Bash(Add new-ped parsing tests to InputParserTest)

### ⏺ Claude

Now `ObsiCommandTest` and `data/new-ped.json`:

> Tools: Bash(Add the data file and new-ped command tests) · Bash(Verify data file contents and trailing newline)

### ⏺ Claude

I've written the `--new-ped` tests and added `data/new-ped.json`, since the command tests read it. Nothing is implemented yet, so the tests don't compile.

**New test classes**
- **`NewPedLimitTest`:**
  - **Weekday and weekend:**
    - a weekday with no unlocks gives 3
    - Saturday at 00:00 gives 5
    - Friday at 23:59:59.999999999 gives 3
    - Sunday at 23:59:59 gives 5
    - Monday at 00:00 gives 3
  - **Unlock window:**
    - T equal to an unlock start gives 1.5
    - the last nanosecond of the window gives 1.5
    - the window end gives 3
    - an unlock that hasn't started gives 3, even one nanosecond after T
    - an unlock window over a Saturday gives 1.5
    - one active unlock among several gives 1.5
    - an unlock that has ended, on a weekday, gives 3
- **`NewPedDeviationScreenTest`:** the screen is built directly with a limit of 3.
  - **Limit edges:**
    - 103 against a median of 100 is kept
    - 103.000001 is excluded
    - with a limit of 1.5, a mid of 102 is excluded
  - **Adjusted mid:**
    - `zeroPremiumLeavesTheMidUnchanged`, for "0", "0.00" and "-0.000", uses `assertSame`. That passes only if the zero check uses `signum()` and skips the division.
    - 104.1 with premium 0.02 gives 102.0588235294117647058823529411765
    - 98 with premium −0.02 gives 100
  - **`medianIsTakenOverAdjustedMids`:**
    - Books: A at 97, B at 97, C at 103, and D at 103 with premium 0.03 (adjusted 100).
    - The adjusted median is 98.5, so C (4.57%) is excluded.
    - Over the raw mids, the median would be 100 and all four books would be kept.
  - **Premiums:**
    - a premium keeps a book at 103.8
    - the same book without a premium is excluded
    - a negative premium excludes a book at 102.5
    - a premium for another exchange is ignored
    - premium keys are case-sensitive
  - **Shape:**
    - empty input gives an empty result
    - kept and excluded books stay in input order
- **`DeviationRuleTest`:**
  - premiums of 0.03, −0.03 and 0.0300 are accepted
  - ±0.0300001 gives `INVALID_NEW_PED_INPUT` with "approvedPremiums.Iota is outside [-0.03, 0.03]"
  - a null for any of the three arguments throws an IAE

**Changes to existing tests**
- **`ObsiCalculationTest`:** a new book C at mid 104 is used in three tests:
  - under `NewPed` on a Tuesday it's excluded, `["C"]`
  - under `NewPed` on a Saturday it's kept, `[]`
  - under `Baseline` it's kept, `[]`

  C's size is 0.1, so the run with C kept still publishes. I worked through it by hand: v_T is 1.
- **`ObsiParametersTest`:** the seven new constants.
- **`FailureReasonTest`:** `INVALID_NEW_PED_INPUT` is listed as an input error.
- **`InputParserTest`:**
  - **Existing tests:** they call `parse(json, DeviationMode.BASELINE)`.
  - **Results:**
    - `NEW_PED` with neither field gives T, `[]` and `{}`
    - both fields are read, with the key " Iota " stripped and a negative premium kept
    - an empty array and an empty object are accepted
  - **`BASELINE`:** it ignores invalid new fields and returns `Baseline`.
  - **Field errors**, each checking the reason and the exact detail:
    - `unlockStartTimes` null, an object, or a string
    - an element at `[1]` that is `+00:00`, a number, `2026-13-01T00:00:00Z`, or null
    - `approvedPremiums` null, an array, or a number
    - a premium that is "0.02", null, an object, or `true`
    - a key that is empty or only spaces
    - " Iota" together with "Iota"
    - a premium of 0.0301
  - **Other reasons:**
    - an exact duplicate premium key gives `MALFORMED_INPUT`, "duplicate key: Iota", in both modes
    - a bad `calculationTime` together with a bad `unlockStartTimes` gives `INVALID_CALCULATION_TIME`
- **`ObsiCommandTest`:**
  - **`data/new-ped.json`:**
    - without the flag: exact line, 100.28, `[Gamma, Delta]`
    - `--new-ped` before the path: exact line, 100.31, `[Gamma, Delta, Theta]`
    - `--new-ped` after the path: the same 100.31 line
  - **The sample under `--new-ped`:** the same line as under the baseline, 100.23.
  - **The rule passed through the seam:**
    - `defaultDeviationRuleIsBaseline` now checks for a `Baseline` instance
    - `newPedOptionPassesTheSnapshotsRule` checks that the rule is a `NewPed` with T, `[2026-10-24T12:00:00Z]`, and Iota at 0.02
  - **Errors:** `invalidNewPedInputFails` expects exit 2, a null time and "invalid --new-ped input: approvedPremiums.Iota must be a number".

**`data/new-ped.json`** is formatted like the sample. It contains the nine books, with Theta at size 2.0 and Iota at 0.5, the unlock `2026-10-24T12:00:00Z`, and `{"Iota": 0.02}`.

OK to implement?

### ❯ Tomas · 14:45

Tests and data file look right, go ahead and implement

> Tools: Bash(Show files to change) · Bash(Show CommandLine and ObsiCommand bodies)

### ⏺ Claude

Calculation side first:

> Tools: Bash(Write new-ped calculation classes and wire the rule into ObsiCalculation)

### ⏺ Claude

Now `io` and the CLI:

> Tools: Bash(Write io parsing, wire CLI, compile, check imports)

### ⏺ Claude

`--new-ped` is implemented. Main and test sources compile and no imports are left unused; I haven't run the tests. `adjustedMid` checks the premium with `signum() == 0`, so 0.00 skips the division too.

**`calculation`**
- **`DeviationRule`** is now a public sealed interface with `Baseline()` and `NewPed(calculationTime, unlockStartTimes, approvedPremiums)`.
  - `NewPed`'s compact constructor throws an IAE on any null argument, then checks the cap. Beyond ±0.03 it throws `INVALID_NEW_PED_INPUT`, with the bounds built from `PREMIUM_CAP`.
  - The cap check runs on the map as given, before copying it, so with several bad premiums the first one in input order is reported. `Map.copyOf`'s order changes between runs.
- **`ObsiParameters`** has the seven new constants.
- **New classes, all package-private:**
  - **`NewPedLimit.at(time, unlocks)`** returns 1.5 inside any `[start, start + 48h)`, otherwise 5 on Saturday or Sunday in UTC, otherwise 3.
  - **`NewPedDeviationScreen`:**
    - Built with `(limitPercent, premiums)`, or with `forRule(NewPed)`, which works out the limit from T and the unlocks.
    - `apply` takes the median of the adjusted mids, using the existing median method, and partitions the books in input order.
    - `adjustedMid` returns the mid unchanged when `signum() == 0`, otherwise divides with `DECIMAL128`.
  - **`Deviation.exceeds(value, median, limitPercent)`** is the shared test, `|value − median| × 100 > L × median`. `BaselineDeviationScreen.deviatesTooFar` now calls it.
- **`ObsiCalculation.calculate(BooksInput, DeviationRule)`** builds the screen with a `screenFor` switch: a constant baseline screen, or `NewPedDeviationScreen.forRule`.
- **`FailureReason.INVALID_NEW_PED_INPUT`**, "invalid --new-ped input", is an input error.

**`io`**
- **`DeviationMode`** is a new public enum with `BASELINE` and `NEW_PED`.
- **`UtcInstants.parse(text)`** is new and package-private. It throws `DateTimeParseException` if the text doesn't end in `Z`, otherwise returns `Instant.parse(text)`. Both callers wrap that exception with their own reason and keep it as the cause.
- **`NewPedFieldsParser.parse(input, time)`** is new and package-private. It reads the two fields with the details from the plan. Premiums go into an input-ordered map under their stripped keys, and a second key that strips to the same name fails with `putIfAbsent`.
- **`InputParser.parse(json, mode)`:** after the existing checks, `BASELINE` gives `Baseline()`, and `NEW_PED` passes the parsed T to `NewPedFieldsParser`.
- **`ParsedInput`** now has a `deviationRule` field.

**CLI**
- **`CommandLine`** carries a `DeviationMode`. `RULE_OPTIONS` is `Map.of("--new-ped", DeviationMode.NEW_PED)`.
- **`ObsiCommand`:** `prepare` returns the `ParsedInput`, the `Request` record is gone, and the calculation gets `input.deviationRule()`.

One small side effect: a `calculationTime` that doesn't end in `Z` now has a `DateTimeParseException` as its cause, where before it had none. The reason and detail are unchanged, and no test checks the cause in that case.

### ❯ Tomas · 15:10

Refactor, no behaviour change. Baseline is the new rule with a 5% limit and no premiums, so merge the two screens into one package-private MedianDeviationScreen(limitPercent, premiums):
- factories baseline() (PED_LIMIT_PERCENT, no premiums) and forRule(NewPed)
- it takes over median(), and Deviation.exceeds becomes a private deviatesTooFar(mid, median)
- delete BaselineDeviationScreen, NewPedDeviationScreen and Deviation, and update ObsiCalculation and ObsiCalculationTest.
Merge their two test classes into MedianDeviationScreenTest, dropping the tests that become duplicates

> Tools: Bash(Show baseline screen tests and all references) · Bash(Show the median implementation to move) · Write(src/main/java/com/example/obsi/calculation/MedianDeviationScreen.java) · Write(src/test/java/com/example/obsi/calculation/MedianDeviationScreenTest.java) · Bash(Delete old screens and tests, repoint references, compile) · Bash(Unstage deletions so all changes are unstaged)

### ⏺ Claude

The two screens are now one `MedianDeviationScreen`. Main and test sources compile and no imports are left unused; I haven't run the tests. All changes are unstaged.

**`MedianDeviationScreen(limitPercent, premiums)`** is package-private.
- **Factories:**
  - `baseline()` uses `PED_LIMIT_PERCENT` and an empty premium map.
  - `forRule(NewPed)` uses `NewPedLimit.at(T, unlocks)` and the rule's premiums.
- **`apply`** is the same as the new-rule screen's: median of the adjusted mids, then a partition in input order.
- **Why the baseline is unchanged:** with no premiums every adjusted mid takes the `signum() == 0` path, so it's the plain mid, the same object.
- **Also on the class:**
  - `adjustedMid` stays package-private for its tests.
  - `deviatesTooFar(mid, median)` is private and uses the screen's limit; `HUNDRED` moved here.
  - `median` moved here unchanged.
- **Deleted:** `BaselineDeviationScreen`, `NewPedDeviationScreen` and `Deviation`.
- **`ObsiCalculation`:** `BASELINE_SCREEN = MedianDeviationScreen.baseline()`, and `screenFor` uses `MedianDeviationScreen.forRule`.
- **`ObsiCalculationTest`:** `BASELINE = MedianDeviationScreen.baseline()`.

**`MedianDeviationScreenTest`** replaces both test classes. It has five groups:
- **median** (4 tests)
- **baseline, 5% with no premiums** (9 tests, through `baseline()`)
- **given limit**: `lowerLimitExcludesWhatThreePercentKeeps`
- **adjusted mid** (3 tests)
- **premiums in the screen**, at 3% (6 tests)

**Dropped as duplicates, all from the new-rule test class:**
- `bookExactlyAtTheLimitIsKept` and `bookJustAboveTheLimitIsExcluded` at 3%. The baseline's 5% edge tests check the same comparison, through the factory.
- `emptyInputGivesEmptyResult`, which duplicated `noBooksKeepsAndExcludesNothing`.
- `keptAndExcludedKeepInputOrder`, which duplicated the baseline version.

*Local command: `/export` (15:59)*

