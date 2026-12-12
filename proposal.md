# PED extension proposal

## Summary

Today the deviation check excludes any exchange whose mid-price is more than 5% from the median. One fixed number has to fit every market condition, so outside weekends it is too loose.

I propose setting the limit by liquidity period (tighter on weekdays and during token unlocks, unchanged at weekends) and removing each exchange's approved, persistent premium before measuring its deviation. Both use only published or scheduled data. The new rule runs with `--new-ped`.

## What we're solving

The check exists to catch a temporary problem at one exchange, such as a stale feed. From the Product Manager meeting:

- Weekend liquidity is thin, so the limit was set wide enough for weekends. On weekdays that is too loose.
- During announced token unlocks, liquidity is much higher for about 48 hours, so the limit should be much tighter.
- Some new exchanges trade at a steady premium to the median. That reflects market structure, not bad data.

The Product Manager wants a solution with a financial basis that is easy to explain to clients.

## Approach A: limits by liquidity period, with a premium adjustment

The limit depends on when the snapshot is taken: during an unlock window, at a weekend, or on a weekday. Each exchange's mid-price is first divided by one plus its approved premium, so an exchange that normally trades 2% higher is compared like for like.

The financial basis: prices for the same token on two exchanges can only drift apart as far as trading costs allow, because arbitrage closes anything wider. High liquidity means low costs and small normal gaps, so a tight limit is safe. A persistent premium is a known market-structure effect, not a temporary error.

Every exclusion fits in one sentence: "Exchange X was 3.4% from the median after its approved 2% premium; the weekday limit is 3%."

## Approach B: limit scaled to the live bid-ask spread

The limit is a multiple of the median bid-ask spread across exchanges in the snapshot, kept between a floor and a cap. The spread measures liquidity directly. It widens at weekends and tightens during unlocks, so the limit follows on its own, even for changes nobody announced.

## Comparison

| | A: period limits + premium | B: spread-scaled limit |
| --- | --- | --- |
| Weekday vs weekend | Yes | Yes, automatically |
| Unlocks | Yes, scheduled | If spreads tighten |
| Persistent premium | Yes | No |
| Unannounced liquidity changes | No | Yes |
| Limit known in advance | Yes, it's published | No, it changes every snapshot |
| Can it be gamed? | Only through approved data | One small order can move the spread, and the limit with it |
| New data needed | Unlock schedule, premiums | None, but the multiplier has no natural value |

## Why A

B adapts on its own, but its limit changes every snapshot, is hard to explain afterwards and can be moved by one small order. It also ignores the premium. A covers all three concerns with rules a client can read in advance, and any result can be reproduced and audited. For a benchmark, predictability matters more than automatic adaptation.

## The rule

```
adjusted mid   m'_e = m_e / (1 + p_e)       p_e = approved premium, 0 if none
deviation      100 × |m'_e − median(m')| / median(m')
exclude when   deviation > L(T)             (exactly at the limit passes)
```

| Period | Limit |
| --- | --- |
| Unlock window: from an announced start until 48 hours later | 1.5% |
| Weekend: Saturday 00:00 to Monday 00:00 UTC | 5% (today's limit) |
| Otherwise (weekday) | 3% |

If an unlock falls on a weekend, the unlock limit applies. The limits are illustrative: real values would come from history, set just above the deviations of healthy exchanges in each period, checked against past incidents and reviewed regularly.

The premium only affects the check. The index still uses each exchange's real prices.

## Data needs and input changes

Two optional fields, read only with `--new-ped` (the baseline ignores them). A sample is in `data/new-ped.json`.

| Field | Format | Source |
| --- | --- | --- |
| `unlockStartTimes` | Array of UTC timestamps ending in `Z` | Public unlock announcements |
| `approvedPremiums` | Exchange name → signed fraction (`0.02` = 2% premium, negative for a discount) | Calculated outside the index, e.g. a trailing 30-day median premium, then approved and reviewed with an effective date |

Premium names are matched like exchange names: spaces around them are ignored and case matters. Premiums for exchanges not in the snapshot are ignored.

The run fails with an input error if a field has the wrong type, a timestamp isn't UTC, a name is blank or repeated, or a premium is beyond ±3%. A premium that large means the exchange is effectively a separate market, which needs a methodology review, and the cap limits the damage of a wrong value.

Limits and time windows are fixed in code because they change only through governance. The schedule and premiums travel with the snapshot because they change often, and this keeps old snapshots exactly reproducible.

## Example

`data/new-ped.json` is a Tuesday snapshot whose only unlock ended the day before, so the 3% weekday limit applies. The median is 100.325.

- Theta is 4.01% below the median: kept by the baseline, excluded with `--new-ped`.
- Iota is 3.76% above, with an approved 2% premium. Adjusted, it is 1.73% away and stays in; without the premium it would be excluded.

`./run.sh data/new-ped.json` publishes 100.28 and `./run.sh --new-ped data/new-ped.json` publishes 100.31, because Theta's low prices no longer pull the index down.

## Risks

- The premium exchange still moves the index, because its real prices enter the consolidated book. Whether to adjust them too is a separate methodology question.
- Unlocks can be volatile. Lagging but healthy exchanges could be excluded, so the unlock limit should be calibrated on past unlocks.
- Tighter limits fail more snapshots when there are few exchanges.
- Premiums need governance: the cap, regular reviews and effective dates.
