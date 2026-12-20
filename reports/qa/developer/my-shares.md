# AC-04 | Repair demo coverage and verify payouts

Read [the evidence](../2026-12-19-my-shares-qa.md) and [shared rules](README.md).

1. In apps/api/src/scripts/seed-demo.ts inspect the existing demo shareholder user and upsert its tenant-owned profile on fresh seed and existing demo repair. Use synthetic ownership and a traceable fake payout. Run twice and require identical counts. Keep this change limited to demo fixtures. No migration expected.
2. In apps/api/src/routes/shareholders.ts test me and me/payouts with linked and unlinked fixtures. Compare a known fraction of the expected monthly base with displayed estimate and verify paid history separately. Include month boundary, expenses, zero income, currency and rounding. Require no unrelated tenant rows.
3. In apps/web/src/app/(dashboard)/dashboard/my-shares/page.tsx distinguish loading, no profile, failed request and empty history. Start payouts only with a valid profile. Trace the properties request in the shell and skip it for excluded roles. Preserve existing API permissions.
4. Verify desktop and narrow Shareholder after fresh login. Confirm estimate, payout date, method and amount after reload. Remove only uniquely tagged QA fixtures. Roll back demo seed changes independently of production ownership data.
