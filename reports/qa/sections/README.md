# ResortPro · Section results and developer handoffs

**Latest work** · [Follow-up results, hands-free fix order and outstanding tests](follow-up.md). Use dated follow-ups before the initial observations below.

**Hold customer handoff.** 19 December 2026 · [Run evidence](runs.md) · [Implementation queue](../developer/README.md) · [Inventory](../2026-12-15-master-feature-inventory-and-part-test-plan.md)

115 inventory IDs are indexed below. The three GU reports are earlier dedicated investigations. Each result covers a specific check. Full workflow sign-off remains open.

## Repair order for the implementation agent

1. Preserve guest history and fix [ticket replies](../developer/support.md), [unread count](BX-03.md), [loyalty](../developer/loyalty.md) and [checkout](../developer/commerce.md).
2. Correct [profit and estimates](AC-04.md), [contact removal](ST-02.md), [website title preservation](MK-04.md) and [Calendar handoff](RB-07.md). Retest both owner and customer views.
3. Correct [copy feedback](AC-02.md) and [menu currency](FB-01.md). Investigate [mobile registration](PU-08.md), [theme fixtures](MK-04.md) and [Analytics](OV-03.md).
4. Follow each linked handoff. Reproduce on isolated data. Log persisted field values, invalid inputs, edit and cancellation, permitted deletion, duplicate actions, failed network retry and role visibility. Check keyboard, narrow layout and refresh. Record independent blockers and continue. No deployment or real outbound messages.
5. Verify provider sandboxes, representative load, fresh release build, backup restoration and rollback. Keep a dated pass or failure for each case.

## Coverage

UI changed means a text or form-control change was observed. Read only may cover just a heading and route. The last column marks 28 distinct create/list pairs verified by ID. A dash leaves that specific check unclaimed. The admin route marker @ represents the demo tenant.

