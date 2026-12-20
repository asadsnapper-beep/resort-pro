# Focused reruns | 19 December 2026

Hetzner /opt/dev/resortpro-qa, agent/part-by-part-qa. Only QA services were used. The local and remote hashes matched for booking, website and loyalty routes, loyalty service and loyalty dashboard. The remote checkout-payment-currency-status test was absent from the local listing. Do not overwrite it on sync.

Run inside the app with `pnpm --dir apps/api exec vitest run` followed by the filters below. Groups overlap. The five-case payment file ran three times.

| Filters | Result |
|---|---|
| checkout-finalisation website-section-validation checkout-payment-currency-status | 42/46 passed. Three checkout failures and Luxe 403 THEME_NOT_PURCHASED instead of 200. |
| checkout-payment-currency-status room-lifecycle-journey checkout-invoice-race crm- admin- super-admin-seed | 163/166 passed. Only the same three checkout cases failed. All 18 other files passed. |
| checkout-payment-currency-status --reporter=verbose | 2/5 passed. See [checkout](2026-12-19-booking-checkout-qa.md). |
| tenant-settings-location tenant-slug-immutable tenant-secrets-in-responses billing-owner-only tenant-flags-match-entitlement custom-domain-routes room-property-assignment room-availability-saleability room-state-blockers room-plan-limit-race room-capabilities room-detail-overstay room-media-limits room-duplicate-race room-status-occupied-guard | 233/233 passed across 15 files. |

Across distinct files, 436 of 440 cases passed. [Loyalty probes and browsers](2026-12-19-loyalty-program-deep-qa.md) are separate. No current full-suite or new production build claim. Earlier [baseline](2026-12-15-remote-environment-baseline-qa.md) records the builds. No product code changed.

QA app 1.066 GiB, DB 65.45 MiB, Redis 3.465 MiB at sampling. Host container count 32 before and after sampling. Tailscale web http://100.82.122.101:31010 and API port 31011. Browser evidence used container localhost ports 3000/4000. External browser API routing remains unverified.
