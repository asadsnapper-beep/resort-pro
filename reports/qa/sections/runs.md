# Run evidence · 19 Dec 2026

Hetzner /opt/dev/resortpro-qa · agent/part-by-part-qa · fake data only. No product changes. Container ports 3000 and 4000 map to Tailscale 31010 and 31011. QA app, DB and Redis stayed up. Host count 32 at both samples. CPU contention and HTTP 429 affected some overlapping probes. Corrected tab labels, retried affected samples and retained the failed suite counts below.

| Run | Observed |
|---|---|
| Web Vitest | 519 passed across 46 files |
| API Vitest, fresh database qa_parts_1912 | 1,363 passed, 5 failed across 112 files |
| API focused rerun | 55 passed, 3 failed. Combined bill 19/19 and CRM preview 9/9 recovered after 5s timeouts. Website section validation 25/25 on fresh schema. Checkout currency/status 2/5. |
| Playwright, one worker, Chromium and Mobile Safari project | 115 passed, 3 failed, 8 dependent cases did not run, 2 narrow preview cases skipped by design |
| Browser passes by file | auth 9, CRM 12, dashboard 6, landing 12, roles 38, room accessibility 28, room sizing 8, website preview 2 |
| Follow-ups | [Slug](PU-08.md) 2/3 passed on repeat. [Builder](MK-04.md) blocked by theme ownership in the demo. Mocked owned themes checked separately. |
| Environment | Prisma migrate deploy succeeded on both QA databases. Design system ratchet passed. [Earlier build](../2026-12-15-remote-environment-baseline-qa.md) only. |

The earlier Luxe failure is fixture-dependent. The demo catalogue has paid entries absent from a new migrated database. Do not merge these outcomes. [Checkout details](../2026-12-19-booking-checkout-qa.md). Do not add reruns to suite totals.

## Reproduce inside the isolated QA app

Use pnpm --dir apps/web exec vitest run, pnpm --dir apps/api exec vitest run and pnpm --dir apps/web exec playwright test --workers=1 --retries=0 --reporter=list. Use a fresh QA database for API suites, separate from the seeded browser app. Run separately to reduce CPU contention. Use a single local worker with email and real providers disabled.

For the extra cases set DATABASE_URL and TEST_DATABASE_URL to the same isolated QA PostgreSQL database qa_sections_roundtrip using the sandbox credentials. Run Prisma migrate deploy from packages/database. Copy one fixture at a time as apps/api/tests/integration/qa-parts-roundtrip.test.ts in a disposable checkout. Run pnpm --dir apps/api exec vitest run qa-parts-roundtrip. Preserve unrelated tests. Fixtures remove their own tenant. No delivery or real purchase is required.

- [Round trips](roundtrip.test.ts.txt) passed 20 distinct create/list checks.
- [Workflows](workflows.test.ts.txt) added five distinct create/list checks. Contact clearing failed. Read probes are logged separately, including chat 500.
- [Operations](operations.test.ts.txt) added three create/list checks and verified attendance by staff ID and date. Calendar sync mocked.
- [Shares and website](shares-site.test.ts.txt) reproduced month leakage and headline loss. Expected failures remain open.

These are small fixture probes. Readback by ID is weaker than field equality. Convert logged observations to named assertions before CI. No customer sign-off on real providers, live migrations, rollback or large-scale performance.

## API file results · first run