| Evidence | Section | Observation | Created and found by ID |
|---|---|---|---|
| [GU-01](../2026-12-16-guest-profiles-documents-deep-qa.md) | Guest records | Fail | — |
| [GU-02](../2026-12-19-loyalty-program-deep-qa.md) | Loyalty | Fail | — |
| [GU-03](../2026-12-19-guest-support-qa.md) | Guest support | Fail | — |
| [AC-01](AC-01.md) | Billing/Subscription | Read only · partial coverage | — |
| [AC-02](AC-02.md) | Referrals | Fail · P2 · false confirmation | — |
| [AC-03](AC-03.md) | Shareholders | Fail · period | — |
| [AC-04](AC-04.md) | My Shares | Fail | — |
| [AC-05](AC-05.md) | Settings landing/navigation | UI changed · partial coverage | — |
| [BX-01](BX-01.md) | Global search | API read | — |
| [BX-02](BX-02.md) | Notifications and notification preferences | API read | — |
| [BX-03](BX-03.md) | Guest/staff chat and bot/webhook messages | Fail | — |
| [BX-04](BX-04.md) | Guest ID OCR and private document storage | Synthetic OCR pass | — |
| [BX-05](BX-05.md) | Lost & Found | Fail · repeat claim | Yes |
| [BX-06](BX-06.md) | Minibar | Fail · charge retry | Yes |
| [BX-07](BX-07.md) | Laundry | UI changed · partial coverage | Yes |
| [BX-08](BX-08.md) | Attendance | Mark and read | — |
| [BX-09](BX-09.md) | Salary | UI changed · partial coverage | Yes |
| [BX-10](BX-10.md) | Training | UI changed · partial coverage | Yes |
| [BX-11](BX-11.md) | Vendors | Create and read | Yes |
| [BX-12](BX-12.md) | Purchase Orders | Fail · partial receipt | Yes |
| [BX-13](BX-13.md) | Theme purchases | API read | — |
| [BX-14](BX-14.md) | Uploads, signed private media and deletion | Partial | — |
| [BX-15](BX-15.md) | Background workers: expiry, reminders, scheduled CRM and reports | Partial | — |
| [BX-16](BX-16.md) | Webhooks: payment, ticket, WhatsApp/SMS and calendar sync | Partial | — |
| [BX-17](BX-17.md) | Tenant deletion/export/data retention | Request and cancel passed | — |
| [BX-18](BX-18.md) | Multi-resort linking and group events | Partial | — |
| [CG-01](CG-01.md) | Role/RBAC matrix | 96 role reads | — |
| [CG-02](CG-02.md) | Tenant isolation/IDOR | Partial | — |
| [CG-03](CG-03.md) | Financial integrity and reconciliation | Fail | — |
| [CG-04](CG-04.md) | Booking/room/work-order state consistency | Fail · state consistency | — |
| [CG-05](CG-05.md) | Accessibility/keyboard/WCAG | Fail · unnamed buttons | — |
| [CG-06](CG-06.md) | Responsive mobile/tablet/desktop | Front Desk clipping | — |
| [CG-07](CG-07.md) | Performance and large-dataset behavior | 105 sample requests | — |
| [CG-08](CG-08.md) | Security headers, auth, uploads, SSRF/XSS/CSRF/rate limits | Partial | — |
| [CG-09](CG-09.md) | Localization, timezone and currency | Fail | — |
| [CG-10](CG-10.md) | Email/SMS/WhatsApp delivery and consent | Partial | — |
| [CG-11](CG-11.md) | Backup, restore, monitoring and incident readiness | QA restore matched | — |
| [CG-12](CG-12.md) | Production build, migrations and release rollback | Build and switch checked | — |
| [FB-01](FB-01.md) | Restaurant/Menu | Fail · currency label | Yes |
| [FB-02](FB-02.md) | F&B Orders | Needs confirmation · partial coverage | Yes |
| [FB-03](FB-03.md) | Restaurant Tables | UI changed · partial coverage | Yes |
| [FB-04](FB-04.md) | Inventory | UI changed · partial coverage | Yes |
| [MK-01](MK-01.md) | Offers | UI changed · partial coverage | Yes |
| [MK-02](MK-02.md) | CRM & Email | UI changed · partial coverage | — |
| [MK-03](MK-03.md) | SMS Marketing | Schedule and cancel passed | Yes |
| [MK-04](MK-04.md) | Website Builder | 4 themes published · partial update fails | — |
| [MK-05](MK-05.md) | AI Content | Disabled in demo | — |
| [OP-01](OP-01.md) | Staff | UI changed · partial coverage | Yes |
| [OP-02](OP-02.md) | Housekeeping | UI changed · partial coverage | Yes |
| [OP-03](OP-03.md) | Maintenance | Fail · reopened room | Yes |
| [OP-04](OP-04.md) | Assets | UI changed · partial coverage | Yes |
| [OV-01](OV-01.md) | Dashboard | UI changed · partial coverage | — |
| [OV-02](OV-02.md) | All Resorts | Read only · partial coverage | — |
| [OV-03](OV-03.md) | Analytics | Intermittent load | — |
| [OV-04](OV-04.md) | Invoices | Fail · invoice mismatch | Yes |
| [OV-05](OV-05.md) | Expenses | Fail · vendor clear | Yes |
| [OV-06](OV-06.md) | Daily Reports | Dispatch time persisted | — |
| [PU-01](PU-01.md) | Public resort homepage/themes | 4 public themes | — |
| [PU-02](PU-02.md) | Public room availability and booking | Fail · seasonal pricing | — |
| [PU-03](PU-03.md) | Checkout/payment success, cancel and verify | Fail · confirmation lost on reload | — |
| [PU-04](PU-04.md) | Guest self-service dashboard | Legacy redirect only | — |
| [PU-05](PU-05.md) | Table QR menu and ordering | Cash order stored | — |
| [PU-06](PU-06.md) | Resort discovery/search | Read only | — |
| [PU-07](PU-07.md) | Blog list/article | Read only | — |
| [PU-08](PU-08.md) | Registration/onboarding/email verification | Intermittent slug | — |
| [PU-09](PU-09.md) | Login, password reset and invitation | Reset passed · delivery pending | — |
| [PU-10](PU-10.md) | Pricing/plans/upgrade/suspension | Read only | — |
| [PU-11](PU-11.md) | Embeddable booking/room/calendar/menu widgets | Fail · duplicate stays | — |
| [RB-01](RB-01.md) | Properties | UI changed · partial coverage | Yes |
| [RB-02](RB-02.md) | Rooms & Villas | UI changed · partial coverage | Yes |
| [RB-03](RB-03.md) | Rate Plans | Fail · seasonal pricing | Yes |
| [RB-04](RB-04.md) | Packages | Fail · double package | Yes |
| [RB-05](RB-05.md) | Front Desk | Mobile tab clipped | — |
| [RB-06](RB-06.md) | Bookings | Fail · checkout | — |
| [RB-07](RB-07.md) | Booking Calendar | Fail · shortcut | — |
| [RB-08](RB-08.md) | Group Bookings | Fail · reversed dates | Yes |
| [RB-09](RB-09.md) | Channel Sync | UI changed · partial coverage | Yes |
| [RB-10](RB-10.md) | Venues & Events | Fail · time and capacity | Yes |
| [RB-11](RB-11.md) | Corporate Accounts | UI changed · partial coverage | Yes |
| [RB-12](RB-12.md) | Vehicle Rental | UI changed · partial coverage | Yes |
| [SA-01](SA-01.md) | Admin login, session, MFA and re-auth | Login observed | — |
| [SA-02](SA-02.md) | Admin dashboard | Read only | — |
| [SA-03](SA-03.md) | Tenants list/search/filter | Plan filter checked | — |
| [SA-04](SA-04.md) | Tenant detail/control | Plan changes persisted | — |
| [SA-05](SA-05.md) | Tenant enterprise controls | Read only | — |
| [SA-06](SA-06.md) | Users | Role filter checked | — |
| [SA-07](SA-07.md) | Billing | Read only | — |
| [SA-08](SA-08.md) | Enterprise | Read only | — |
| [SA-09](SA-09.md) | Domains | Read only | — |
| [SA-10](SA-10.md) | Themes | Create and edit checked | — |
| [SA-11](SA-11.md) | Design requests | Fail · negative quote | — |
| [SA-12](SA-12.md) | Referrals | Fail · blank campaign label | — |
| [SA-13](SA-13.md) | Demo leads | Read only | — |
| [SA-14](SA-14.md) | Announcements | Target visibility checked | — |
| [SA-15](SA-15.md) | Team/admin roles | 4 admin identities | — |
| [SA-16](SA-16.md) | Security controls | Read only | — |
| [SA-17](SA-17.md) | Audit log | Audit IDs observed | — |
| [SA-18](SA-18.md) | GDPR controls | Read only | — |
| [SA-19](SA-19.md) | Storage | Read only | — |
| [SA-20](SA-20.md) | Platform health | Read only | — |
| [SA-21](SA-21.md) | Export | CSV and tenant export read | — |
| [SA-22](SA-22.md) | Platform settings | Trial boundaries passed | — |
| [ST-01](ST-01.md) | General | Fail · website clear | — |
| [ST-02](ST-02.md) | Contact | Fail · clear | — |
| [ST-03](ST-03.md) | Operations | UI changed · partial coverage | — |
| [ST-04](ST-04.md) | Modules/feature flags | UI changed · partial coverage | — |
| [ST-05](ST-05.md) | Email | UI changed · partial coverage | — |
| [ST-06](ST-06.md) | SMS & WhatsApp | UI changed · partial coverage | — |
| [ST-07](ST-07.md) | Payment Gateways | Fail · unconfigured methods | — |
| [ST-08](ST-08.md) | Embed & Widget | UI changed · partial coverage | — |
| [ST-09](ST-09.md) | Discovery Map | UI changed · partial coverage | — |
| [ST-10](ST-10.md) | Custom Domain | UI changed · partial coverage | — |
| [ST-11](ST-11.md) | Privacy & GDPR | UI changed · partial coverage | — |
| [ST-12](ST-12.md) | Enterprise | UI changed · partial coverage | — |
| [ST-13](ST-13.md) | Your Resorts | Empty state observed | — |
