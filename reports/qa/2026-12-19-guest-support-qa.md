# GU-03 | Guest Support and Tickets | 19 December 2026

**Hetzner follow-up · failed.** [Role test](sections/role-flows.test.ts.txt) created a HIGH OPEN complaint (201). Owner, Manager and Receptionist replies each returned 500. Each detail read returned 200 with zero messages. See [repair steps](developer/support.md).

**NO-GO for guest chat.** Staff replies failed on every tested role. The inbox and status changes work independently of sending.

[Developer instructions](developer/support.md) · [QA inventory](2026-12-15-master-feature-inventory-and-part-test-plan.md)

## Reproduce on synthetic data

Use the isolated Professional demo. Sign in through /try. As each role create a fresh REQUEST via POST /api/tickets with title, description and default WEB source. Reload /dashboard/support, select the new row, click Start and type a short message. Run Enter and Send on separate tickets. Inspect the messages request, fresh detail GET and stored child count.

| Role and viewport | Creation | Enter | Send | Resolve, read back | Assign after resolution |
|---|---|---|---|---|---|
| Owner Chromium 1280×840 | 201 twice | Reply absent after 7s | 500 | RESOLVED, zero messages | 200, IN_PROGRESS with resolvedAt |
| Manager Chromium 1280×840 | 201 twice | Reply absent after 7s | 500 | RESOLVED, zero messages | Same |
| Receptionist WebKit 390×840 | 201 twice | Reply absent after 7s | 500 | RESOLVED, zero messages | Same |

Database readback found six tickets with zero chat rows. Three were IN_PROGRESS after Start. Three were CLOSED after an explicit status PATCH. All six synthetic tickets were removed by exact identifier, tenant and empty-history checks. No customer ticket or external channel was used.

## Findings

1. **T01 Critical.** Send returns 500 and stores nothing. ChatMessage lacks tenantId. The scoped create extension injects tenantId unless a model is registered as relation-owned. ChatMessage is absent there. This is the leading explanation pending a server trace or regression proof.
2. **T02 Major.** Resolved view says “reopen to reply” with zero Reopen buttons on all three runs. Assignment changes status back to IN_PROGRESS with a stale resolution time.
3. **T03 Major.** Direct replies to resolved WEB tickets and whitespace posts on closed tickets returned 500. Retest independently after T01. Source checks message length before trimming and lacks a ticket-state guard. The observed errors do not establish successful writes.
4. **T04 Workflow gap.** The support page lists filters and Channels. Create and Assign exist in the API but have no corresponding page actions in the reviewed source. List requests omit page controls. Confirm intended operator workflow.
5. **T05 Delivery risk.** Channel forwarding runs asynchronously after the message write. HTTP 201 alone cannot certify delivery. Provider outcomes remain unverified.

No whole-page overflow in the resolved view. Narrow WebKit is an emulation. Pending checks include guest-originated inbound chat, concurrent staff, reconnect, keyboard focus, pagination, Telegram and WhatsApp sandbox delivery. No app fix applied.