```text
 ✓ tests/integration/stay-time-policy.test.ts (48 tests) 18781ms
 ✓ tests/integration/restaurant-room-billing.test.ts (37 tests) 9604ms
 ✓ tests/integration/room-state-blockers.test.ts (31 tests) 13434ms
 ✓ tests/integration/custom-domain-routes.test.ts (43 tests) 14211ms
 ✓ tests/integration/checkout-finalisation.test.ts (16 tests) 2215ms
 ✓ tests/integration/room-lifecycle-journey.test.ts (20 tests) 2079ms
 ✓ tests/integration/resort-group-approval.test.ts (24 tests) 4147ms
 ✓ tests/integration/room-status-occupied-guard.test.ts (22 tests) 23374ms
 ✓ tests/integration/resort-group-access.test.ts (19 tests) 7497ms
 ✓ tests/integration/billing-service.test.ts (21 tests) 1875ms
 ✓ tests/integration/checkout-invoice-race.test.ts (6 tests) 7620ms
 ✓ tests/integration/room-detail-overstay.test.ts (14 tests) 10303ms
 ✓ tests/integration/resort-group-overview.test.ts (17 tests) 2701ms
 ✓ tests/integration/resort-group-link.test.ts (21 tests) 4076ms
 ❯ tests/integration/resort-group-combined-bill.test.ts (19 tests | 1 failed) 21594ms
 ✓ tests/integration/roles.test.ts (26 tests) 10102ms
 ✓ tests/integration/staff-plan-limit-race.test.ts (14 tests) 177888ms
 ✓ tests/integration/room-availability-saleability.test.ts (14 tests) 2428ms
 ✓ tests/integration/guest-notifications.test.ts (22 tests) 1359ms
 ✓ tests/integration/resort-group-discount.test.ts (14 tests) 14026ms
 ✓ tests/integration/room-property-assignment.test.ts (18 tests) 10999ms
 ✓ tests/unit/cloudflare-saas.test.ts (33 tests) 12ms
 ✓ tests/integration/resort-group-switch.test.ts (14 tests) 3381ms
 ✓ tests/integration/theme-preview-access.test.ts (18 tests) 1226ms
 ❯ tests/integration/crm-automation-preview.test.ts (9 tests | 1 failed) 12400ms
 ✓ tests/unit/https-probe.test.ts (27 tests) 74ms
 ✓ tests/integration/room-media-limits.test.ts (16 tests) 7353ms
 ✓ tests/integration/payment-credentials-at-rest.test.ts (11 tests) 1308ms
 ✓ tests/integration/global-search.test.ts (16 tests) 3093ms
 ✓ tests/integration/stay-date-contract.test.ts (18 tests) 1370ms
 ✓ tests/integration/website-section-validation.test.ts (25 tests) 1482ms
 ✓ tests/integration/no-false-success.test.ts (9 tests) 1383ms
 ✓ tests/integration/property-plan-limit-race.test.ts (9 tests) 1469ms
 ✓ tests/integration/room-plan-limit-race.test.ts (8 tests) 1428ms
 ✓ tests/integration/tenant-isolation.test.ts (13 tests) 2190ms
 ✓ tests/integration/property-room-count-soft-delete.test.ts (7 tests) 1140ms
 ✓ tests/integration/admin-mfa.test.ts (19 tests) 8720ms
 ✓ tests/integration/walkin-returning-guest.test.ts (13 tests) 1332ms
 ✓ tests/unit/messaging.test.ts (15 tests) 38ms
 ✓ tests/integration/report-period-endpoint.test.ts (14 tests) 1455ms
 ✓ tests/integration/resort-group-from-inside.test.ts (10 tests) 2463ms
 ✓ tests/unit/env-preflight.test.ts (31 tests) 4ms
 ✓ tests/integration/resort-group-new-resort.test.ts (10 tests) 2570ms
 ✓ tests/integration/admin-sessions.test.ts (10 tests) 2272ms
 ✓ tests/integration/auth-tenant-currency.test.ts (5 tests) 6846ms
 ✓ tests/integration/admin-reauth.test.ts (9 tests) 3050ms
 ✓ tests/unit/report-period.test.ts (20 tests) 9ms
 ✓ tests/integration/trial-email-false-success.test.ts (9 tests) 405ms
 ✓ tests/integration/room-duplicate-race.test.ts (7 tests) 3262ms
 ✓ tests/integration/messaging-quota.test.ts (13 tests) 552ms
 ✓ tests/integration/crm-campaign-outcome.test.ts (6 tests) 4020ms
 ✓ tests/integration/booking-lifecycle.test.ts (9 tests) 4611ms
 ✓ tests/integration/crm-template-defaults.test.ts (7 tests) 1709ms
 ✓ tests/integration/platform-secrets-at-rest.test.ts (7 tests) 217ms
 ✓ tests/unit/backup-offsite.test.ts (13 tests) 22063ms
 ✓ tests/integration/crm-booking-triggers.test.ts (7 tests) 13806ms
 ✓ tests/integration/room-capabilities.test.ts (14 tests) 8061ms
 ✓ tests/integration/website-theme-kind.test.ts (7 tests) 7415ms
 ✓ tests/integration/daily-report-money.test.ts (5 tests) 1354ms
 ✓ tests/integration/stripe-webhook.test.ts (5 tests) 1144ms
 ✓ tests/unit/secret-box.test.ts (20 tests) 7ms
 ✓ tests/integration/inventory-concurrency.test.ts (5 tests) 3582ms
 ✓ tests/integration/trial-email-backlog.test.ts (5 tests) 854ms
 ✓ tests/integration/admin-audit-trail.test.ts (4 tests) 464ms
 ✓ tests/integration/resort-group-read.test.ts (8 tests) 1209ms
 ✓ tests/integration/crm-scheduled-campaigns.test.ts (8 tests) 479ms
 ✓ tests/integration/billing-owner-only.test.ts (22 tests) 1557ms
 ✓ tests/integration/tenant-settings-location.test.ts (7 tests) 1009ms
 ✓ tests/integration/crm-honest-responses.test.ts (9 tests) 1338ms
 ✓ tests/integration/crm-date-triggers.test.ts (6 tests) 531ms
 ✓ tests/integration/admin-login-alerts.test.ts (7 tests) 1781ms
 ✓ tests/integration/crm-unsubscribe-link.test.ts (12 tests) 332ms
 ❯ tests/integration/checkout-payment-currency-status.test.ts (5 tests | 3 failed) 846ms
 ✓ tests/integration/crm-relation-scoping.test.ts (9 tests) 290ms
 ✓ tests/integration/search-phase-d.test.ts (10 tests) 1053ms
 ✓ tests/integration/tenant-secrets-in-responses.test.ts (6 tests) 1098ms
 ✓ tests/integration/tenant-flags-match-entitlement.test.ts (4 tests) 989ms
 ✓ tests/integration/tenant-slug-immutable.test.ts (7 tests) 985ms
 ✓ tests/integration/tenant-find-unique-select.test.ts (9 tests) 203ms
 ✓ tests/integration/resort-group-admin.test.ts (6 tests) 1103ms
 ✓ tests/unit/totp.test.ts (25 tests) 3ms
 ✓ tests/integration/guest-document-erasure.test.ts (6 tests) 467ms
 ✓ tests/integration/front-desk-day-is-the-resorts.test.ts (4 tests) 1070ms
 ✓ tests/integration/private-uploads.test.ts (9 tests) 87ms
 ✓ tests/integration/race-condition.test.ts (3 tests) 1090ms
 ✓ tests/unit/storage-key.test.ts (11 tests) 42ms
 ✓ tests/integration/auth.test.ts (5 tests) 1560ms
 ✓ tests/integration/property-scope-rooms.test.ts (6 tests) 1081ms
 ✓ tests/integration/crm-consent-audience.test.ts (5 tests) 235ms
 ✓ tests/integration/guest-document-url.test.ts (1 test) 1008ms
 ✓ tests/integration/public-site-rate-limit.test.ts (5 tests) 267ms
 ✓ tests/integration/super-admin-seed.test.ts (8 tests) 757ms
 ✓ tests/unit/cors-wiring.test.ts (5 tests) 4ms
 ✓ tests/integration/trial-email-dedupe.test.ts (4 tests) 191ms
 ✓ tests/unit/tenant-month.test.ts (7 tests) 5ms
 ✓ tests/integration/trial-email-firstrun.test.ts (4 tests) 416ms
 ✓ tests/unit/safe-url.test.ts (26 tests) 7ms
 ✓ tests/integration/refresh-token-nonce.test.ts (3 tests) 1973ms
 ✓ tests/integration/notification-switches.test.ts (7 tests) 1277ms
 ✓ tests/integration/plan-flag-sync.test.ts (4 tests) 1375ms
 ✓ tests/unit/delivery.test.ts (6 tests) 1ms
 ✓ tests/unit/guest-notification-text.test.ts (9 tests) 1ms
 ✓ tests/unit/cors-policy.test.ts (18 tests) 2ms
 ✓ tests/unit/secret-fields.test.ts (5 tests) 2ms
 ✓ tests/unit/rate-limit-max.test.ts (10 tests) 1ms
 ✓ tests/unit/search-terms.test.ts (7 tests) 1ms
 ✓ tests/unit/safe-timezone.test.ts (5 tests) 1ms
 ✓ tests/unit/billing-period.test.ts (4 tests) 1ms
 ✓ tests/unit/property-scope.test.ts (5 tests) 1ms
 ✓ tests/unit/response.test.ts (7 tests) 1ms
 ✓ tests/unit/booking.test.ts (6 tests) 1ms
 ✓ tests/unit/housekeeping-scope.test.ts (5 tests) 1ms
```

