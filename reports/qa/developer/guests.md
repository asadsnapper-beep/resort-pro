# GU-01 | Guest profiles and documents

Read [GU-01](../2026-12-16-guest-profiles-documents-deep-qa.md) and [execution rules](README.md). API paths below start at apps/api/src. UI paths start at apps/web/src.

## P0 | GU01-001

In routes/guests.ts guard deletion before purging files. First return 409 for any linked booking or loyalty history. Serialize against new bookings. Review every Guest relation in packages/database/prisma/schema.prisma. Add database protection against ordinary cascades after testing tenant teardown separately. Keep a controlled erasure path distinct.

If archival is required, add nullable archivedAt and actor metadata. Exclude archived guests from operational lookup and contact campaigns. Preserve historical joins. Queue file cleanup only after a successful authorized erasure and retry failures. Never log raw ID values.

Test active, cancelled, checked-out, loyalty-only and empty profiles. Compare booking IDs, payments, invoice totals, points and file references before and after refusal. Race a booking against removal. Require no orphan or missing history. Roll back by keeping destructive actions disabled and preserving archived rows.

## P1 | Profile integrity

- GU01-003/004 — In components/guests/GuestModal.tsx normalize blank ID type to omitted on create. Define explicit clearing on edit. Render field errors. Reject impossible and future resort-local dates in UI and API. Test name/email only, leap day, tomorrow, invalid input and clearing DOB. Expect 201 or field-specific 4xx.
- GU01-005 — Share tenant email normalization across guests, routes/bookings.ts and utils/guest-lookup.ts. Inventory collisions before a tenant-scoped unique migration. Keep conflicting records for manual review. Test case, whitespace, simultaneous submissions, placeholder emails and separate tenants. Expect one identity per normalized address within a tenant under the chosen policy.
- GU01-006/007 — Return paged history and separate lifetime metrics. Define stays from completed visits and spend from settled amounts less refunds by currency. Apply the same search scope to all list cards. Test 11 stays and 21 profiles across two pages. Compare against independent sums.
- GU01-008 — In app/(dashboard)/dashboard/guests/page.tsx and GuestModal.tsx capture input, outgoing PATCH, response and fresh GET using synthetic text. Delay detail loading. A reset race is a hypothesis. Initialize only on open or identity change if confirmed. Preserve dirty fields. Require ten fast and ten delayed saves with identical text after reload.

## P1 | GU01-002 and GU01-009–011

Keep Marketer out of operational Guests unless a scoped permission is approved. Align components/dashboard/sidebar.tsx, MobileMoreSheet.tsx and direct navigation. In GuestDetailSheet.tsx and GuestDocumentList.tsx mask sensitive identifiers by default, record authorized reveals, expose touch controls, name Delete and Close, and test focus and Escape with ModalShell. Verify a synthetic document through upload, signed view and erasure. Re-run guest-document-erasure, guest-document-url and walkin-returning-guest. Keep privacy controls active during rollback.
