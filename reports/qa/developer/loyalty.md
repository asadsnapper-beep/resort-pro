# GU-02 | Make points reconcile

Read [the evidence](../2026-12-19-loyalty-program-deep-qa.md) and [execution rules](README.md). Implement in this order. Work in apps/api/src/services/loyalty.ts, routes/loyalty.ts, routes/bookings.ts and services/billing.ts. Schema lives in packages/database/prisma/schema.prisma.

## P0 | L01–03 and L05

1. Add loyalty-ledger.test.ts under apps/api/tests/integration. Use separate fresh accounts. Coordinate concurrent transactions with a barrier. Assert twenty credits of ten produce balance and lifetime 200, twenty ledger rows and the correct tier. For two spends of 80 against 100 require one success, one conflict, one debit and 20 left. Reject −500 against 100 without writes.
2. Route awards, checkout, adjustments and spends through a shared transaction-aware service. Lock the tenant account before reading, serialize first enrollment with the existing unique key and retry transaction conflicts safely. Use the transaction client throughout. Include the checkout award claim and ledger write in one transaction or a durable retryable job. Preserve disabled and single-award checks in checkout-finalisation.test.ts.
3. Add an additive migration for operation ID, actor, source, request fingerprint and result reference. Uniquely scope non-null operation IDs per tenant. Reuse the ID on retry. Return the stored outcome on identical requests and conflict on changed input. Scope checkout earn uniqueness to the booking and event. Distinguish intentional manual bonuses. Validate tenant, guest and supplied booking together.
4. Report legacy negatives and ledger differences with known opening balances. Quarantine discrepancies for review. Never zero or rewrite history automatically. Add a nonnegative constraint after reconciliation. On failure disable affected writes and retain ledger and keys.

## P0 | L04

Resolve checkout currency first. Split preview from commit. Require an eligible folio for a monetary redemption. Use its currency, stored conversion rate and minor-unit rounding. Lock in the same order as checkout. Write a uniquely linked discount adjustment, points debit and audit together. Verify bill() includes the adjustment exactly once after repricing. Reject closed, mismatched or overcredited bills. Use linked compensating entries for reversals.

Test a 1,000 tax-free stay with 100 points at 100 per unit. Preview leaves records unchanged. Commit yields 999 on bill, invoice and receipt. Retry leaves one credit. Inject an invoice failure and verify complete rollback. Test simultaneous checkout. Hide monetary redemption until this passes.

## P1 | L06–14

- In routes/loyalty.ts and apps/web/src/components/dashboard/sidebar.tsx align role and feature checks with the approved matrix. Proposed defaults reserve rates and adjustments for Owner/Manager and keep Marketer out of operational accounts. Confirm before changing permissions. Distinguish inactive auto-earn from disabled access.
- Validate merged PATCH state with Bronze fixed at zero and strictly increasing integer thresholds. Require finite positive rates and trimmed reasons. Test each boundary at ±1 and exact. Version policy changes and explicitly decide existing tier recalculation before backfill.
- In apps/web/src/app/(dashboard)/dashboard/loyalty/page.tsx and apps/web/src/lib/api.ts add tenant guest lookup and enrollment, member and history paging, stable tie-breakers and real counts. Validate tier and bounded page size with 400 errors. Return guest ID on leaderboard. Apply identical filters to totals and groups. Invalidate list, member and leaderboard after changes.
- Use tenant currency throughout, reject fractional point changes before submission, expose named keyboard controls, and distinguish loading, denied, failed and empty states. Correct apps/web/src/app/docs/loyalty/page.tsx to match verified features.
- Add apps/web/tests/e2e/loyalty.spec.ts. Enroll twice, expect one account. Reload after each action. Compare ledger, drawer, table and leaderboard. Test 51 members, 60 entries, one filtered Gold member, zero matches and permission denial on desktop and narrow WebKit. Roll back UI independently while keeping server guards.