## Web file results

```text
 ✓ tests/unit/crm-contact-detail.test.tsx (19 tests) 1148ms
 ✓ tests/unit/theme-capabilities.test.ts (33 tests) 25ms
 ✓ tests/unit/connected-resorts-tab.test.tsx (18 tests) 946ms
 ✓ tests/unit/website-builder-failure-ux.test.tsx (20 tests) 3538ms
 ✓ tests/unit/preview-page-theme.test.tsx (18 tests) 22ms
 ✓ tests/unit/preview-theme.test.ts (20 tests) 10ms
 ✓ tests/unit/domain-status.test.ts (28 tests) 9ms
 ✓ tests/unit/room-status-actions-by-blocker.test.tsx (13 tests) 378ms
 ✓ tests/unit/room-controls-by-role.test.tsx (15 tests) 619ms
 ✓ tests/unit/crm-template-edit.test.tsx (10 tests) 535ms
 ✓ tests/unit/crm-campaign-audience.test.tsx (10 tests) 411ms
 ✓ tests/unit/crm-action-failures.test.tsx (9 tests) 728ms
 ✓ tests/unit/website-builder-roles.test.tsx (18 tests) 1549ms
 ✓ tests/unit/room-modal-fields.test.tsx (17 tests) 1007ms
 ✓ tests/unit/website-builder-domain-state.test.tsx (15 tests) 1387ms
 ✓ tests/unit/website-builder-a11y.test.tsx (13 tests) 1819ms
 ✓ tests/unit/resort-link-approval.test.tsx (14 tests) 252ms
 ✓ tests/unit/website-builder-config-sections.test.tsx (10 tests) 1172ms
 ✓ tests/unit/preview-page-handshake.test.tsx (13 tests) 59ms
 ✓ tests/unit/crm-tags-tab.test.tsx (13 tests) 430ms
 ✓ src/components/dashboard/ResortSwitcher.test.tsx (7 tests) 288ms
 ✓ tests/unit/resorts-360-page.test.tsx (7 tests) 267ms
 ✓ src/components/dashboard/PropertySwitcher.test.tsx (7 tests) 86ms
 ✓ tests/unit/theme-picker-catalogue.test.tsx (14 tests) 701ms
 ✓ tests/unit/group-bill-panel.test.tsx (8 tests) 296ms
 ✓ tests/unit/settings-domain-remove.test.tsx (6 tests) 948ms
 ✓ tests/unit/crm-automation-preview.test.tsx (6 tests) 319ms
 ✓ tests/unit/add-resort-modal.test.tsx (7 tests) 186ms
 ✓ tests/unit/crm-load-failures.test.tsx (8 tests) 254ms
 ✓ tests/unit/top-nav-theme-toggle-a11y.test.tsx (4 tests) 140ms
 ✓ src/components/ui/modal-shell.test.tsx (10 tests) 148ms
 ✓ tests/unit/preview-page-render.test.tsx (9 tests) 58ms
 ✓ src/components/dashboard/MobileMoreSheet.test.tsx (4 tests) 309ms
 ✓ tests/unit/crm-honest-metrics.test.tsx (5 tests) 221ms
 ✓ tests/unit/label-association.test.ts (4 tests) 3ms
 ✓ src/components/dashboard/RouteGuard.test.tsx (12 tests) 91ms
 ✓ tests/unit/website-capabilities.test.ts (19 tests) 7ms
 ✓ src/components/dashboard/nav-translations.test.ts (6 tests) 5ms
 ✓ tests/unit/site-data.test.ts (8 tests) 6ms
 ✓ tests/unit/modal-dark-mode-surface.test.tsx (4 tests) 102ms
 ✓ tests/unit/image-upload-a11y.test.tsx (6 tests) 152ms
 ✓ src/lib/admin-nav.test.ts (10 tests) 8ms
 ✓ src/lib/resort-day.test.ts (9 tests) 21ms
 ✓ tests/unit/preview-channel.test.ts (6 tests) 4ms
 ✓ src/components/themes/config-renderer/sections/ConfigAbout.test.tsx (4 tests) 53ms
 ✓ src/lib/api.test.ts (3 tests) 5ms
```

[Section index](README.md)
