# Website Builder and CRM

Follow [shared rules](README.md). API paths start at apps/api/src. Dashboard pages live under apps/web/src/app/(dashboard)/dashboard.

## Website Builder

Read [audit](../2026-10-28-website-builder-deep-functional-qa.md) and the [latest progress section](../website-builder-remediation-progress.md#open-in-the-order-they-are-worth-doing). The progress header and conclusion disagree. Verify individual outcomes.

1. **P0 theme contract.** Inspect routes/website.ts, routes/themePurchases.ts and apps/api/tests/integration/website-section-validation.test.ts. Luxe returned 403 THEME_NOT_PURCHASED against expected 200. Check catalog and tenant entitlement. Separate free selection, paid without purchase, purchased and unknown fixtures. Assert denied saves leave stored template unchanged. Keep paid access enforcement. No migration expected.
2. **P1 WB-001–006/009/011.** Reuse apps/web/src/components/themes/capabilities.ts, lib/preview-channel.ts, website/page.tsx and (public)/[slug]/PreviewPage.tsx under the app tree. Compare supported sections, hidden order, title, gallery, reviews and metadata across editor, reloaded preview and public site. Include cold iframe, all four built-ins, config and template themes. For missing Tier 2 live updates share the approved rendering path, isolate unsaved state and verify cancel leaves public HTML unchanged. Retain origin checks.
3. **WB-007/008.** Compare effective feature flags and permitted actions per role. Keep DNS, verified ownership and working HTTPS separate. Require evidence of actual routing, valid certificate and correct tenant content before “live”. Infrastructure work needs separate authorization. Keep the platform URL available.
4. **WB-010/012.** Exercise synthetic inquiry and booking through receipt, validation, duplicate click and provider failure. Verify unsaved work survives fetch errors, deletion requires confirmation and named controls work with keyboard. Run website-builder.spec.ts and website-section-validation. Roll back renderer separately from saved content. Treat draft versions, publish history and rollback as new scope requiring an additive revision model.

## CRM and Email

Compare [CRM audit](../2026-10-07-crm-deep-functional-qa.md), [first repairs](../2026-10-08-crm-remediation-verification.md) and [later fixes](../README.md). Use routes/crm.ts, services/campaign-sender.ts, worker.ts and crm/page.tsx.

- **P0 CRM-004/005/008/009/011/013.** Recheck consent at dispatch, use a shared eligible audience for preview and send, and deduplicate scheduled and birthday jobs. Simulate worker restart, opt-out after scheduling, partial failure, provider timeout and duplicate callbacks. Record provider event IDs uniquely if missing, reconcile per-recipient events and label unavailable metrics. Require no duplicate delivery, no sends to opted-out contacts and honest zero/failed/partial states. Preserve signed unsubscribe and nonmutating confirmation GET.
- **P1 CRM-001–003/006/007/010/012/014–017.** Replay template CRUD, tags, contact pagination, segments, preview, test-send, enrollment, anniversary, booking confirmation and check-in. Verify tenant-owned parent lookups, visible errors and affected-row checks. Missing records must never report success. Re-run crm-* integration suites and crm.spec.ts. Verify a sequence retry delivers each eligible step once.
- Preserve the existing campaign status migration. Check migration history in disposable clean and upgraded databases. Add only missing event or retry constraints after reviewing duplicate rows. Pause dispatch during rollback, preserve consent and delivery records, and reconcile unknown provider outcomes before retry.
