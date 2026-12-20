# Sidebar destinations | Browser evidence | 19 December

[Support has separate workflow results](2026-12-19-guest-support-qa.md). Each other route was visited separately using demo Owner except My Shares using Shareholder. Values show document HTTP status / observed API responses / visible main buttons / horizontal overflow in pixels. Loaded means a route rendered with a heading and no observed HTTP errors or page exceptions in the sample. Action correctness needs dedicated tests.

| Destination | Chromium 1280×840 | WebKit 390×840 | Latest observation |
|---|---|---|---|
| /dashboard | 200 / 13 / 3 / 0 | 200 / 13 / 3 / 0 | Loaded |
| /dashboard/resorts | 200 / 8 / 1 / 0 | 200 / 8 / 1 / 0 | Loaded |
| /dashboard/analytics | 200 / 10 / 1 / 0 | 200 / 10 / 1 / 0 | Check content |
| /dashboard/invoices | 200 / 10 / 8 / 0 | 200 / 10 / 8 / 0 | Loaded |
| /dashboard/expenses | 200 / 11 / 32 / 0 | 200 / 11 / 32 / 0 | Loaded |
| /dashboard/reports | 200 / 10 / 18 / 0 | 200 / 10 / 18 / 0 | Loaded |
| /dashboard/properties | 200 / 8 / 3 / 0 | 200 / 8 / 3 / 0 | Loaded |
| /dashboard/rooms | 200 / 11 / 21 / 0 | 200 / 11 / 21 / 0 | Loaded |
| /dashboard/rate-plans | 200 / 10 / 17 / 0 | 200 / 10 / 17 / 0 | Loaded |
| /dashboard/packages | 200 / 9 / 17 / 0 | 200 / 9 / 17 / 0 | Loaded |
| /dashboard/front-desk | 200 / 9 / 9 / 0 | 200 / 9 / 9 / 0 | Loaded |
| /dashboard/bookings | 200 / 9 / 15 / 0 | 200 / 9 / 15 / 0 | Loaded |
| /dashboard/calendar | 200 / 9 / 6 / 0 | 200 / 9 / 6 / 0 | Loaded |
| /dashboard/group-bookings | 200 / 9 / 8 / 0 | 200 / 9 / 8 / 0 | Loaded |
| /dashboard/channels | 200 / 10 / 3 / 0 | 200 / 10 / 3 / 0 | Loaded |
| /dashboard/venues | 200 / 10 / 13 / 0 | 200 / 10 / 13 / 0 | Loaded |
| /dashboard/corporate-accounts | 200 / 9 / 2 / 0 | 200 / 9 / 2 / 0 | Loaded |
| /dashboard/vehicles | 200 / 9 / 10 / 0 | 200 / 9 / 10 / 0 | Loaded |
| /dashboard/guests | 200 / 9 / 2 / 0 | 200 / 9 / 2 / 0 | Loaded |
| /dashboard/loyalty | 200 / 11 / 7 / 0 | 200 / 11 / 7 / 0 | Loaded |
| /dashboard/staff | 200 / 10 / 13 / 0 | 200 / 10 / 13 / 0 | Loaded |
| /dashboard/housekeeping | 200 / 12 / 23 / 0 | 200 / 6 / 11 / 0 | Loaded |
| /dashboard/maintenance | 200 / 10 / 25 / 0 | 200 / 12 / 25 / 0 | Loaded |
| /dashboard/assets | 200 / 12 / 15 / 0 | 200 / 12 / 15 / 0 | Loaded |
| /dashboard/restaurant | 200 / 9 / 40 / 0 | 200 / 9 / 40 / 0 | Loaded |
| /dashboard/orders | 200 / 12 / 22 / 0 | 200 / 12 / 22 / 0 | Loaded |
| /dashboard/restaurant/tables | 200 / 9 / 2 / 0 | 200 / 9 / 2 / 0 | Loaded |
| /dashboard/inventory | 200 / 11 / 52 / 0 | 200 / 11 / 52 / 0 | Loaded |
| /dashboard/offers | 200 / 9 / 6 / 0 | 200 / 9 / 6 / 0 | Loaded |
| /dashboard/crm | 200 / 9 / 30 / 0 | 200 / 9 / 30 / 0 | Loaded |
| /dashboard/marketing | 200 / 9 / 11 / 0 | 200 / 9 / 11 / 0 | Loaded |
| /dashboard/website | 200 / 10 / 36 / 0 | 200 / 10 / 31 / 0 | Loaded |
| /dashboard/ai-content | 200 / 8 / 2 / 0 | 200 / 8 / 2 / 0 | Check content |
| /dashboard/billing | 200 / 11 / 1 / 0 | 200 / 11 / 1 / 0 | Loaded |
| /dashboard/referrals | 200 / 9 / 4 / 0 | 200 / 9 / 4 / 0 | Loaded |
| /dashboard/shareholders | 200 / 9 / 2 / 0 | 200 / 9 / 2 / 0 | Loaded |
| /dashboard/my-shares | 200 / 9 / 1 / 0 | 200 / 7 / 1 / 0 | Review |
| /dashboard/settings | 200 / 9 / 15 / 0 | 200 / 9 / 2 / 0 | Loaded |

Early rapid navigation hit HTTP 429 on 13 desktop and 13 narrow routes. Slower retries replaced those observations. Website also timed out once before loading. No rate limit settings changed. Network idle may precede background retries. Navigation used direct dashboard URLs after role login. Button counts vary by viewport.

[My Shares investigation](2026-12-19-my-shares-qa.md) · [Master checklist](2026-12-15-master-feature-inventory-and-part-test-plan.md)

Hetzner /opt/dev/resortpro-qa on agent/part-by-part-qa. The QA app, DB and Redis used 1.157 GiB, 92.48 MiB and 3.465 MiB at sampling. Tailscale ports 31010 and 31011. Host container count 32 before and after. Existing build used without rebuild. No production changes.
