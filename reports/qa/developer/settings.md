# Settings | Independent acceptance checks

Use the [original audit](../2026-09-09-settings-deep-qa.md), [repair ledger](../README.md) and [shared rules](README.md). Start in apps/web/src/app/(dashboard)/dashboard/settings/page.tsx and apps/api/src/routes/tenants.ts. Test one tab per fixture. Save, reload in a new session, compare fresh GET and stored fields, then check the consuming feature. Repeat with a denied role and assert no write.

| Tab | Action and acceptance |
|---|---|
| ST-01 General | C-01/02. Keep slug immutable on both ends. Change name and verify city and country survive. Run tenant-slug-immutable and tenant-settings-location. |
| ST-02 Contact | PATCH only changed contact fields. Verify public contact after reload. Preserve unrelated location and explicitly cleared values. |
| ST-03 Operations | Change local time and arrival rules. Verify Front Desk boundaries across midnight and unchanged address. |
| ST-04 Modules | M-06. Align flag reads and route entitlement. Check Owner toggle, restricted Manager, mobile menu and direct page after reload. |
| ST-05 Email | M-02. Use a fake transport for accepted, disabled and rejected sends. Distinguish queued from delivered in Settings and daily reports. |
| ST-06 SMS and WhatsApp | C-03/M-01. In services/messaging.ts check each trigger independently in all four combinations. Require matching provider selection, quota and failure feedback. |
| ST-07 Payment | M-03/04. Inspect routes/payments.ts and credential storage. Test dummy credentials, missing key, cancel, save and fresh live-mode read with provider mocked. Never switch a real gateway. |
| ST-08 Embed | C-04. Run apps/web/scripts/bundle-embed.mjs through web build. Fetch embed.js and resortpro-wp-plugin.zip, inspect package and render a synthetic resort in a test host. |
| ST-09 Discovery | C-05. Change visibility and coordinates. Confirm public inclusion and removal. Allowlist response fields and run tenant-secrets-in-responses. |
| ST-10 Domain | M-05. Follow [Builder domain gate](marketing.md). Verify failure and removal. Preserve the working fallback URL. |
| ST-11 Privacy | M-07. Separate guest erasure, export and tenant closure. Show current request and cancellation status after reload. Use [guest retention rules](guests.md). |
| ST-12 Enterprise | Compare entitled and non-entitled fixtures. Verify configured options actually affect their consumer. Flag any missing implementation separately. |
| ST-13 Connections | Follow [multi-resort walkthrough](../../../plan/fixes/verify-multi-resort-staging.md) with two fake resorts. Confirm approval, switch, history, revocation and group price. |

ST-12/13 are inventory checks awaiting dedicated QA. For every tab verify labels, keyboard focus, pending state and mobile save. Prioritize data loss, credentials and false success as P0. Keep fixes within existing fields where possible. For new storage use additive migrations and compatible readers. Restore previous nonsecret settings on rollback and keep provider dispatch disabled on uncertain state.
