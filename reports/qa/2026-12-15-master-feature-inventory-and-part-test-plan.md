# ResortPro — Master Feature Inventory & Part-by-Part QA Plan

**Created:** 2026-12-15  
**Purpose:** one source of truth for what ResortPro contains, what has been tested, and which independent report owns each result.  
**Rule:** no new “everything mixed together” report. Every customer-facing screen, Settings tab, admin control area, and cross-cutting business workflow receives a separately named result.

## Status legend

For the latest individual checks, see the [19 December results by inventory ID](sections/README.md). The tables below retain the original deep-test backlog. An initial check does not close a deep-test item.

| Status | Meaning |
|---|---|
| Completed | Dedicated deep report exists |
| In progress | Dedicated test is currently running |
| Retest required | Older/composite evidence exists, but this item needs its own current report |
| Not started | Inventory confirmed; dedicated test has not started |

## Standard applied to every part

Every dedicated report must cover, where applicable:

1. Owner/Super Admin happy path.
2. Manager, Receptionist, Marketer, Staff, Chef, Shareholder and Guest role behavior.
3. UI control → API request → database persistence; controls that only look functional are failures.
4. Create, read, update, delete, search, filter, pagination and empty/error/loading states.
5. Negative, boundary, malformed and duplicate input.
6. Concurrent requests, retries, double-click and idempotency.
7. Cross-tenant isolation and direct API authorization.
8. Dependencies with bookings, rooms, billing, CRM, housekeeping, maintenance and reports.
9. Desktop, narrow mobile, keyboard and accessibility behavior.
10. Security/privacy, audit trail, notifications and data-retention behavior.
11. Typecheck/build and focused regression evidence.
12. Release verdict: GO, CONDITIONAL GO or NO-GO, with numbered blockers.

## A. Sidebar navigation inventory — 39 features

### A1. Overview

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| OV-01 | Dashboard | All authenticated roles; daily | `dashboard-home-deep-qa.md` | Retest required |
| OV-02 | All Resorts | Owner; connected multi-resort account | `all-resorts-deep-qa.md` | Not started |
| OV-03 | Analytics | Owner, Manager, Shareholder, Marketer | `analytics-deep-qa.md` | Retest required |
| OV-04 | Invoices | Owner, Manager, Receptionist | `invoices-deep-qa.md` | Retest required |
| OV-05 | Expenses | Owner, Manager | `expenses-deep-qa.md` | Retest required |
| OV-06 | Daily Reports | Owner, Manager | `daily-reports-deep-qa.md` | Retest required |

### A2. Rooms & Bookings

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| RB-01 | Properties | Owner, Manager | `properties-deep-qa.md` | Not started |
| RB-02 | Rooms & Villas | Owner, Manager, Receptionist; daily | [2026-10-28-room-management-deep-qa.md](./2026-10-28-room-management-deep-qa.md) | Completed; blockers open |
| RB-03 | Rate Plans | Owner, Manager, Marketer; feature flag | `rate-plans-deep-qa.md` | Not started |
| RB-04 | Packages | Owner, Manager, Receptionist, Marketer; feature flag | `packages-deep-qa.md` | Not started |
| RB-05 | Front Desk | Owner, Manager, Receptionist; daily | `front-desk-deep-qa.md` | Not started |
| RB-06 | Bookings | Owner, Manager, Receptionist, daily | [Checkout findings](./2026-12-19-booking-checkout-qa.md) | Partial, NO-GO. Full booking retest required |
| RB-07 | Booking Calendar | Owner, Manager, Receptionist; daily | `booking-calendar-deep-qa.md` | Not started |
| RB-08 | Group Bookings | Owner, Manager, Receptionist; feature flag | `group-bookings-deep-qa.md` | Not started |
| RB-09 | Channel Sync | Owner, Manager, Developer; feature flag | `channel-sync-deep-qa.md` | Not started |
| RB-10 | Venues & Events | Owner, Manager; feature flag | `venues-events-deep-qa.md` | Not started |
| RB-11 | Corporate Accounts | Owner, Manager; feature flag | `corporate-accounts-deep-qa.md` | Not started |
| RB-12 | Vehicle Rental | Owner, Manager, Receptionist; feature flag | `vehicle-rental-deep-qa.md` | Not started |

