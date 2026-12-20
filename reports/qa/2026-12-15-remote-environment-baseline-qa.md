# ResortPro — Remote QA Environment Baseline

**Date:** 2026-12-15  
**Server:** Hetzner `100.82.122.101` via Tailscale  
**Workspace:** `/opt/dev/resortpro-qa`  
**Branch:** `agent/part-by-part-qa`  
**Purpose:** prove the isolated test environment and establish build/test health before individual feature audits.  
**Verdict:** **CONDITIONAL — environment is ready, builds pass, but the maintained API suite is not green (4 failures).**

## Isolation and safety

- Source was synced from the current local working copy; `.git`, `.env*`, dependencies, build output and local data were excluded.
- QA uses its own Postgres and Redis containers and fake/demo data only.
- No production database, volume, network, domain, Traefik label or customer record is attached.
- All three containers use `cgroup_parent: dev.slice`, `restart: "no"`, resource limits and only the external `dev_net` network.
- Only Tailscale address `100.82.122.101` is bound, on ports 31010 and 31011.
- Production container baseline was 30. After starting exactly three QA containers the count was 33; no production container was stopped, rebuilt or restarted.

## Environment

| Component | Container | Limit | Observed after tests |
|---|---|---:|---:|
| App/build/test runner | `dev-resortpro-qa-app-1` | 4 GiB / 2 CPU | 786.6 MiB |
| PostgreSQL 16 | `dev-resortpro-qa-db-1` | 1 GiB / 1 CPU | 38.24 MiB |
| Redis 7 | `dev-resortpro-qa-redis-1` | 512 MiB / 0.5 CPU | 3.46 MiB |

Disk safety check before setup: 344 GiB free. Only one other dev project was running; the three-project limit was not reached.

## Database preparation

| Check | Result |
|---|---|
| Prisma client generation | Pass |
| Migration deployment | **58/58 applied** |
| Demo seed | Pass |
| Seed inventory | 19 guests, 36 bookings, 12 rooms, 17 menu items, 15 expenses, 7 maintenance tickets, 12 housekeeping tasks, 10 loyalty accounts, 5 support tickets, CRM templates/campaigns/sequences |

No production data was copied.

## Build and static gates

| Gate | Result |
|---|---|
| API TypeScript | Pass |
| Web TypeScript | Pass |
| API production build (`tsup`) | Pass |
| Web production build (`next build`) | Pass |
| Generated web routes | **115/115** |
| Dashboard design-system ratchet | Pass; no category increased |
| Next lint during build | Skipped by project build configuration |
| Browserslist data | Warning: `caniuse-lite` is approximately 8 months old |

Design-system baseline measured 48 dashboard pages and reported no regression.

## Maintained API test suite

| Metric | Result |
|---|---:|
| Test files | 112 |
| Passed files | 110 |
| Failed files | 2 |
| Total tests | 1,368 |
| Passed tests | **1,364** |
| Failed tests | **4** |
| Duration | 209.44 seconds |

### Failed tests — routed to dedicated audits

1. `checkout-payment-currency-status.test.ts` — expected USD payment currency, persisted BDT.
2. `checkout-payment-currency-status.test.ts` — full checkout payment left booking `paymentStatus=PENDING` instead of `PAID`.
3. `checkout-payment-currency-status.test.ts` — partial checkout payment left `paymentStatus=PENDING` instead of `PARTIAL`.
4. `website-section-validation.test.ts` — test expected Luxe template selection 200, current product correctly/incorrectly returned paid-theme gate 403; contract and fixture disagree.

The three financial failures belong to the dedicated public/checkout financial audit. The theme failure belongs to Website Themes/Purchases. This baseline report does not guess whether implementation or test expectation is wrong; each owner report must reproduce the business behavior and decide.

## Important current-code observation

The synchronized source contains newer room regression coverage than the 2026-10-28 Room report, including occupied-room guards, property assignment, saleability, overstay visibility, media limits and duplicate races. Those maintained tests passed in this baseline. The old report remains valid historical evidence for the code tested then, but Room Management now requires a dedicated remediation retest rather than assuming its former blockers remain open.

## Environment gate

The remote QA environment is ready for part-by-part testing. It is not a clean release baseline until the four maintained failures are resolved or their obsolete expectations are corrected with evidence.

## Production-touch confirmation

- Production containers changed: **No**
- Production database/volumes accessed: **No**
- Deployment, DNS, Cloudflare or domain changed: **No**
- Git push/merge performed: **No**
