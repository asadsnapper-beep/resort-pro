# ResortPro — Guest Profiles & Documents Deep QA

**Hetzner follow-up · release blocker.** [Synthetic guest test](sections/guest-history.test.ts.txt) blocked deletion during an active stay (409). After checkout, guest deletion returned 200 and lookup by booking ID found zero remaining rows. Preserve stay history using the [developer queue](developer/remaining-fixes.md). Separate [OCR test](sections/document-flow.test.ts.txt) matched four synthetic fields, retrieved the uploaded file and returned 404 for its old link after deletion.

**Part:** GU-01  
**Date:** 2026-12-16  
**Environment:** isolated Hetzner QA stack at `/opt/dev/resortpro-qa`; dedicated PostgreSQL/Redis; fake demo tenant only  
**Verdict:** **NO-GO for customer handoff**

## Executive result

Guest create, search, detail, edit, document URL protection and document erasure have working foundations. However, the current guest-deletion path can permanently remove completed booking history, Marketer sees a Guests product that its API refuses, a visibly optional ID field can silently block guest creation, and date/identity/reporting rules are not safe enough for a production resort.

| Severity | Count |
|---|---:|
| Critical | 1 |
| Major | 7 |
| Minor | 3 |
| Confirmed passes | 11 |

## What was tested

- Owner create → search → open → edit → delete with real API/database persistence.
- Manager/Receptionist/Marketer authorization and sidebar/API agreement.
- Missing, malformed, future and valid date of birth values.
- Exact and case-only duplicate guest email behavior.
- Completed versus active booking dependencies during guest deletion.
- Guest history length and the meaning of “Stays” and “Total Spend”.
- Pagination and dashboard summary-card calculations.
- Private guest-document URL issuance, tenant ownership checks and file erasure.
- Desktop Chromium and iPhone 14/WebKit modal behavior.
- Modal semantics, labels, accessible names and mobile date input.
- Source-to-API-to-database tracing for every blocker below.

## Automated evidence

| Check | Result |
|---|---|
| Focused maintained + adversarial API tests | **26/26 passed** across 4 files |
| Maintained guest document erasure tests | **6 passed** |
| Maintained private document URL test | **1 passed** |
| Maintained returning/walk-in guest tests | **13 passed** |
| Adversarial guest behavior probes | **6/6 reproduced** the unsafe/current behavior |
| Focused desktop Owner CRUD | **Passed** end to end when a valid ID type was supplied |
| Focused Marketer browser check | **Passed**, reproducing visible page + API 403 mismatch |
| Focused iPhone/WebKit check | **Passed**, reproducing future DOB acceptance and missing dialog semantics |
| Combined browser run | 2 passed, 1 failed, 3 intentionally skipped per project; failure reproduced intermittent edit-form reset |
| API and web TypeScript | Passed in the environment baseline |
| API and web production builds | Passed; web generated 115 routes |

The six adversarial API probes confirmed: Marketer 403, completed-booking cascade deletion, future DOB acceptance, malformed DOB 500, case-only duplicate email acceptance, and a ten-booking history cap behind all-history labels.

## Findings

### GU01-001 — Critical — Deleting a past guest destroys completed business history

The API blocks deletion only when a guest has `PENDING`, `CONFIRMED` or `CHECKED_IN` bookings. Once a stay is checked out, the delete is allowed. The database relation uses cascade deletion, so deleting the guest also deletes the completed booking and dependent historical records.

**Reproduced:** create a guest and checked-out booking, delete the guest, then query the booking: it no longer exists.

**Business impact:** occupancy, revenue, invoices, audits, disputes, tax evidence and repeat-guest history can be changed retrospectively by deleting a profile.

**Required fix:** use soft deletion/anonymisation for ordinary profile removal; preserve immutable booking/financial records; separate a controlled GDPR erasure workflow with audit evidence.

### GU01-002 — Major — Marketer is offered Guests but every guest API call is forbidden

Desktop/mobile navigation includes Guests for `MARKETER`. The page loads and shows “Add Guest”, but `/api/guests` permits only Owner, Manager and Receptionist and returns 403. This is a customer-visible dead product surface.

**Required fix:** decide the product rule, then align sidebar, route guard, page actions and tests. If marketers need CRM contacts but not identity documents, expose a purpose-limited contact view rather than the operational guest record.

### GU01-003 — Major — “Optional” ID Type silently prevents basic guest creation

The form starts with “Select ID type” and visually treats it as optional. React Hook Form sends an empty string, while the Zod schema accepts only an enum value or `undefined`. No ID Type error is rendered. Name and valid email can therefore be filled correctly, but clicking Add Guest sends no request and gives no explanation.

**Browser evidence:** the form remained open for 90 seconds with valid name/email and no POST. Selecting `PASSPORT` immediately allowed the same create flow to return 201.