### A3. Guests

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| GU-01 | Guest Profiles & Documents | Owner, Manager, Receptionist, Marketer shown in nav | [2026-12-16-guest-profiles-documents-deep-qa.md](./2026-12-16-guest-profiles-documents-deep-qa.md) | Completed; NO-GO blockers open |
| GU-02 | Loyalty Program | Owner, Manager, Receptionist, Marketer shown | [Loyalty findings](./2026-12-19-loyalty-program-deep-qa.md) | NO-GO, remaining checks in report |
| GU-03 | Guest Support/Tickets | Owner, Manager, Receptionist | [Support QA](2026-12-19-guest-support-qa.md) · [Fix](developer/support.md) | NO-GO, provider tests pending |

### A4. Operations

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| OP-01 | Staff | Owner, Manager | `staff-management-deep-qa.md` | Not started |
| OP-02 | Housekeeping | Owner, Manager, Receptionist, Staff; feature flag | `housekeeping-deep-qa.md` | Not started |
| OP-03 | Maintenance | Owner, Manager; feature flag | `maintenance-deep-qa.md` | Not started |
| OP-04 | Assets | Owner, Manager | `asset-register-deep-qa.md` | Not started |

### A5. Restaurant

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| FB-01 | Restaurant/Menu | Owner, Manager; feature flag | `restaurant-menu-deep-qa.md` | Not started |
| FB-02 | F&B Orders | Owner, Manager, Receptionist, Chef; feature flag | `food-orders-deep-qa.md` | Not started |
| FB-03 | Restaurant Tables | Owner, Manager; feature flag | `restaurant-tables-deep-qa.md` | Not started |
| FB-04 | Inventory | Owner, Manager; feature flag | `inventory-deep-qa.md` | Not started |

### A6. Marketing

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| MK-01 | Offers | Owner, Manager, Marketer; feature flag | `offers-deep-qa.md` | Not started |
| MK-02 | CRM & Email | Owner, Manager, Marketer; feature flag | [2026-10-07-crm-deep-functional-qa.md](./2026-10-07-crm-deep-functional-qa.md) and [2026-10-08-crm-remediation-verification.md](./2026-10-08-crm-remediation-verification.md) | Completed; remaining gaps open |
| MK-03 | SMS Marketing | Owner, Manager, Marketer; feature flag | `sms-marketing-deep-qa.md` | Not started |
| MK-04 | Website Builder | Owner, Manager, Marketer, Developer | [2026-10-28-website-builder-deep-functional-qa.md](./2026-10-28-website-builder-deep-functional-qa.md) | Completed; blockers open |
| MK-05 | AI Content | Owner, Manager; AI entitlement | `ai-content-deep-qa.md` | Not started |

### A7. Account and shareholder areas

| ID | Feature | Access/condition | Dedicated report | Status |
|---|---|---|---|---|
| AC-01 | Billing/Subscription | Owner | `tenant-billing-deep-qa.md` | Not started |
| AC-02 | Referrals | Owner | `referrals-deep-qa.md` | Not started |
| AC-03 | Shareholders | Owner | `shareholders-deep-qa.md` | Not started |
| AC-04 | My Shares | Shareholder | [My Shares QA](2026-12-19-my-shares-qa.md) · [Fix](developer/my-shares.md) | Partial, linked fixture required |
| AC-05 | Settings landing/navigation | Owner, Manager, Developer | `settings-navigation-rbac-qa.md` | Retest required |

## B. Settings inventory — 13 independent reports

The former combined Settings audit remains historical evidence only. Each tab now has its own result.

| ID | Group | Settings tab | Dedicated report | Status |
|---|---|---|---|---|
| ST-01 | Resort | General | `settings-general-deep-qa.md` | Retest required |
| ST-02 | Resort | Contact | `settings-contact-deep-qa.md` | Retest required |
| ST-03 | Resort | Operations | `settings-operations-deep-qa.md` | Retest required |
| ST-04 | Resort | Modules/feature flags | `settings-modules-deep-qa.md` | Retest required |
| ST-05 | Communications | Email | `settings-email-deep-qa.md` | Retest required |
| ST-06 | Communications | SMS & WhatsApp | `settings-sms-whatsapp-deep-qa.md` | Retest required |
| ST-07 | Monetisation | Payment Gateways | `settings-payment-gateways-deep-qa.md` | Retest required |
| ST-08 | Monetisation | Embed & Widget | `settings-embed-widget-deep-qa.md` | Retest required |
| ST-09 | Monetisation | Discovery Map | `settings-discovery-map-deep-qa.md` | Retest required |
| ST-10 | Advanced | Custom Domain | `settings-custom-domain-deep-qa.md` | Retest required |
| ST-11 | Advanced | Privacy & GDPR | `settings-privacy-gdpr-deep-qa.md` | Retest required |
| ST-12 | Advanced | Enterprise | `settings-enterprise-deep-qa.md` | Retest required |
| ST-13 | Advanced | Your Resorts/Connections | `settings-resort-connections-deep-qa.md` | Retest required |

