# Booking and Rooms

Apply [shared rules](README.md). Start with [checkout findings](../2026-12-19-booking-checkout-qa.md). Use apps/api/src/routes/bookings.ts, services/billing.ts, routes/invoices.ts, utils/invoice-lock.ts and packages/database/prisma/schema.prisma.

## P0 | Checkout currency and status

1. Compare and preserve the remote checkout-payment-currency-status.test.ts under apps/api/tests/integration. Reproduce three failures. Trace PATCH check-out from the checked-in claim through bill() and the returned booking.
2. Resolve currency from the existing bill contract, falling back to tenant currency for a new stay. Persist it explicitly on payments and the newly frozen invoice. Reject incompatible currencies before writing. Keep historical currency unchanged.
3. For positive collection, compute booking paymentStatus inside the same transaction from the authoritative paid and due amounts. Map full to PAID and partial to PARTIAL. Preserve zero-payment behavior. Re-read before response. Keep invoice SENT distinct from booking PENDING.
4. Gate on all five cases, checkout-finalisation and checkout-invoice-race. Compare preview, receipt, booking GET, payment, frozen invoice and daily totals including tax, food and prior deposits. Two checkout requests must yield one settlement and one conflict. Exercise manual invoice attachment alongside checkout before changing lock coverage.
5. No schema change expected. Report suspected old mismatches for reconciliation. Never infer historical currencies from today's resort setting. Roll back the writer only with collection paused for affected flows.

## P1 | Booking coverage still due

Run Owner and Receptionist desktop and narrow journeys with synthetic bookings. Check creation, overlapping stays, date changes, cancellation, check-in, overstay, partial and full settlement, refund and calendar availability. Confirm persisted state after reload on each transition. Keep payment provider tests in sandbox. Give calendar, front desk and group bookings separate results.

## Verify | RM-001 through RM-013

Read [original audit](../2026-10-28-room-management-deep-qa.md) together with the [fix ledger](../README.md). In routes/rooms.ts, routes/properties.ts and apps/web/src/app/(dashboard)/dashboard/rooms/page.tsx only change a reproduced regression.

- RM-001/003/004/008 — Run room-lifecycle-journey, room-state-blockers, room-status-occupied-guard, room-availability-saleability and room-detail-overstay. Carry the same room through occupancy, pending cleaning, maintenance and release. Recompute from all blockers under one transaction.
- RM-002/005/006/007 — Reload property assignment. Compare Receptionist actions with API permissions. Reject impossible dates. Exercise simultaneous duplicate numbers and last quota slot. Preserve tenant uniqueness, quota serialization and stable 409/403 results.
- RM-009–013 — Verify mobile submit, focus return, keyboard detail sheet, USD/BDT display, media limits and CI inclusion. Reuse existing controls and shared validation. Roll back only the failed UI change, preserving operational guards.
