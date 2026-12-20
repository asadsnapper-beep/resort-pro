# AC-04 | My Shares | Partial

**Demo walkthrough blocked.** The Shareholder role reached /dashboard/my-shares on Chromium and narrow WebKit. The document returned 200. Chromium recorded 404 on /api/shareholders/me and /api/shareholders/me/payouts plus 403 on /api/properties. Both browsers saw 403 and 404 responses.

The isolated database contained zero shareholder_profiles for demo tenants. The two shareholder routes explicitly return 404 when the profile is absent. The screen queries both concurrently and uses a generic missing-profile fallback. A denied properties request needs a separate check of the dashboard shell.

No conclusion on actual payout accuracy, production data or access for a linked shareholder. [Fixture and implementation guide](developer/my-shares.md).
