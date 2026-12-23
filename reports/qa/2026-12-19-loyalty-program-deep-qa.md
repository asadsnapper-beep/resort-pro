# GU-02 | Loyalty Program | 19 December 2026

**Hetzner follow-up · release blocker.** [Concurrent redemption](sections/guest-history.test.ts.txt) credited 100. Both simultaneous 80-point requests returned 200. Stored balance was −60 and ledger entries were +100, −80, −80. Require one success, one conflict and 20 remaining. See [developer queue](developer/remaining-fixes.md).

**NO-GO for points with monetary value.** Two successful redemptions spent 160 points from a balance of 100. An award batch also left the account inconsistent with its ledger.

[Developer tasks](./developer/loyalty.md) · [QA inventory](./2026-12-15-master-feature-inventory-and-part-test-plan.md)

## Evidence

Hetzner isolated QA, synthetic Enterprise tenant for API tests, Professional demo for browser checks. The earlier Vitest file loyalty-adversarial.tmp.test.ts ran 11 probes in 4.43 seconds. All 11 assertions matched observed problems. These count as reproductions. The two concurrency checks called the real service directly against PostgreSQL. Other checks used Fastify injection and fixture data.

| ID | Experiment and result | Impact |
|---|---|---|
| L01 Critical | Twenty simultaneous +10 awards produced 20 entries totalling 200. Stored balance differed from 200. Exact final value was not logged. | Staff cannot reconcile rewards. |
| L02 Critical | Two concurrent 80-point redemptions both succeeded from 100. Database ended at −60. | Overspending. |
| L03 Major | Adjust 100 by −500. HTTP 200, balance 0, ledger −500. | Recorded deduction exceeds actual change by 400. |
| L04 Critical | Redeem 100 against a confirmed booking of 1,000. API returned a positive discount. Booking remained 1,000 and no invoice or payment appeared. Service writes points and returns a calculation. | No demonstrated bill credit. Existing draft and final checkout still need a separate test. |
| L05 Major | Two manual +50 awards with the same nonexistent booking reference yielded 100 and two entries. | Unsupported reference and retry risk. |
| L06 Major | Receptionist saved earn rate 777 and redemption rate 1. Marketer program GET returned 403. | Financial policy requires owner review. |
| L07 Major | Bronze/Silver/Gold/Platinum thresholds 1000/5000/100/50 saved. A 60-point award yielded Platinum. | Invalid settings affect eligibility. |
| L08 Major | Detail omitted transaction count after an earn. Separate 60-entry fixture returned 50 without total. | Drawer falls back to zero and older entries are inaccessible there. |
| L09 Major | Unknown tier DIAMOND returned 500. | Invalid filter breaks list. |

## Browser results

Headless Playwright against the running QA build. Owner on 1280×840 Chromium and 390×840 WebKit. Marketer on Chromium. Used demo role selection, waited for network idle, inspected controls and exercised them.

- Both owner views loaded program, accounts and leaderboard with HTTP 200. Five rows rendered. No page-wide horizontal overflow. Table click opened Award, Redeem and Adjust. Search by first name returned one row. Combining it with Bronze showed the correct empty result.
- **L10 Major** — After filtering to one Gold member, Silver and Bronze each displayed 2 (200%). The API groups all accounts while the UI divides by filtered total.
- **L11 Major** — Clicking the first Top Members name produced no drawer in either browser. The response selects names only while the click reads guest.id. Table navigation worked for that same guest.
- **L12 Major** — No enrollment entry appeared on either owner landing view. The drawer's enrollment branch needs a nonmember ID, while both entry lists contain members. Source also shows no page controls beyond the first 50 members.
- **L13 Major** — Marketer received 403 on program, accounts and leaderboard. The screen displayed zeros and “No members yet”.
- **L14 Review** — Settings and examples assume dollars, balance formatting omits the tenant currency, and point inputs use parseInt. The leaderboard query is absent from mutation invalidation. Compare the help page with real enrollment, checkout and expiry capabilities.

## Limits and retest

No live transactions, external notifications or customer data. WebKit used a narrow viewport, without a physical phone. Browser clicks stopped at the controls. Settings saves, award, adjustment and redemption effects above are API/service evidence. Still test nonmember enrollment, disabled mode, role matrix, refresh after mutation, over-50 navigation, keyboard operation, credit through final invoice, cancellation and retry after interruption. The observed balance defects alone block release.