**Required fix:** preprocess `''` to `undefined` or make the selection required, and render the field-level error.

### GU01-004 — Major — DOB validation accepts the future and malformed input leaks a 500

The UI has no maximum date. `2099-01-01` is accepted on mobile and by the API. An invalid date string reaches `new Date(...)`/Prisma and returns 500 instead of a validation response.

**Required fix:** validate a real ISO calendar date, reject future dates, define a plausible minimum, return 400/422, and mirror constraints in the date input.

### GU01-005 — Major — Case-only duplicate emails create split guest identities

Email lookup and uniqueness are case-sensitive. Two profiles such as `Guest@Example.com` and `guest@example.com` are accepted. Returning-guest history, loyalty and CRM identity can split between records.

**Required fix:** trim and lowercase before storage/search, enforce a database-level tenant-scoped case-insensitive unique key, and provide a safe merge workflow for existing duplicates.

### GU01-006 — Major — History and spend labels claim more than the API returns

Guest detail fetches only the most recent 10 bookings, then labels the count “Stays” and sums those rows as “Total Spend”. Guests with more than ten stays receive understated totals presented as complete facts.

**Required fix:** return server-calculated lifetime aggregates and paginate history, or label the UI explicitly as “Recent 10 stays/spend”.

### GU01-007 — Major — Summary cards mix global and current-page statistics

“Total Guests” comes from the API’s global total. “With Phone” and “Nationalities” are calculated from the current 20-row page. On larger resorts the three adjacent cards therefore describe different populations without disclosure.

**Required fix:** calculate all headline metrics server-side over the same filtered population.

### GU01-008 — Major — Edit form has an intermittent async reset race

The same automated edit to Notes produced both outcomes against the real UI: one run returned the entered value in the PATCH response; the combined run returned `notes: ""` with HTTP 200. This is consistent with the modal reset effect racing user input as guest/detail data changes. The user sees a normal successful save while typed data can be silently reverted.

**Required fix:** initialise/reset only when the modal opens for a new guest ID; do not reset on referential data refresh; add a deterministic regression test that delays detail loading while the user types.

### GU01-009 — Minor — Modal and destructive controls are not accessible enough

- GuestModal is a portal but has no `role="dialog"`, `aria-modal`, focus trap or Escape behavior.
- Visual labels are not programmatically connected to inputs; `getByLabel('First Name')` finds nothing.
- Close and guest-delete icon buttons have no accessible name.

Use the project-required `ModalShell` and give every icon-only control a name.

### GU01-010 — Minor — Sensitive ID values are exposed broadly and without an access audit

Receptionist-level users can read full ID numbers in the list/detail flow, and profile viewing/editing/deleting has no dedicated privacy audit event. Mask list values, reveal only when necessary, restrict document/ID access by purpose, and record access.

### GU01-011 — Minor — Document actions depend on hover-oriented presentation

Document-row actions are visually hover-oriented, which is weak on touch devices. Keep view/delete controls discoverable and keyboard/touch operable without hover.

## Confirmed working behavior

- Owner can create a guest with valid form data and receive 201.
- Search finds the persisted guest by exact email.
- Guest detail and document section open from the real list.
- Notes update can persist and return in PATCH response when the reset race does not occur.
- Guest deletion works for a no-booking QA profile.
- Active bookings block guest deletion with a conflict response.
- Guest routes are tenant-scoped through the authenticated request database.
- Document downloads use private signed URLs rather than public storage URLs.
- Cross-tenant/non-owned document access is refused by maintained coverage.
- Deleting a document purges its stored file; deleting a guest purges owned document files.
- Returning/walk-in guest matching has maintained regression coverage.

## Release decision

**NO-GO for GU-01.** Do not hand this section to customers until GU01-001 is fixed and regression-tested. GU01-002 through GU01-008 should also be closed before the next-week customer handoff because they create dead UI, silent failure, false business totals or unreliable data entry.

## Retest gate

The dedicated retest must prove:

1. deleting/anonymising a guest never deletes completed bookings, invoices, payments or reports;
2. every visible role has a working, intentionally scoped Guests experience;
3. guest creation succeeds without ID data or clearly requires it with an error;
4. invalid/future DOB returns a stable 4xx and never a 500;
5. email identity is case-normalised and database-enforced;
6. lifetime totals remain correct beyond 10 and 20 records;
7. delayed detail loading cannot reset typed edits;
8. dialog, labels, keyboard, mobile and destructive-action accessibility pass.

## Limitations

- No real passport/NID image or physical camera was used; storage/privacy routes and UI entry points were tested with fake data.
- Outbound email was disabled in the isolated environment.
- This report does not test Loyalty (GU-02) or Guest Support (GU-03); each receives its own report.
- Temporary adversarial/spec files were removed after evidence collection and were not added to the product test suite.