Historical combined evidence: [2026-09-09-settings-deep-qa.md](./2026-09-09-settings-deep-qa.md).

## C. Super Admin control plane — 22 independent areas

| ID | Area | Dedicated report | Status |
|---|---|---|---|
| SA-01 | Admin login, session, MFA and re-auth | `admin-auth-mfa-deep-qa.md` | Retest required |
| SA-02 | Admin dashboard | `admin-dashboard-deep-qa.md` | Retest required |
| SA-03 | Tenants list/search/filter | `admin-tenants-list-deep-qa.md` | Retest required |
| SA-04 | Tenant detail/control | `admin-tenant-detail-deep-qa.md` | Retest required |
| SA-05 | Tenant enterprise controls | `admin-tenant-enterprise-deep-qa.md` | Retest required |
| SA-06 | Users | `admin-users-deep-qa.md` | Retest required |
| SA-07 | Billing | `admin-billing-deep-qa.md` | Retest required |
| SA-08 | Enterprise | `admin-enterprise-deep-qa.md` | Retest required |
| SA-09 | Domains | `admin-domains-deep-qa.md` | Retest required |
| SA-10 | Themes | `admin-themes-deep-qa.md` | Retest required |
| SA-11 | Design requests | `admin-design-requests-deep-qa.md` | Retest required |
| SA-12 | Referrals | `admin-referrals-deep-qa.md` | Retest required |
| SA-13 | Demo leads | `admin-demo-leads-deep-qa.md` | Retest required |
| SA-14 | Announcements | `admin-announcements-deep-qa.md` | Retest required |
| SA-15 | Team/admin roles | `admin-team-rbac-deep-qa.md` | Retest required |
| SA-16 | Security controls | `admin-security-deep-qa.md` | Retest required |
| SA-17 | Audit log | `admin-audit-log-deep-qa.md` | Retest required |
| SA-18 | GDPR controls | `admin-gdpr-deep-qa.md` | Retest required |
| SA-19 | Storage | `admin-storage-deep-qa.md` | Retest required |
| SA-20 | Platform health | `admin-health-deep-qa.md` | Retest required |
| SA-21 | Export | `admin-export-deep-qa.md` | Retest required |
| SA-22 | Platform settings | `admin-platform-settings-deep-qa.md` | Retest required |

Historical control-plane evidence: [2026-09-29-super-admin-release-readiness.md](./2026-09-29-super-admin-release-readiness.md).

## D. Public and guest-facing products

| ID | Product/flow | Dedicated report | Status |
|---|---|---|---|
| PU-01 | Public resort homepage/themes | `public-resort-site-deep-qa.md` | Retest required |
| PU-02 | Public room availability and booking | `public-booking-deep-qa.md` | Retest required |
| PU-03 | Checkout/payment success, cancel and verify | `public-payment-checkout-deep-qa.md` | Retest required |
| PU-04 | Guest self-service dashboard | `guest-self-service-dashboard-deep-qa.md` | Not started |
| PU-05 | Table QR menu and ordering | `public-table-ordering-deep-qa.md` | Not started |
| PU-06 | Resort discovery/search | `public-discovery-deep-qa.md` | Not started |
| PU-07 | Blog list/article | `public-blog-deep-qa.md` | Not started |
| PU-08 | Registration/onboarding/email verification | `signup-onboarding-deep-qa.md` | Retest required |
| PU-09 | Login, password reset and invitation | `auth-recovery-invite-deep-qa.md` | Retest required |
| PU-10 | Pricing/plans/upgrade/suspension | `plans-upgrade-suspension-deep-qa.md` | Not started |
| PU-11 | Embeddable booking/room/calendar/menu widgets | `public-embed-widgets-deep-qa.md` | Not started |

## E. Developed backend/business modules not fully represented by one sidebar item

These must not be missed merely because they are nested in another UI or have no direct menu link.

