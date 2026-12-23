# Dashboard, Super Admin and release

Follow [execution rules](README.md). Compare [full project](../2026-09-08-full-project-qa.md), [Overview](../2026-09-09-dashboard-overview-deep-qa.md), [Sidebar](../2026-09-09-dashboard-sidebar-comprehensive-qa.md), [Admin](../2026-09-29-super-admin-release-readiness.md) and [release candidate](../2026-09-30-full-release-candidate-qa.md). Treat September findings as historical.

## P0 | Identity and data safety

- RC-C01/C02, RC-M01–03. Verify apps/api/src/scripts/seed-admin.ts, routes/admin.ts and routes/billing.ts with super-admin-seed, billing-owner-only, admin-mfa, admin-sessions, admin-reauth and admin-audit-trail. A clean production-mode fixture with missing setup must refuse unsafe initialization. Test revoked sessions, expired reauthentication and billing restricted to Owner. Preserve passing guards.
- In apps/web/src/app/admin/(panel) derive visible actions and displayed identity from current permissions. Exercise Super Admin, Support, Finance and Viewer fixtures. Require denied actions to leave state unchanged. Ensure each privileged mutation records actor, scope, result and time. Test audit storage failure with a fake sink. Use an atomic write or durable outbox where missing.
- RC-M05/07/08 and Admin M-05. Review apps/api/src/app.ts, admin configuration, web Next configuration and theme rendering. Require missing critical configuration to fail safely. Check redacted responses, encrypted credential storage, maintained HTML sanitization and response headers compatible with legitimate embeds. Use synthetic values only. For legacy credential changes stage compatible reads, verified backfill and key recovery before cutover. Retain old keys securely for rollback.

## P1 | Daily workflow and mobile

In apps/web/src/components/dashboard/sidebar.tsx, MobileMoreSheet.tsx and apps/web/src/app/(dashboard)/layout.tsx share role, plan, module and AI availability. Match desktop, mobile, direct URL and API behavior. Give denied pages a clear explanation. Test every navigation group with enabled and disabled fixtures. Check translated labels, keyboard order, focus return and named controls.

Reconcile Overview, Analytics, Invoices, Expenses and Daily Reports with the same resort date, currency and property. Verify empty states, occupancy axis, New Invoice navigation, expense reload and disabled email in apps/api/src/routes/reports.ts. Cover Admin mobile tables and dialogs at 390px, zoom and keyboard. Require reachable actions and readable labels.

## Release evidence

RC-M04/06/09–11 and full project follow-up. Check image optimization in the built web image, dependency findings against the installed lockfile, public metadata and sitemap, landing assertions and mobile slug timing. Prefer rendered state waits. Run both browser projects without retries. Include authentication, public booking, dashboard and admin accessibility checks. Compare production-style timings to the same seeded baseline.

Restore a synthetic backup into a separate disposable database. Compare counts, financial totals and sample documents. Record elapsed time and request operational evidence for off-host recovery, routing, real provider delivery and monitoring. Keep these external checks pending until evidence exists. Revert UI changes independently. Never weaken authorization or discard audit records to get a green build.
