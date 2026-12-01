-- READ ONLY: checkout payment currency / booking payment-status audit.
--
-- Checkout payments do not carry a definitive source marker or idempotency
-- key. The first query is an approximation, NOT an exact count: the checkout
-- writer currently sets Payment.processedAt and Booking.actualCheckOut to the
-- same instant and records a paid cash/card/bank-transfer payment. Other
-- writers or later edits could create coincidental matches or hide real ones.
-- The comparison uses the tenant's current currency; a later currency change
-- can also make a historically correct payment appear mismatched.
-- Review individual records and provenance before making any correction.
-- These queries do not alter data and should be reviewed before being run.
-- Counts can scan large tables; assess the query plan and run off-peak on a
-- suitably provisioned read replica if the dataset is large.

SELECT COUNT(*) AS likely_checkout_payments_with_wrong_currency
FROM payments AS p
JOIN bookings AS b ON b.id = p."bookingId" AND b."tenantId" = p."tenantId"
JOIN tenants AS t ON t.id = p."tenantId"
WHERE b."actualCheckOut" IS NOT NULL
  AND p."processedAt" = b."actualCheckOut"
  AND p.status = 'PAID'
  AND p.method IN ('CASH', 'CARD', 'BANK_TRANSFER')
  AND p.currency IS DISTINCT FROM t.currency;

-- A zero paid amount is intentionally excluded: this change leaves the prior
-- status unchanged when no payment is collected, and refunds/other workflows
-- can legitimately use other states. Compare booking totalAmount (not the
-- invoice grand total), matching the existing booking-payment status rule.
SELECT COUNT(*) AS bookings_with_payment_status_mismatch
FROM bookings AS b
WHERE b."paidAmount" > 0
  AND b."paymentStatus"::text IS DISTINCT FROM CASE
    WHEN b."paidAmount" >= b."totalAmount" THEN 'PAID'
    ELSE 'PARTIAL'
  END;
