# ResortPro | Hands-free developer runbook

Start with the [latest implementation batches](remaining-fixes.md) and [verification evidence](../sections/follow-up.md). Use the guides below for detailed changes.

**Release recommendation — hold customer handoff.** Start with guest history, checkout and rewards. These instructions describe proposed fixes. The QA work changed no application behavior.

## Prompt for the implementation agent

> Read AGENTS.md, the remote sandbox rules, this file and each linked ticket. Work through the queue in order. For every finding compare the latest repair log with current code and reproduce the expected customer behavior in an isolated fixture. If already fixed, record the passing evidence and move on. Otherwise add a failing regression, make the smallest coherent fix, re-run the test and verify the saved result from a fresh session. Keep each section's result separate. Continue independent work when a policy decision or external dependency blocks one ticket. Never silently change pricing, permissions, retention or historical balances. Return changed paths, test evidence, unresolved risks and rollback steps. Do not deploy, push, merge, modify production or contact customers.

## Queue

Use the [section register](../sections/README.md) alongside this queue. Each section includes the observed result and a developer handoff. Include BX-03 in T01 and ST-02 in the settings work.

Include [GU-03 Support](support.md) in the P0 queue before customer chat is enabled. [AC-04 My Shares](my-shares.md) needs a demo fixture before verifying the estimate.

| Order | Work package | Completion condition |
|---|---|---|
| 1 | [GU-01 Guest profiles](guests.md) | Historical bookings survive removal and saved edits survive reload. |
| 2 | [RB-06 Checkout and RB-02 Rooms](commerce.md) | Currency and status agree across records. Room transitions remain consistent. |
| 3 | [GU-02 Loyalty](loyalty.md) | Balance reconciles with ledger and a spend produces one real credit. |
| 4 | [Dashboard, Super Admin and release](platform.md) | Run identity and audit checks first. Repeat final release checks after all packages. |
| 5 | [Settings](settings.md) | Produce one result per tab, including unavailable dependencies. |
| 6 | [Website Builder and CRM](marketing.md) | Verify theme entitlement, public rendering, consent and dispatch outcomes separately. |

Cross-check [inventory](../2026-12-15-master-feature-inventory-and-part-test-plan.md) and [archive and repairs](../README.md). The inventory also tracks untested areas. A proposed test is not a finding.

## Working procedure

Use the authorized Hetzner workspace /opt/dev/resortpro-qa on agent/part-by-part-qa. Check branch and working tree first. Avoid overwriting unrelated changes. Use only isolated data and fake providers. Run commands in the QA app container from /app. Use a dedicated disposable test database because integration setup may clear fixtures. Recheck demo readiness before browser runs.

```sh
pnpm --dir apps/api exec vitest run checkout-payment-currency-status checkout-finalisation checkout-invoice-race
pnpm --dir apps/api test
pnpm --dir apps/web test
pnpm --dir apps/api lint
pnpm --dir apps/web lint
node scripts/design-system-ratchet.mjs
node scripts/check-e2e-spec-list.mjs
pnpm --dir apps/api build
pnpm --dir apps/web build
```

Check disk and sandbox limits first. With built QA services healthy and demo fixtures ready, run `pnpm --dir apps/web exec playwright test --workers=1 --retries=0`. Verify the intended specs were discovered. Register new suites in .github/workflows/ci.yml. Use ModalShell and design tokens. Do not increase the design baseline.

For schema work test clean install and upgrade from prior synthetic data. Prefer additive migrations and compatible readers. Verify counts and invariants before enabling writes. Keep destructive backfills outside this workflow. For application-only changes revert the isolated change if regression checks fail. Preserve working guards and report blocked operations.

## Evidence to return per finding

Create a dated verification report under reports/qa. Use a row per ID with build revision, fixture, role, steps, expected result, before/after evidence, persisted state, test names, migration and rollback. Mark verified, reproduced, inconclusive or blocked. Record skipped tests and provider limitations. Link the new report in the index. Never overwrite historical results. A passing probe that asserts broken behavior still leaves the finding open.

[Current rerun evidence](../2026-12-19-regression-runs.md) · [Earlier baseline](../2026-12-15-remote-environment-baseline-qa.md)
