# ResortPro implementation brief · Hetzner QA

Use this as the implementation prompt. Read the project instructions and [evidence](../sections/follow-up.md) first. Work in an isolated development sandbox with synthetic data. Implement the following batches in order, one reviewable change per defect. Keep independent work moving when an external service is unavailable. Record the exact blocked step. Do not deploy, send real messages, run real payments or rewrite past invoices.

For each item first turn the linked reproduction into a failing regression test with explicit assertions on status, identifiers and fresh reads. Follow the individual report for route names and the existing guides for implementation. Retain existing API shapes where possible. Test the owner and affected staff or guest journey after refresh. Add a separate migration and rollback plan for any schema change. Keep the previous UI available behind a switch where appropriate. If rollback risks losing history, disable the affected write and preserve records.

## 1 · Protect guest records and money

- [Guest history](guests.md) · Inspect relation deletes before changing the handler. Keep the active-stay conflict. Archive or anonymize eligible records according to retention rules. After checkout, the original booking, invoice, totals and payments must still be retrievable. Test a repeated request. Identify historical gaps from backups separately.
- [Loyalty](loyalty.md) · Guard the balance decrement with sufficient funds inside the same transaction as ledger creation. Replay the concurrent 80 + 80 case at balance 100. Expect one debit, one conflict, final balance 20 and ledger sum 20. Check retry of the winning request.
- [Settlement](../sections/CG-03.md) and [commerce](commerce.md) · Calculate the outstanding amount from persisted payments inside the transaction. Reject excess cash before writing. Use the agreed currency on every receipt. Verify zero advance and auto-paid stays separately. On a USD 7,500 booking, 500 plus 7,000 must leave both booking and invoice PAID. Retry must create no additional payment. Rerun the checkout currency/status suite.
- [Package totals](../sections/RB-04.md) and [minibar](../sections/BX-06.md) · Rebuild from base nights, package quantities, adjustments and source-linked extras exactly once. Assert 5,200 then 5,050 before changing dates. Verify each invoice line and tax basis after edit and removal. Replay interrupted billing and require 170. Audit historical mismatches without automatically adjusting balances.

## 2 · Make inventory and rates consistent

- [Widget](../sections/PU-11.md) and [rates](../sections/RB-03.md) · Share strict date parsing, atomic holds and price resolution across site, widget and dashboard. Require one successful overlapping hold across channels, 409 for the loser, 400 for February 31 and success for adjacent stays. Assert 6,600 on two seasonal nights and 5,800 across the boundary. Check expired holds release once.
- [Maintenance](../sections/OP-03.md) · Synchronize room status on reopen. Confirm resolution clears the last blocker before the room returns to public availability.
- [Group dates](../sections/RB-08.md), [venue](../sections/RB-10.md), [purchase orders](../sections/BX-12.md) and [claims](../sections/BX-05.md) · Reject reversed intervals and over-capacity reservations before creation. Receive 1 then 2 against quantity 3 with stock 8 → 9 → 11. Close only at completion. Make second claim a conflict or an idempotent replay with no second transition.

## 3 · Complete the service workflows

- [Admin quotes](../sections/SA-11.md) and [campaign labels](../sections/SA-12.md) · Enforce the same field rules on creation and edit. Assert a rejected patch preserves every prior field. Repeat through the admin form and reload. Review existing negative amounts and empty labels without overwriting them.

- [Support](support.md) · Save each authorized staff reply once, return its ID and show it in a fresh thread read. Repeat for Owner, Manager and Receptionist. Verify unread state and avoid sending a notification for a failed write.
- [Gateways](../sections/ST-07.md) and [manual confirmation](../sections/PU-03.md) · Filter methods and restore confirmed manual stays on reload. Confirm unpaid status and zero receipts. Verify external callbacks only with sandbox accounts.
- [Share estimates](my-shares.md) · Apply identical half-open resort-local reporting periods to both dashboards. Future expenses must leave owner profit 800 and the 25% estimate 200.
- [Settings](settings.md), [expenses](../sections/OV-05.md) and [builder](../sections/MK-04.md) · Distinguish omitted fields from deliberate clearing. Verify contact, website and vendor clear after reload. Publish all four themes and confirm unrelated edits preserve the title.
- [Registration](../sections/PU-08.md), [mobile](../sections/CG-06.md), [accessibility](../sections/CG-05.md), [calendar](../sections/RB-07.md), [referrals](../sections/AC-02.md) and [menu](../sections/FB-01.md) · Cover early input, Bengali names, tab visibility, accessible names, transferred dates, clipboard failure and resort currency. Repeat desktop and narrow WebKit.
- Sweep [every remaining row](../sections/README.md) including [platform](platform.md) and [marketing](marketing.md). Keep a row open if only navigation, API reads or mocked delivery passed.

## Exit evidence

For each ID attach changed paths, failing and passing test output, before and after persisted values, UI evidence with synthetic data, cleanup, remaining dependencies and rollback. Run the affected suites, then full API and web tests, Playwright, design ratchet and release build on a clean migrated database. Compare with [baseline](../sections/runs.md). Treat timeouts, skipped dependencies and unexpected warnings separately. Preserve QA backups and reconcile existing affected rows before proposing any correction to the owner. Require a new release decision after retest.
