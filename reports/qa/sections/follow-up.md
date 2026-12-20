# ResortPro · Handoff decision and follow-up results

**Hold customer release.** The same stay can produce different prices across channels. Completed bookings disappeared after deleting the guest. Two redemptions spent more points than were available. No production data was used. No fixes were deployed.

[All 115 inventory entries](README.md) · [Developer instructions](../developer/remaining-fixes.md) · [Earlier run counts](runs.md)

## What can affect customers immediately

| Area | Reproduced outcome | Evidence |
|---|---|---|
| Guest records | Checked-out booking missing after guest deletion | [History](../2026-12-16-guest-profiles-documents-deep-qa.md) |
| Rewards | 100 points, two 80-point spends, balance −60 | [Ledger](../2026-12-19-loyalty-program-deep-qa.md) |
| Guest support | Complaint saved, three staff roles got 500 and no replies persisted | [Support](BX-03.md) |
| Booking holds | Widget created overlapping pending stays and accepted February 31 | [Widget](PU-11.md) |
| Nightly rates | Quoted 6,600 and stored 5,000 on site and widget | [Rates](RB-03.md) |
| Invoicing | 5,200 became 5,400 on invoice. Simulated extra retry added 100 | [Package](RB-04.md) · [Extras](BX-06.md) |
| Settlement | USD receipts stored as BDT. Paid invoice with PARTIAL booking | [Reconciliation](CG-03.md) |
| Room readiness | Reopened maintenance left room publicly available | [Maintenance](OP-03.md) |
| Payments | Unconfigured methods appeared. Manual confirmation disappeared on reload | [Methods](ST-07.md) · [Checkout](PU-03.md) |

Until fixed, keep affected writes and sales paths out of customer use. Review existing discrepancies separately. Each linked report includes expected behavior and evidence. A passing test for another path does not close a failure.

## Latest sequential API rerun

32 files, 441 passed, 0 failed in 72.35 seconds. Disposable PostgreSQL database qa_sections_roundtrip, zero tenants after the run. Counts overlap the original suite. Each group below lists its own result.

| Section | Integration file stem or prefix | Passed |
|---|---|---:|
| [BX-18](BX-18.md) | `resort-group-*` | 162 |
| [MK-02](MK-02.md) | `crm-*` | 78 |
| [FB-02](FB-02.md) | `restaurant-room-billing` | 37 |
| [ST-10](ST-10.md) | `custom-domain-routes` | 43 |
| [AC-01](AC-01.md) | `billing-service` | 21 |
| [BX-02](BX-02.md) | `guest-notifications and notification-switches` | 29 |
| [BX-01](BX-01.md) | `global-search` | 16 |
| [MK-04](MK-04.md) | `website-section-validation` | 25 |
| [OV-06](OV-06.md) | `report-period-endpoint and daily-report-money` | 19 |
| [ST-01](ST-01.md) | `tenant-settings-location` | 7 |
| [ST-04](ST-04.md) | `plan-flag-sync` | 4 |

The separate checkout and provider run passed 115 of 118. Three currency and status failures persisted. Keep both runs separate from [prior browser and API totals](runs.md).

## Additional checks

The [Super Admin follow-up](admin-controls.test.ts.txt) returned 200 for 11 reads. Trial boundaries and theme duplicate handling passed. Fresh reads confirmed two validation defects despite the probe completing successfully. [Design requests](SA-11.md) stored a negative quote and [campaign links](SA-12.md) stored an empty label.

- [Records](lifecycle.test.ts.txt) · 28 create and fresh reads, 26 updates, 16 removals including one deactivation. [Capacity](CG-07.md) · 105 requests against 5,000 guests. This excludes internet latency.
- [Booking](RB-06.md) · Owner created bookings at desktop and mobile widths. [Expiry](expiry.test.ts.txt) retained fresh and partially paid stays. [Groups](RB-08.md) and [corporate](RB-11.md) covered bulk checkout and invoice duplication.
- [Operations](operations-depth.test.ts.txt) · Vehicle conflict, training and asset transitions checked. Follow up [partial receipts](BX-12.md), [event validation](RB-10.md) and [repeat claim](BX-05.md).
- [OCR](BX-04.md) · Four synthetic fields matched. File retrieval after deletion returned 404. [SMS](MK-03.md) scheduled and cancelled. [Account](account-flow.test.ts.txt) covered password reset, report time and cancellation of deletion request.
- [Builder](MK-04.md) · Four synthetic theme grants, publish and public title verified. Separate partial-update failure remains. [Mobile](CG-06.md) and [accessibility](CG-05.md) found clipped navigation and 27 unnamed buttons.
- [Role matrix](CG-01.md) · 96 reads across eight roles. [Admin](SA-15.md) · Four sign-ins. [Admin API](admin-flow.test.ts.txt) covered filters, plan changes, announcement visibility, audit references and exports.
- [Restore](CG-11.md) · QA data matched after restore. [Build](CG-12.md) · API and web built. Four routes returned 200 before, during and after local candidate switching inside the remote sandbox. Next skipped lint and reported outdated browser data.

## How to reproduce

Work only in the Hetzner QA app at /opt/dev/resortpro-qa on agent/part-by-part-qa. Use a disposable, migrated qa_sections_roundtrip database on compose host db. Set both DATABASE_URL and TEST_DATABASE_URL to that database inside the test process. Keep external sending disabled. Preserve the demo database. The fixtures below may create, update and delete synthetic rows.

For the table above run `pnpm --dir apps/api exec vitest run` with each listed stem prefixed by `tests/integration/` as a separate argument. For a prefix ending in an asterisk, remove the asterisk and use the bare prefix. Use the repository single-fork configuration.

For individual investigations copy one adjacent NAME.test.ts.txt to apps/api/tests/integration/qa-NAME.test.ts in the disposable checkout, run `pnpm --dir apps/api exec vitest run qa-NAME`, capture CHECK lines and remove only that temporary copy. Some probes log observed results without asserting every expectation. Compare fresh database reads to the linked report. Use [deferred stay](deferred-stay.test.ts.txt) for zero advance. [Initial settlement](settlement.test.ts.txt) created a paid stay and had a cleanup race. Keep its result separate.

## Still open

The index mixes full workflows, partial checks and read-only screens. Retest every reported failure after implementation. Complete write and retry coverage for read-only admin and tenant controls on dedicated fixtures. The [legacy dashboard link](PU-04.md) redirects to workspace login. Guest self-service needs a supported customer entry point. Verify AI output, provider sandbox payments and callbacks, actual invitation and message delivery with approved test recipients, real phones, representative concurrent traffic, external backup retrieval and deployment rollback separately. No live provider, production or offsite sign-off is implied.