| ID | Module/workflow | Owned dedicated report |
|---|---|---|
| BX-01 | Global search | `global-search-deep-qa.md` |
| BX-02 | Notifications and notification preferences | `notifications-deep-qa.md` |
| BX-03 | Guest/staff chat and bot/webhook messages | `chat-messaging-deep-qa.md` |
| BX-04 | Guest ID OCR and private document storage | `guest-id-document-security-qa.md` |
| BX-05 | Lost & Found | `lost-found-deep-qa.md` |
| BX-06 | Minibar consumption and settlement | `minibar-deep-qa.md` |
| BX-07 | Laundry orders and settlement | `laundry-deep-qa.md` |
| BX-08 | Attendance | `attendance-deep-qa.md` |
| BX-09 | Salary/payroll | `salary-payroll-deep-qa.md` |
| BX-10 | Staff training | `staff-training-deep-qa.md` |
| BX-11 | Vendors | `vendors-deep-qa.md` |
| BX-12 | Purchase orders | `purchase-orders-deep-qa.md` |
| BX-13 | Theme purchases | `theme-purchases-deep-qa.md` |
| BX-14 | Uploads, signed private media and deletion | `uploads-storage-security-qa.md` |
| BX-15 | Background workers: expiry, reminders, scheduled CRM and reports | `background-workers-deep-qa.md` |
| BX-16 | Webhooks: payment, ticket, WhatsApp/SMS and calendar sync | `webhooks-integrations-deep-qa.md` |
| BX-17 | Tenant deletion/export/data retention | `tenant-data-lifecycle-deep-qa.md` |
| BX-18 | Multi-resort linking and group events | `multi-resort-integration-deep-qa.md` |

## F. Cross-cutting release gates

These are separate reports because a screen can pass while the platform-level rule still fails.

| ID | Gate | Dedicated report |
|---|---|---|
| CG-01 | Role/RBAC matrix | `platform-rbac-matrix-qa.md` |
| CG-02 | Tenant isolation/IDOR | `tenant-isolation-security-qa.md` |
| CG-03 | Financial integrity and reconciliation | `financial-integrity-qa.md` |
| CG-04 | Booking/room/work-order state consistency | `operational-state-consistency-qa.md` |
| CG-05 | Accessibility/keyboard/WCAG | `platform-accessibility-qa.md` |
| CG-06 | Responsive mobile/tablet/desktop | `platform-responsive-qa.md` |
| CG-07 | Performance and large-dataset behavior | `platform-performance-qa.md` |
| CG-08 | Security headers, auth, uploads, SSRF/XSS/CSRF/rate limits | `platform-security-qa.md` |
| CG-09 | Localization, timezone and currency | `localization-timezone-currency-qa.md` |
| CG-10 | Email/SMS/WhatsApp delivery and consent | `communications-delivery-compliance-qa.md` |
| CG-11 | Backup, restore, monitoring and incident readiness | `operations-readiness-qa.md` |
| CG-12 | Production build, migrations and release rollback | `release-engineering-qa.md` |

## Execution order

1. **Environment baseline** — isolated database, seed, migrations, typecheck/build/test health.
2. **Daily revenue path** — Dashboard → Front Desk → Bookings → Calendar → Rooms.
3. **Guests** — Profiles/Documents → Loyalty → Support.
4. **Remaining Rooms & Bookings** — Properties, rates, packages, groups, channels, venues, corporate and vehicles.
5. **Operations** — Staff, housekeeping, maintenance, assets and nested staff workflows.
6. **Restaurant** — menu, orders, tables, inventory, vendors and purchase orders.
7. **Marketing** — offers, CRM, SMS, website and AI.
8. **Account** — billing, referrals, shareholders and My Shares.
9. **Settings** — 13 tabs, one independent report per tab.
10. **Super Admin** — 22 independent control-plane reports.
11. **Public/Guest products** — site, booking, payment, dashboard, table ordering, discovery, auth and embeds.
12. **Cross-cutting gates** — security, RBAC, tenant isolation, accessibility, performance and release engineering.

## Current execution status

GU-01 through GU-03 have NO-GO reports. [Browser checks](2026-12-19-sidebar-browser-check.md) cover the other destinations at page level. Resume dedicated QA at OV-01, then Front Desk, Bookings, Calendar and Rooms. See [developer queue](./developer/README.md) and [focused reruns](./2026-12-19-regression-runs.md).

## Existing report archive

The complete historical archive remains at [README.md](./README.md). Older full-project/sidebar/release-candidate reports are retained for traceability, but they do not replace the dedicated reports above.
