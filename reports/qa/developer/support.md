# GU-03 | Restore staff replies and ticket state

Read [evidence](../2026-12-19-guest-support-qa.md) and [shared rules](README.md). Start with T01. Do not use external provider credentials.

## T01 | P0 persistence

1. Add apps/api/tests/integration/ticket-replies.test.ts with a synthetic WEB ticket for each allowed role. POST a reply and require 201, authenticated sender, correct parent, exactly one stored row, list count one and ordered detail after reload. Capture a redacted ORM error before changing code.
2. Compare apps/api/src/routes/tickets.ts with packages/database/src/index.ts and packages/database/prisma/schema.prisma. If tenantId injection is confirmed, register ChatMessage in RELATION_OWNED using relation ticket, foreignKey ticketId and parent supportTicket. Check every scoped read and mutation through the parent. Keep tenant validation on both sender and ticket. No schema migration expected for this step.
3. Test two isolated fixture tenants. Require inaccessible foreign records and unchanged counts. Re-run CRM relation and tenant suites. Check Enter, Send and pending double submission in apps/web/src/app/(dashboard)/dashboard/support/page.tsx. Preserve drafts on failure and invalidate list and thread on success.

## T02–04 | P1 state and usability

- Centralize validated transitions. Resolve sets resolvedAt once. Explicit reopen clears it. Assign an active same-resort team member without silently reopening. Reject conflicting transitions atomically with 409. Use a current-state predicate for concurrent resolve and reply.
- Trim and bound replies. Return field-level 400 for blank input and 409 for a closed thread. Reject unknown status and category before ORM calls. Verify no writes on refusal.
- Add a permission-aware Reopen control with focus return. Expose intended manual creation and assignment through apps/web/src/lib/api.ts and ModalShell. Show failure separately from empty results. Test all status filters, more than one page, keyboard, mobile and a draft when switching between two threads.

## T05 | Delivery and release

In apps/api/src/services/ticketChannels.ts and routes/ticketWebhooks.ts distinguish stored, queued, delivered and failed. Use fake adapters for accepted, rejected, delayed and duplicate events. If no durable job exists, add an additive outbox keyed by message and channel, written with the reply. Retry idempotently and reconcile uncertain sends. Keep external dispatch off in QA.

Add apps/web/tests/e2e/support.spec.ts to CI. Require three-role desktop/mobile readback and a synthetic guest receiving exactly one reply. Preserve messages and pending jobs during rollback. Pause sends and show an unavailable notice if persistence fails.
