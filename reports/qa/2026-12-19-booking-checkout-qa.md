# RB-06 | Checkout payments | 19 December 2026

**NO-GO.** The October booking report referenced in the inventory was absent from the local archive. This is a focused replacement for checkout evidence only.

In the Hetzner QA app, run `pnpm --dir apps/api exec vitest run checkout-payment-currency-status --reporter=verbose`. The five-case file exists on the QA server. It was absent from the local integration file listing. Preserve the fixture before resyncing.

| Case | Observed |
|---|---|
| USD partial | Stored BDT. The first failed assertion stops this case. |
| Full settlement | Booking paymentStatus stayed PENDING instead of PAID. |
| Repeat checkout scenario | Expected PARTIAL, got PENDING. This failure alone does not establish duplicate charging. |
| Zero payment | Passed. No new payment and existing status preserved. |
| BDT currency | Passed. |

Three failures repeated in both grouped runs and the isolated rerun. The checkout-finalisation suite passed in the first group. All six checkout-invoice-race cases passed in the second. The checkout branch in apps/api/src/routes/bookings.ts creates Payment without currency, increments paidAmount and computes invoice status separately. [Implementation and retest](developer/commerce.md).

Full booking UI, booking creation, modifications, calendar, group stays, cancellation, refunds and live provider settlement remain outside this run.
