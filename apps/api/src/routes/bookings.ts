import type { FastifyInstance } from 'fastify';
import { z } from 'zod';
import { prisma, Prisma } from '@resort-pro/database';
import { requireAuth, requireRole } from '../middleware/auth';
import { ok, paginated, parsePageParams, validate } from '../utils/response';
import { generateConfirmationNo, calculateNights } from '../utils/booking';
import { parseStayDates } from '../utils/stay-dates';
import { sendEmail } from '../services/email';
import { deliveryVerdict } from '../utils/delivery';
import {
  sendBookingConfirmation,
  sendCheckoutEmail,
  sendCancellationEmail,
  trackGuestEmail,
} from '../utils/guest-emails';
import { awardCheckoutPoints } from '../services/loyalty';
import { syncCalendarsForRoom } from '../jobs/ical-sync';
import { createGuestPaymentLink } from './billing';
import { resolveRate } from './ratePlans';
import { findReturningGuestId } from '../utils/guest-lookup';
import { bill } from '../services/billing';
import { quoteStayTime, type StayTimeQuote } from '../services/stay-time-policy';
import { startOfTenantDay } from '../utils/tenant-day';
import { round2 } from '../services/billing';
import { resolveTenantEntitlement } from '../utils/entitlement';
import { createAdminNotification } from '../utils/notifications';
import { nextDocumentNumber } from '../utils/sequence';
import { lockBookingInvoice } from '../utils/invoice-lock';
import type { JwtPayload } from '@resort-pro/types';
import { matchAllTerms } from '../utils/search-terms';
import { notifyBookingConfirmed } from '../services/guest-notifications';
import { enrollOnBookingConfirmed, enrollOnCheckIn } from '../services/automation';

/** Existing booking payment-status rule, shared by both payment paths. */
function paymentStatusAfterPayment(newPaid: number, totalAmount: number): 'PAID' | 'PARTIAL' {
  return newPaid >= totalAmount ? 'PAID' : 'PARTIAL';
}

/* ── Auto-create invoice when a booking is confirmed ────────────────────── */
/**
 * Exported because it is one of the two writers of a booking's invoice, and
 * the test that proves they cannot both write has to drive this one directly:
 * the routes fire it and forget it, so there is nothing to await from outside.
 */
export async function autoCreateInvoice(bookingId: string, tenantId: string) {
  try {
    // Skip if invoice already exists
    const existing = await prisma.invoice.findFirst({ where: { bookingId } });
    if (existing) return;

    const booking = await prisma.booking.findUniqueOrThrow({
      where: { id: bookingId },
      include: {
        guest: true, room: true,
        invoiceExtras: true,
        bookingPackages: { include: { package: true } },
      },
    });
    const tenant = await prisma.tenant.findUniqueOrThrow({ where: { id: tenantId } });

    const nights = Math.max(1, Math.ceil(
      (new Date(booking.checkOut).getTime() - new Date(booking.checkIn).getTime()) / (1000 * 60 * 60 * 24)
    ));

    const lineItems: { description: string; category: string; quantity: number; unitPrice: number; total: number }[] = [
      {
        description: `${booking.room.name} — ${nights} night${nights > 1 ? 's' : ''} (${new Date(booking.checkIn).toLocaleDateString()} → ${new Date(booking.checkOut).toLocaleDateString()})`,
        category: 'ROOM',
        quantity: nights,
        // What the booking was actually priced at, after any rate plan, staff
        // override or discount — not the room's rate card.
        unitPrice: Number(booking.totalAmount) / nights,
        total: Number(booking.totalAmount),
      },
    ];

    booking.invoiceExtras.forEach(e => {
      const amt = Number(e.amount);
      lineItems.push({ description: e.description, category: 'SERVICE', quantity: e.quantity, unitPrice: amt, total: e.quantity * amt });
    });
    booking.bookingPackages.forEach(bp => {
      lineItems.push({ description: bp.package.name, category: 'SERVICE', quantity: 1, unitPrice: bp.price, total: bp.price });
    });

    const taxRate  = tenant.taxRate ?? 0;
    const subtotal = lineItems.reduce((s, i) => s + i.total, 0);
    const taxAmt   = Math.round(subtotal * (taxRate / 100) * 100) / 100;
    const total    = subtotal + taxAmt;

    // Generate invoice number — atomic per-tenant counter, tenant code baked
    // into the string itself. See utils/sequence.ts for why the previous
    // findFirst/orderBy:desc approach could collide across tenants.
    const invoiceNumber = await nextDocumentNumber(tenantId, tenant.slug, 'INV');

    // Written under the booking's invoice lock, not straight in. This runs
    // fire-and-forget while the front desk is already working on the same
    // booking, so the check that ran at the top of this function is stale by
    // now — a check-out may have invoiced the stay itself in the meantime, and
    // inserting over it is what used to abort the check-out's transaction and
    // answer the desk a 500. See utils/invoice-lock.ts.
    await prisma.$transaction(async (tx) => {
      await lockBookingInvoice(tx, bookingId);
      const raced = await tx.invoice.findFirst({ where: { bookingId }, select: { id: true } });
      if (raced) return;

      await tx.invoice.create({
        data: {
          invoiceNumber, tenantId, bookingId,
          guestName:  `${booking.guest.firstName} ${booking.guest.lastName}`,
          guestEmail: booking.guest.email ?? undefined,
          guestPhone: booking.guest.phone ?? undefined,
          status: 'DRAFT',
          subtotal, taxRate, taxAmount: taxAmt, discountAmt: 0, total,
          items: { create: lineItems as any },
        },
      });
    });
  } catch (err) {
    // Booking creation must not fail because of this — but don't let the
    // failure disappear silently either. Record it so someone actually
    // notices a confirmed booking is missing its invoice.
    await createAdminNotification({
      type: 'invoice_creation_failed',
      title: 'Auto invoice creation failed',
      message: `Booking ${bookingId} (tenant ${tenantId}) was confirmed but its invoice could not be auto-created: ${err instanceof Error ? err.message : String(err)}`,
      metadata: { bookingId, tenantId },
      linkPath: `/bookings/${bookingId}`,
    }).catch(() => {});
  }
}

const createBookingSchema = z.object({
  roomId: z.string().uuid(),
  guestId: z.string().uuid().optional(),
  // Shape only; the dates themselves are checked by parseStayDates in the
  // handler, because a regex cannot tell February from its 31st.
  checkIn: z.string().min(1),
  checkOut: z.string().min(1),
  adults: z.number().int().min(1).default(1),
  children: z.number().int().min(0).default(0),
  specialRequests: z.string().optional(),
  notes: z.string().optional(),
  source: z.enum(['DIRECT', 'WALK_IN', 'PHONE', 'OTA', 'ONLINE']).default('DIRECT'),
  skipEmail: z.boolean().optional().default(false),
  autoCheckIn: z.boolean().optional().default(false),
  paymentMethod: z.enum(['CASH', 'CARD', 'BANK_TRANSFER', 'ONLINE']).optional(),
  // Walk-in guest fields (when guestId not provided)
  guestFirstName: z.string().optional(),
  guestLastName: z.string().optional(),
  guestEmail: z.string().email().optional(),
  guestPhone: z.string().optional(),
  corporateAccountId: z.string().uuid().optional(), // bill to company instead of guest
});

/**
 * The granted hour as the resort reads it, for the invoice line. Rendering it
 * in server time would print an hour the guest never agreed to.
 */
function formatTenantTime(at: Date, quote: StayTimeQuote): string {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: quote.timezone,
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(at);
}

export async function bookingRoutes(app: FastifyInstance) {
  // GET /api/bookings
  app.get('/', {
    schema: {
      tags: ['bookings'],
      summary: 'List all bookings',
      security: [{ bearerAuth: [] }],
    },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request) => {
      const { db } = request;
      const query = request.query as {
        page?: number; limit?: number; status?: string;
        search?: string; dateFrom?: string; dateTo?: string;
      };
      const { page, limit, skip } = parsePageParams(query);

      const where: Record<string, unknown> = {
        ...(query.status && { status: query.status }),
        // Date range filter — matches bookings that overlap the selected window
        ...(query.dateFrom || query.dateTo ? {
          AND: [
            ...(query.dateFrom ? [{ checkOut: { gte: new Date(query.dateFrom) } }] : []),
            ...(query.dateTo   ? [{ checkIn:  { lte: new Date(query.dateTo + 'T23:59:59Z') } }] : []),
          ],
        } : {}),
        // Every word must match some field, so a full guest name works —
        // with one `contains` per field, "Karim Hossain" matched nothing.
        ...(matchAllTerms(query.search, [
          'confirmationNo', 'guest.firstName', 'guest.lastName', 'guest.email', 'guest.phone',
        ]) ?? {}),
      };

      const [bookings, total] = await Promise.all([
        db.booking.findMany({
          where,
          skip,
          take: limit,
          orderBy: { createdAt: 'desc' },
          include: {
            guest: { select: { id: true, firstName: true, lastName: true, email: true, phone: true } },
            room: { select: { number: true, name: true, type: true } },
            payments: { select: { amount: true, method: true, status: true, processedAt: true } },
          },
        }),
        db.booking.count({ where }),
      ]);

      return paginated(bookings, total, page, limit);
    },
  });

  // GET /api/bookings/calendar
  app.get('/calendar', {
    schema: { tags: ['bookings'], summary: 'Get booking calendar view', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request) => {
      const { db } = request;
      const { month, year } = request.query as { month?: string; year?: string };

      const targetYear = Number(year) || new Date().getFullYear();
      const targetMonth = Number(month) || new Date().getMonth() + 1;

      const start = new Date(targetYear, targetMonth - 1, 1);
      const end = new Date(targetYear, targetMonth, 0);

      const bookings = await db.booking.findMany({
        where: {
          status: { notIn: ['CANCELLED', 'NO_SHOW'] },
          OR: [
            { checkIn: { gte: start, lte: end } },
            { checkOut: { gte: start, lte: end } },
            { checkIn: { lte: start }, checkOut: { gte: end } },
          ],
        },
        include: {
          guest: { select: { firstName: true, lastName: true } },
          room: { select: { number: true, name: true, type: true } },
        },
      });

      return ok(bookings);
    },
  });

  // GET /api/bookings/gantt?from=YYYY-MM-DD&to=YYYY-MM-DD  (Gantt / room-grid view)
  app.get('/gantt', {
    schema: { tags: ['bookings'], summary: 'Gantt calendar — rooms × dates', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request) => {
      const { db } = request;
      const { from, to } = request.query as { from?: string; to?: string };

      const start = from ? new Date(from) : (() => {
        const d = new Date(); d.setDate(d.getDate() - d.getDay() + 1); d.setHours(0,0,0,0); return d;
      })();
      const end = to ? new Date(to) : new Date(start.getTime() + 29 * 86_400_000);
      end.setHours(23, 59, 59, 999);

      // All active rooms for this tenant
      const rooms = await db.room.findMany({
        where: { isActive: true },
        orderBy: [{ floor: 'asc' }, { number: 'asc' }],
        select: {
          id: true, number: true, name: true, type: true,
          status: true, floor: true, basePrice: true, maxOccupancy: true,
        },
      });

      // All overlapping bookings in range
      const bookings = await db.booking.findMany({
        where: {
          status: { notIn: ['CANCELLED', 'NO_SHOW'] },
          OR: [
            { checkIn: { gte: start, lte: end } },
            { checkOut: { gte: start, lte: end } },
            { checkIn: { lte: start }, checkOut: { gte: end } },
          ],
        },
        include: {
          guest: { select: { id: true, firstName: true, lastName: true } },
        },
        orderBy: { checkIn: 'asc' },
      });

      // Group bookings by roomId
      const bookingsByRoom = new Map<string, typeof bookings>();
      for (const b of bookings) {
        if (!bookingsByRoom.has(b.roomId)) bookingsByRoom.set(b.roomId, []);
        bookingsByRoom.get(b.roomId)!.push(b);
      }

      const result = rooms.map(room => ({
        ...room,
        bookings: (bookingsByRoom.get(room.id) ?? []).map(b => ({
          id: b.id,
          confirmationNumber: (b as any).confirmationNo,
          guestName: `${b.guest.firstName} ${b.guest.lastName}`,
          guestId: b.guest.id,
          checkIn: b.checkIn.toISOString().slice(0, 10),
          checkOut: b.checkOut.toISOString().slice(0, 10),
          nights: Math.ceil((b.checkOut.getTime() - b.checkIn.getTime()) / 86_400_000),
          status: b.status,
          totalAmount: b.totalAmount,
          adults: b.adults,
          children: b.children,
        })),
      }));

      // Build date array for the header
      const dates: string[] = [];
      const cursor = new Date(start);
      while (cursor <= end) {
        dates.push(cursor.toISOString().slice(0, 10));
        cursor.setDate(cursor.getDate() + 1);
      }

      return ok({ rooms: result, dates, from: start.toISOString().slice(0, 10), to: end.toISOString().slice(0, 10) });
    },
  });

  // GET /api/bookings/in-house?q=  — who is staying here right now.
  //
  // Backs the restaurant's "charge to the room" picker. The order-taker is
  // asking one question — which stay is this food for — and the answer is only
  // ever a guest who is currently checked in, never the resort's whole guest
  // list. Rooms come first in the search because a waiter knows the room
  // number and not the spelling of the guest's name.
  app.get('/in-house', {
    schema: { tags: ['bookings'], summary: 'Find a stay that is currently checked in', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request) => {
      const { db } = request;
      const { q } = request.query as { q?: string };
      const search = q?.trim() ?? '';

      const match = (): Prisma.BookingWhereInput | undefined => {
        if (!search) return undefined;
        const terms = search.split(/\s+/);
        const or: Prisma.BookingWhereInput[] = [
          { room: { number: { contains: search, mode: 'insensitive' } } },
          { confirmationNo: { contains: search, mode: 'insensitive' } },
          { guest: { firstName: { contains: search, mode: 'insensitive' } } },
          { guest: { lastName: { contains: search, mode: 'insensitive' } } },
        ];
        // "Karim Hossain" matches neither name field on its own.
        if (terms.length > 1) {
          or.push({
            guest: {
              firstName: { contains: terms[0], mode: 'insensitive' },
              lastName: { contains: terms[terms.length - 1], mode: 'insensitive' },
            },
          });
        }
        return { OR: or };
      };

      const stays = await db.booking.findMany({
        where: { status: 'CHECKED_IN', ...match() },
        // Deliberately narrow: the restaurant needs to identify a stay, not to
        // read the guest's contact details or what the room is costing.
        select: {
          id: true,
          confirmationNo: true,
          checkOut: true,
          room: { select: { id: true, number: true, name: true } },
          guest: { select: { id: true, firstName: true, lastName: true } },
        },
        orderBy: { room: { number: 'asc' } },
        take: 25,
      });

      return ok(stays);
    },
  });

  // GET /api/bookings/:id
  app.get('/:id', {
    schema: { tags: ['bookings'], summary: 'Get booking by ID', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { id } = request.params as { id: string };

      const booking = await db.booking.findFirst({
        where: { id },
        include: {
          guest: true,
          room: true,
          payments: true,
          foodOrders: { include: { items: { include: { menuItem: true } } } },
          supportTickets: true,
        },
      });

      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });
      return ok(booking);
    },
  });

  // POST /api/bookings
  app.post('/', {
    schema: { tags: ['bookings'], summary: 'Create a new booking', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId, sub: staffId } = request.user as JwtPayload;
      const body = createBookingSchema.parse(request.body);

      const dates = parseStayDates(body);
      if (!dates.ok) {
        return reply.status(400).send({ success: false, error: dates.error, code: dates.code });
      }
      const { checkIn: checkInDate, checkOut: checkOutDate } = dates;

      // Check room exists and belongs to tenant
      const room = await db.room.findFirst({ where: { id: body.roomId, isActive: true } });
      if (!room) return reply.status(404).send({ success: false, error: 'Room not found' });

      // Layer 1: sync-before-book — if room has external iCal feeds, refresh them NOW
      // before checking availability so we have the latest data from OTAs.
      // Rooms with no external calendars skip this entirely (zero overhead).
      const externalCalendars = await db.externalCalendar.findMany({
        where: { roomId: body.roomId, isActive: true },
      });
      if (externalCalendars.length > 0) {
        await syncCalendarsForRoom(body.roomId, externalCalendars);
      }

      // ── Atomic: conflict-check + create inside a serializable transaction ──
      // Serializable isolation prevents two concurrent requests from booking
      // the same room for overlapping dates (read-then-write race condition).
      let booking: Awaited<ReturnType<typeof prisma.booking.findFirst>> & object;
      const now = new Date();
      const nights = calculateNights(checkInDate, checkOutDate);
      // Use the best-matching rate plan for this room/date range if one
      // applies (seasonal, weekend, promo, etc.) — resolved night by night,
      // so a stay crossing a plan's date/day boundary is priced correctly
      // per night, not off whichever plan matched check-in alone. Falls
      // back to the room's plain nightly price for any/all nights with no
      // matching plan.
      const rate = await resolveRate(tenantId, body.roomId, checkInDate, checkOutDate, Number(room.basePrice));
      const totalAmount = rate?.totalPrice ?? Number(room.basePrice) * nights;

      // Resolve or validate guest before entering transaction
      if (!body.guestId && (!body.guestFirstName || !body.guestLastName)) {
        return reply.status(400).send({ success: false, error: 'Guest name is required for walk-in bookings' });
      }

      // A walk-in booked from this route gets the same returning-guest
      // matching as the front desk's own route. Email is the stronger signal
      // and still wins, but walk-ins rarely give one — the phone number is
      // what they actually hand over, so without this the regular is filed as
      // a stranger here even though the front desk would have recognised them.
      // Read outside the transaction deliberately: it is a lookup, not an
      // invariant, and losing the race only recreates today's duplicate.
      const matchedGuestId = body.guestId || body.guestEmail
        ? undefined
        : await findReturningGuestId(
            tenantId,
            body.guestPhone,
            `${body.guestFirstName} ${body.guestLastName}`,
          );

      try {
        booking = await prisma.$transaction(async (tx) => {
          // 1. Conflict check (inside transaction — reads are now serialized)
          const conflict = await tx.booking.findFirst({
            where: {
              tenantId,
              roomId: body.roomId,
              status: { in: ['CONFIRMED', 'CHECKED_IN', 'PENDING'] },
              checkIn: { lt: checkOutDate },
              checkOut: { gt: checkInDate },
            },
          });
          if (conflict) {
            const reason = conflict.externalSource
              ? `Room is already booked via ${conflict.externalSource} for these dates`
              : 'Room is not available for the selected dates';
            throw Object.assign(new Error(reason), { statusCode: 409 });
          }

          // 2. Resolve or create guest
          let guestId = body.guestId;
          if (!guestId) {
            const email = body.guestEmail ?? `walkin-${Date.now()}@resortpro.local`;
            const existing = body.guestEmail
              ? await tx.guest.findFirst({ where: { tenantId, email } })
              : matchedGuestId
                ? await tx.guest.findFirst({ where: { id: matchedGuestId, tenantId } })
                : null;
            const guest = existing ?? await tx.guest.create({
              data: {
                tenantId,
                firstName: body.guestFirstName!,
                lastName: body.guestLastName!,
                email,
                phone: body.guestPhone,
              },
            });
            guestId = guest.id;
          }

          // 3. Create booking
          const newBooking = await tx.booking.create({
            data: {
              tenantId,
              roomId: body.roomId,
              guestId,
              checkIn: checkInDate,
              checkOut: checkOutDate,
              adults: body.adults,
              children: body.children,
              totalAmount,
              specialRequests: body.specialRequests,
              notes: body.notes,
              confirmationNo: generateConfirmationNo(),
              status: body.autoCheckIn ? 'CHECKED_IN' : 'CONFIRMED',
              source: body.source,
              actualCheckIn: body.autoCheckIn ? now : undefined,
              corporateAccountId: body.corporateAccountId,
            },
            include: {
              guest: { select: { firstName: true, lastName: true, email: true } },
              room: { select: { number: true, name: true } },
            },
          });

          // 4. If auto check-in, mark room OCCUPIED inside same transaction
          if (body.autoCheckIn) {
            await tx.room.update({ where: { id: body.roomId }, data: { status: 'OCCUPIED' } });
          }

          // 5. Record initial payment if provided (cash/card/bank)
          if (body.paymentMethod && body.paymentMethod !== 'ONLINE') {
            await tx.payment.create({
              data: {
                tenantId,
                bookingId: newBooking.id,
                amount: totalAmount,
                method: (body.paymentMethod as string) === 'CREDIT_CARD' ? 'CARD' : body.paymentMethod as 'CASH' | 'BANK_TRANSFER' | 'CARD',
                status: 'PAID',
                processedAt: now,
              },
            });
            await tx.booking.update({
              where: { id: newBooking.id },
              data: { paidAmount: totalAmount, paymentStatus: 'PAID' },
            });
          }

          return newBooking;
        }, { isolationLevel: Prisma.TransactionIsolationLevel.Serializable });
      } catch (err: unknown) {
        const e = err as { statusCode?: number; message?: string; code?: string };
        if (e.statusCode === 409) {
          return reply.status(409).send({ success: false, error: e.message });
        }
        // Prisma serialization failure (P2034) — another transaction won the race
        if (e.code === 'P2034') {
          return reply.status(409).send({ success: false, error: 'Room is no longer available for these dates' });
        }
        throw err;
      }

      // Send confirmation email (skip for walk-in if opted out)
      // Email, SMS and WhatsApp, each at most once per booking. skipEmail only
      // stops the email. Fire-and-forget: it never throws.
      void notifyBookingConfirmed(booking.id, { email: !body.skipEmail });

      // Auto-generate invoice draft (fire-and-forget)
      autoCreateInvoice(booking.id, tenantId).catch(() => {});

      // CRM sequences waiting on this. The helper has existed for a long time
      // with no caller anywhere, so a BOOKING_CONFIRMED sequence sat ACTIVE and
      // enrolled nobody (CRM QA finding 010). Fire-and-forget: a booking does
      // not fail because a marketing sequence did.
      enrollOnBookingConfirmed(tenantId, booking.id)
        .catch((e) => console.error('[crm] booking-confirmed enrolment failed:', e?.message));

      // A walk-in is created already checked in, so the check-in sequence fires
      // here too — the guest has arrived, which is what that trigger means.
      if (body.autoCheckIn) {
        enrollOnCheckIn(tenantId, booking.id)
          .catch((e) => console.error('[crm] check-in enrolment failed:', e?.message));
      }

      return reply.status(201).send(ok(booking, 'Booking created'));
    },
  });

  // GET /api/bookings/:id/bill — what this stay currently owes
  //
  // The single billing calculation (see plan/billing-contract.md). Read-only:
  // it changes nothing, it is safe to poll, and it is what the front desk,
  // the invoice page and the guest email will all read so they stop
  // disagreeing about the same stay.
  app.get('/:id/bill', {
    schema: { tags: ['bookings'], summary: 'Current bill for a booking', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      try {
        return reply.send(ok(await bill(tenantId, id), 'Bill'));
      } catch {
        // bill() uses findFirstOrThrow scoped to the tenant, so a miss is
        // either a bad id or another tenant's booking — same answer either way.
        return reply.status(404).send({ success: false, error: 'Booking not found' });
      }
    },
  });

  // GET /api/bookings/:id/stay-time?kind=EARLY_CHECKIN|LATE_CHECKOUT&at=<ISO>
  //
  // What the desk may offer: whether the room can be handed over at that hour
  // at all, and only then what it would cost. Read-only — granting is a
  // separate, audited act.
  app.get('/:id/stay-time', {
    schema: { tags: ['bookings'], summary: 'Quote an early check-in or late checkout', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      const query = request.query as { kind?: string; at?: string };

      const parsed = z.object({
        kind: z.enum(['EARLY_CHECKIN', 'LATE_CHECKOUT']),
        at: z.string().datetime({ offset: true }).optional(),
      }).safeParse(query);
      if (!parsed.success) {
        return reply.status(400).send({
          success: false,
          error: 'kind must be EARLY_CHECKIN or LATE_CHECKOUT, and at must be an ISO instant',
        });
      }
      const { kind } = parsed.data;
      const at = parsed.data.at ? new Date(parsed.data.at) : new Date();

      // Rollout flag: a resort that has not been given the feature sees no
      // change at all, not an empty panel. See the plan's §12.
      const entitlement = await resolveTenantEntitlement(tenantId);
      if (!entitlement.flags.stay_time_policy) {
        return reply.status(403).send({
          success: false,
          error: 'This feature requires a higher plan.',
          code: 'PLAN_UPGRADE_REQUIRED',
          upgradeRequired: true,
        });
      }

      const booking = await request.db.booking.findFirst({ where: { id }, select: { status: true } });
      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });

      // Quoting an early arrival for a guest who has left, or a late departure
      // for one who never came, is a question with no sensible answer.
      const allowed = kind === 'EARLY_CHECKIN'
        ? ['CONFIRMED', 'PENDING']
        : ['CHECKED_IN'];
      if (!allowed.includes(booking.status)) {
        return reply.status(400).send({
          success: false,
          error: kind === 'EARLY_CHECKIN'
            ? 'Only a guest who has not checked in yet can arrive early'
            : 'Only a guest who is checked in can leave late',
        });
      }

      return reply.send(ok(await quoteStayTime(tenantId, id, { kind, at }), 'Stay time quote'));
    },
  });

  // POST /api/bookings/:id/stay-time  — grant an early arrival or late departure
  //
  // The quote above says what may be offered; this is the act of offering it,
  // and it moves money. Every path through it leaves a record of what was
  // quoted, what was given away, and who decided.
  app.post('/:id/stay-time', {
    schema: { tags: ['bookings'], summary: 'Grant an early check-in or late checkout', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { tenantId, sub: actorId, role } = request.user as JwtPayload;
      const { id } = request.params as { id: string };

      const parsed = z.object({
        kind: z.enum(['EARLY_CHECKIN', 'LATE_CHECKOUT']),
        at: z.string().datetime({ offset: true }),
        waive: z.boolean().optional(),
        supersede: z.boolean().optional(),
        reason: z.string().max(500).optional(),
      }).safeParse(request.body);
      if (!parsed.success) {
        return reply.status(400).send({
          success: false,
          error: 'kind, and an ISO instant in at, are required',
        });
      }
      const { kind, waive, supersede, reason } = parsed.data;
      const at = new Date(parsed.data.at);

      const entitlement = await resolveTenantEntitlement(tenantId);
      if (!entitlement.flags.stay_time_policy) {
        return reply.status(403).send({
          success: false, error: 'This feature requires a higher plan.',
          code: 'PLAN_UPGRADE_REQUIRED', upgradeRequired: true,
        });
      }

      const policy = await request.db.stayTimePolicy.findFirst({ where: {} });
      if (!policy?.enabled) {
        // Advisory mode: the desk sees the timing and decides by hand. There is
        // no fee to record, so there is no grant to make.
        return reply.status(400).send({
          success: false,
          error: 'Turn on the early check-in and late checkout policy before recording grants',
        });
      }

      const quote = await quoteStayTime(tenantId, id, { kind, at }).catch((err) => {
        if ((err as { statusCode?: number }).statusCode === 404) return null;
        throw err;
      });
      if (!quote) return reply.status(404).send({ success: false, error: 'Booking not found' });

      const isManager = role === 'OWNER' || role === 'MANAGER';

      // Handing over a room the availability check says cannot be handed over
      // is a decision outside the policy, not a discount on it.
      if (!quote.available) {
        if (!isManager) {
          return reply.status(403).send({
            success: false,
            error: `Only a manager can grant this — ${quote.blockers.map((b) => b.detail).join('; ')}`,
          });
        }
        if (!reason?.trim()) {
          return reply.status(400).send({
            success: false,
            error: `Give a reason for granting this anyway — ${quote.blockers.map((b) => b.detail).join('; ')}`,
          });
        }
      }

      if (waive && quote.quotedFee > 0) {
        if (!isManager && policy.waiverRequiresManager) {
          return reply.status(403).send({ success: false, error: 'Only a manager can waive this fee' });
        }
        if (!reason?.trim()) {
          return reply.status(400).send({ success: false, error: 'Give a reason for waiving the fee' });
        }
      }

      const waivedAmount = waive ? quote.quotedFee : 0;
      const chargedFee = round2(quote.quotedFee - waivedAmount);

      // Replacing a grant that has already been billed would take money back
      // out of a frozen invoice. Corrections after checkout are adjustments.
      const finalized = await request.db.invoice.findFirst({
        where: { bookingId: id, finalizedAt: { not: null } }, select: { id: true },
      });

      try {
        const grant = await prisma.$transaction(async (tx) => {
          const live = await tx.stayTimeGrant.findFirst({
            where: { tenantId, bookingId: id, kind, activeKey: 'ACTIVE' },
          });
          if (live) {
            if (!supersede) {
              throw Object.assign(
                new Error('This stay already has a live grant of that kind'),
                { statusCode: 409 },
              );
            }
            if (!reason?.trim()) {
              throw Object.assign(
                new Error('Give a reason for replacing the grant already on this stay'),
                { statusCode: 400 },
              );
            }
            if (finalized) {
              throw Object.assign(
                new Error('This stay has already been billed — correct it with an adjustment instead'),
                { statusCode: 409 },
              );
            }

            // The earlier grant is voided, never overwritten: its band, its
            // quote and who approved it stay readable. activeKey moves off
            // 'ACTIVE' so the unique index lets the replacement in.
            await tx.stayTimeGrant.update({
              where: { id: live.id },
              data: { voidedAt: new Date(), voidedBy: actorId, activeKey: live.id },
            });
            if (live.invoiceExtraId) {
              await tx.invoiceExtra.deleteMany({ where: { id: live.invoiceExtraId, tenantId } });
            }
            if (live.chargedFee > 0) {
              await tx.billingAudit.create({
                data: {
                  tenantId, bookingId: id,
                  action: 'VOID', amount: -live.chargedFee,
                  reason: reason.trim(), actorId,
                  metadata: { stayTimeGrantId: live.id, kind, replacedBy: 'pending' },
                },
              });
            }
          }

          // The fee is an InvoiceExtra and reaches the guest through bill(),
          // which is the only thing allowed to add up a stay.
          const extra = chargedFee > 0
            ? await tx.invoiceExtra.create({
                data: {
                  tenantId, bookingId: id,
                  description: `${kind === 'EARLY_CHECKIN' ? 'Early check-in' : 'Late checkout'} (${formatTenantTime(at, quote)}, ${quote.band?.toLowerCase()} day)`,
                  amount: chargedFee, quantity: 1,
                },
              })
            : null;

          const created = await tx.stayTimeGrant.create({
            data: {
              tenantId, bookingId: id, kind,
              requestedFor: at, approvedFor: at,
              policyBand: quote.band ?? 'FREE',
              quotedFee: quote.quotedFee,
              waivedAmount, chargedFee,
              invoiceExtraId: extra?.id ?? null,
              overrideReason: quote.available ? null : reason!.trim(),
              approvedBy: actorId,
            },
          });

          // Waived revenue has to be reportable, and attributable.
          if (waivedAmount > 0) {
            await tx.billingAudit.create({
              data: {
                tenantId, bookingId: id,
                action: 'WAIVE', amount: -waivedAmount,
                reason: reason?.trim() || null, actorId,
                metadata: { stayTimeGrantId: created.id, kind, band: quote.band, quotedFee: quote.quotedFee },
              },
            });
          }

          // A room released at 17:00 is not overdue at 11:00. Left alone, every
          // late checkout puts a false arrear on the housekeeping board.
          // scheduledDate is a calendar date and cannot carry the hour, which
          // is what notBefore is for.
          if (kind === 'LATE_CHECKOUT') {
            await tx.housekeepingTask.updateMany({
              where: {
                tenantId, roomId: quote.room.id, type: 'CHECKOUT',
                status: { in: ['PENDING', 'IN_PROGRESS'] },
              },
              data: { notBefore: at, scheduledDate: startOfTenantDay(at, quote.timezone) },
            });
          }

          return created;
        });

        return reply.status(201).send(ok({ grant, quote }, 'Granted'));
      } catch (err) {
        const e = err as { statusCode?: number; message?: string; code?: string };
        if (e.statusCode === 400 || e.statusCode === 409) {
          return reply.status(e.statusCode).send({ success: false, error: e.message });
        }
        // Two grants racing: the unique index picks one, and the loser is told
        // what the winner already did.
        if (e.code === 'P2002') {
          return reply.status(409).send({
            success: false,
            error: 'This stay already has a live grant of that kind',
          });
        }
        throw err;
      }
    },
  });

  // PATCH /api/bookings/:id/check-in
  app.patch('/:id/check-in', {
    schema: { tags: ['bookings'], summary: 'Check in a guest', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { sub: checkedInByStaff, tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      const body = z.object({
        deposit:   z.number().optional(),
        roomNotes: z.string().optional(),
        roomId:    z.string().optional(), // override room assignment
      }).parse(request.body ?? {});

      const booking = await db.booking.findFirst({ where: { id } });
      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });
      if (booking.status !== 'CONFIRMED') {
        return reply.status(400).send({ success: false, error: 'Booking must be confirmed to check in' });
      }

      const roomId = body.roomId ?? booking.roomId;
      const now = new Date();

      /**
       * Checking a guest in writes two facts that have to agree: the booking
       * becomes CHECKED_IN and the room becomes OCCUPIED.
       *
       * These were three unordered statements in a `Promise.all`, each
       * committing on its own. That is what let a room's status drift away
       * from its guest: if the room write landed first and the booking write
       * last, anything that ran in between read a room that was not yet
       * occupied and acted on it — including `PATCH /rooms/:id/status`, whose
       * guard against overwriting an occupied room could see the booking still
       * CONFIRMED, write Available, and be overtaken. The pair is now one
       * transaction, in order, so no reader can see half of a check-in.
       * (Room Management QA 2026-10-28, RM-001.)
       *
       * `prisma` rather than `request.db` because the tenant extension does
       * not reach into a transaction, so the scope is written out here: the
       * booking was already fetched through the scoped client above, and the
       * room is matched on `tenantId` below.
       */
      let updated;
      try {
        updated = await prisma.$transaction(async (tx) => {
          const booking = await tx.booking.update({
            where: { id },
            data: {
              status:       'CHECKED_IN',
              actualCheckIn: now,
              checkedInBy:  checkedInByStaff,
              roomId,
              deposit:      body.deposit,
              roomNotes:    body.roomNotes,
            },
            include: {
              guest: { select: { id: true, firstName: true, lastName: true, email: true, phone: true } },
              room:  { select: { number: true, name: true, type: true } },
              payments: { select: { amount: true, method: true, status: true, processedAt: true } },
            },
          });

          // `updateMany` so a `roomId` override naming a room this tenant does
          // not have changes nothing and says so, instead of raising the
          // unscoped-update error this used to turn into a 500.
          const moved = await tx.room.updateMany({
            where: { id: roomId, tenantId },
            data:  { status: 'OCCUPIED' },
          });
          if (moved.count === 0) {
            throw Object.assign(new Error('Room not found'), { statusCode: 404 });
          }

          if (body.deposit) {
            await tx.payment.create({
              data: {
                tenantId,
                bookingId: id,
                amount:    body.deposit,
                method:    'CASH',
                status:    'PAID',
                processedAt: now,
                notes:     'Deposit collected at check-in',
              },
            });
          }

          return booking;
        });
      } catch (err: unknown) {
        const e = err as { statusCode?: number; message?: string };
        if (e.statusCode === 404) {
          return reply.status(404).send({ success: false, error: e.message });
        }
        throw err;
      }

      // The CHECK_IN trigger's actual moment. It was selectable in the UI and
      // accepted by the API with nothing anywhere to process it, so a sequence
      // built on it enrolled nobody (CRM QA finding 010).
      enrollOnCheckIn(tenantId, id)
        .catch((e) => console.error('[crm] check-in enrolment failed:', e?.message));

      return ok(updated, 'Guest checked in');
    },
  });

  // PATCH /api/bookings/:id/check-out
  app.patch('/:id/check-out', {
    schema: { tags: ['bookings'], summary: 'Check out a guest', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId, sub: checkedOutByStaff } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      const body = z.object({
        additionalPayment: z.number().optional(), // extra amount collected at checkout
        paymentMethod:     z.enum(['CASH', 'CARD', 'BANK_TRANSFER']).optional(),
      }).parse(request.body ?? {});

      const existing = await db.booking.findFirst({
        where: { id },
        include: { guest: { select: { firstName: true, lastName: true, email: true, phone: true } } },
      });
      if (!existing) return reply.status(404).send({ success: false, error: 'Booking not found' });
      if (existing.status !== 'CHECKED_IN') {
        return reply.status(409).send({ success: false, error: 'Guest must be checked in to check out' });
      }

      // An invoice number is minted outside the transaction because the counter
      // is its own sequence: a rolled-back checkout leaving a gap in the
      // numbering is harmless, two checkouts sharing a number is not.
      const priorInvoice = await db.invoice.findFirst({ where: { bookingId: id }, select: { id: true } });
      const tenant = await prisma.tenant.findUniqueOrThrow({ where: { id: tenantId }, select: { slug: true } });
      const reservedNumber = priorInvoice ? null : await nextDocumentNumber(tenantId, tenant.slug, 'INV');

      const now = new Date();
      const paid = body.additionalPayment && body.additionalPayment > 0 ? body.additionalPayment : 0;
      const method = (body.paymentMethod ?? 'CASH') as 'CASH' | 'CARD' | 'BANK_TRANSFER';

      let result: { billed: Awaited<ReturnType<typeof bill>>; booking: unknown };
      try {
        result = await prisma.$transaction(async (tx) => {
          // Compare-and-set: the status change is the lock. A second request —
          // a double-clicked button, a retry after a timeout — matches zero
          // rows and is rejected, so a guest can never be checked out twice or
          // charged twice for the same stay.
          const claimed = await tx.booking.updateMany({
            where: { id, tenantId, status: 'CHECKED_IN' },
            data: { status: 'CHECKED_OUT', actualCheckOut: now, checkedOutBy: checkedOutByStaff },
          });
          if (claimed.count === 0) {
            throw Object.assign(new Error('Guest must be checked in to check out'), { statusCode: 409 });
          }

          if (paid > 0) {
            // The status claim above holds the booking row lock. Use its current
            // paid amount and the same tenant currency that bill() reads.
            const settlement = await tx.booking.findUniqueOrThrow({
              where: { id },
              select: { paidAmount: true, totalAmount: true, tenant: { select: { currency: true } } },
            });
            const newPaid = Number(settlement.paidAmount) + paid;
            await tx.payment.create({
              data: { tenantId, bookingId: id, amount: paid, currency: settlement.tenant.currency, method, status: 'PAID', processedAt: now },
            });
            await tx.booking.update({ where: { id }, data: {
              paidAmount: { increment: paid }, paymentStatus: paymentStatusAfterPayment(newPaid, Number(settlement.totalAmount)),
            } });
          }

          // Priced inside the transaction, after the payment is recorded, so
          // the frozen invoice matches the money that actually changed hands.
          const billed = await bill(tenantId, id, tx);

          const status = (billed.balanceDue <= 0 ? 'PAID' : billed.paidAmount > 0 ? 'PARTIAL' : 'SENT') as 'PAID' | 'PARTIAL' | 'SENT';
          const totals = {
            status, finalizedAt: now, finalizedBy: checkedOutByStaff,
            subtotal: billed.subtotal, taxRate: billed.taxRate, taxAmount: billed.taxAmount,
            total: billed.grandTotal, paidAmount: billed.paidAmount,
          };

          // Held until this transaction ends, and taken here rather than at the
          // top so that pricing the stay does not keep a background draft
          // waiting. All it has to cover is deciding this booking's invoice and
          // writing it, which is the step that was racing.
          await lockBookingInvoice(tx, id);

          // `priorInvoice` was read before this transaction opened, because the
          // invoice number has to be minted outside it. Everything since — the
          // claim, the payment, pricing the stay — is time in which
          // autoCreateInvoice, fired and forgotten at booking time, can commit
          // this booking's draft. Branching on the stale read sent the create
          // into a unique violation on `bookingId` and rolled the whole
          // check-out back, so the desk saw a 500 and the bill was never
          // frozen. Both writers now take the booking's invoice lock, so this
          // re-read is the last word rather than a narrower guess —
          // utils/invoice-lock.ts explains why a re-read on its own, a caught
          // P2002 or an upsert could not do the job.
          const current = await tx.invoice.findFirst({ where: { bookingId: id }, select: { id: true } });

          // Only reachable if the invoice seen before the transaction has since
          // been detached from the booking, which leaves us holding no number
          // to create one with. Nothing does that during a check-out; say so
          // truthfully and let the desk retry rather than fail on a null.
          if (!current && !reservedNumber) {
            throw Object.assign(
              new Error('This booking’s invoice changed while checking out — please try again'),
              { statusCode: 409 },
            );
          }

          // Not an upsert: Prisma validates the `create` branch even when it
          // takes `update`, so the null invoice number reserved only for the
          // create path would reject every checkout that already has a draft —
          // which, because autoCreateInvoice runs at booking time, is nearly
          // all of them.
          const invoice = current
            ? await tx.invoice.update({ where: { id: current.id }, data: totals })
            : await tx.invoice.create({
                data: {
                  ...totals,
                  tenantId, bookingId: id,
                  invoiceNumber: reservedNumber!,
                  guestName:  `${existing.guest.firstName} ${existing.guest.lastName}`,
                  guestEmail: existing.guest.email ?? undefined,
                  guestPhone: existing.guest.phone ?? undefined,
                  discountAmt: billed.discountAmount,
                },
              });

          // The draft was a snapshot from booking-confirmation day; the stay has
          // happened since. Rewrite the priced lines, but never touch
          // ADJUSTMENT rows — those are corrections someone made deliberately.
          //
          // `NOT: { sourceType: 'ADJUSTMENT' }` alone would miss every legacy
          // row, because in SQL `NULL <> 'ADJUSTMENT'` is NULL, not true — the
          // stale lines would survive and double the guest's bill.
          await tx.invoiceItem.deleteMany({
            where: {
              invoiceId: invoice.id,
              OR: [{ sourceType: null }, { sourceType: { not: 'ADJUSTMENT' } }],
            },
          });
          await tx.invoiceItem.createMany({
            data: billed.lines.map((l) => ({
              invoiceId: invoice.id,
              description: l.description,
              category: l.category as 'ROOM' | 'FOOD' | 'SERVICE' | 'OTHER',
              quantity: l.quantity,
              unitPrice: l.unitPrice,
              total: l.total,
              sourceType: l.sourceType,
              sourceId: l.sourceId,
            })),
            skipDuplicates: true,
          });

          // Link the booking to its invoice number here rather than leaving it
          // to sendCheckoutEmail. That stamped it only after an email actually
          // sent, so a resort with checkout emails switched off never got the
          // link at all and kept falling back to the second, incompatible
          // `INV-{confirmationNo}` scheme.
          await tx.booking.update({
            where: { id },
            data: { invoiceNumber: invoice.invoiceNumber },
          });

          await tx.room.update({ where: { id: existing.roomId }, data: { status: 'CLEANING' } });
          await tx.housekeepingTask.create({
            data: { tenantId, roomId: existing.roomId, type: 'CHECKOUT', status: 'PENDING', scheduledDate: now },
          });

          await tx.billingAudit.create({
            data: {
              tenantId, bookingId: id, invoiceId: invoice.id,
              action: 'FINALISE', amount: billed.grandTotal, actorId: checkedOutByStaff,
              metadata: { invoiceNumber: invoice.invoiceNumber, balanceDue: billed.balanceDue },
            },
          });

          const booking = await tx.booking.findUniqueOrThrow({
            where: { id },
            include: {
              guest: { select: { id: true, firstName: true, lastName: true, email: true, phone: true } },
              room:  { select: { number: true, name: true, type: true } },
              payments: { select: { amount: true, method: true, status: true, processedAt: true } },
            },
          });
          return { billed, booking };
        });
      } catch (err) {
        const status = (err as { statusCode?: number }).statusCode;
        if (status === 409) return reply.status(409).send({ success: false, error: (err as Error).message });
        throw err;
      }

      // Side effects run only once the bill is safely committed. A failed email
      // or a failed loyalty award must never undo a completed checkout, and a
      // guest must never be emailed an invoice that was rolled back.
      trackGuestEmail('checkout', id, existing.tenantId, sendCheckoutEmail(id));
      awardCheckoutPoints(id).catch(() => {});

      return ok({
        ...(result.booking as object),
        checkoutSummary: {
          nights:     result.billed.nights,
          roomTotal:  result.billed.roomTotal,
          foodTotal:  result.billed.foodTotal,
          extrasTotal: result.billed.extrasTotal,
          taxAmount:  result.billed.taxAmount,
          grandTotal: result.billed.grandTotal,
          paidAmount: result.billed.paidAmount,
          balanceDue: result.billed.balanceDue,
          // Orders that never reached the guest, so the desk can see what was
          // deliberately left off the bill it just froze.
          unbilled:   result.billed.warnings,
        },
      }, 'Guest checked out');
    },
  });

  app.patch('/:id/cancel', {
    schema: { tags: ['bookings'], summary: 'Cancel a booking', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { sub: cancelledByStaff } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      const body = z.object({
        reason: z.string().max(500).optional(),
        cancellationFee: z.number().min(0).optional(),
        // Manual refund record — no gateway call yet, just an auditable entry.
        refund: z.object({
          amount: z.number().min(0),
          method: z.enum(['CASH', 'BANK_TRANSFER', 'BKASH', 'NAGAD', 'CARD', 'STRIPE', 'OTHER']),
          reference: z.string().max(120).optional(),
          note: z.string().max(500).optional(),
        }).optional(),
        notifyGuest: z.boolean().optional(),
        // Guest never arrived — distinct from an owner-initiated cancellation.
        // Reuses the same fee/refund handling below; only the resulting
        // status and audit reason differ.
        isNoShow: z.boolean().optional().default(false),
      }).parse(request.body ?? {});

      const booking = await db.booking.findFirst({ where: { id } });
      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });
      if (['CHECKED_OUT', 'CANCELLED', 'NO_SHOW'].includes(booking.status)) {
        return reply.status(400).send({ success: false, error: 'Cannot cancel this booking' });
      }
      if (body.isNoShow && booking.status !== 'CONFIRMED') {
        return reply.status(400).send({ success: false, error: 'Only a confirmed booking can be marked as a no-show' });
      }

      const refundAmount = body.refund?.amount ?? 0;
      if (refundAmount > Number(booking.paidAmount)) {
        return reply.status(400).send({ success: false, error: 'Refund amount cannot exceed the amount already paid' });
      }

      const newPaid = Number(booking.paidAmount) - refundAmount;
      const newPaymentStatus = refundAmount > 0
        ? (newPaid <= 0 ? 'REFUNDED' : 'PARTIAL')
        : booking.paymentStatus;

      const [updated] = await Promise.all([
        db.booking.update({
          where: { id },
          data: {
            status: (body.isNoShow ? 'NO_SHOW' : 'CANCELLED') as never,
            cancellationReason: body.reason ?? (body.isNoShow ? 'Guest did not arrive (no-show)' : undefined),
            cancellationFee: body.cancellationFee,
            cancelledAt: new Date(),
            cancelledBy: cancelledByStaff,
            paidAmount: newPaid,
            paymentStatus: newPaymentStatus as never,
          },
        }),
        ...(refundAmount > 0 ? [db.payment.create({
          data: {
            bookingId: id,
            amount: -refundAmount, // negative = money returned to the guest
            method: body.refund!.method as never,
            status: 'REFUNDED',
            reference: body.refund!.reference,
            notes: body.refund!.note ?? 'Manual refund recorded at cancellation',
            processedAt: new Date(),
          },
        })] : []),
      ]);

      // Send cancellation email (fire-and-forget), unless the caller opts out.
      // Skipped for no-shows — the "Booking Cancelled" template's wording
      // doesn't fit a guest who simply never arrived.
      if (body.notifyGuest !== false && !body.isNoShow) {
        trackGuestEmail('cancellation', id, booking.tenantId, sendCancellationEmail(id));
      }

      return ok(updated, body.isNoShow ? 'Booking marked as no-show' : 'Booking cancelled');
    },
  });

  // PATCH /api/bookings/:id/modify
  // Reschedule, change room, or update guest count / special requests.
  // Scope (v1): core fields only — rate plan / package / discount changes are
  // handled by the existing bookingPackages/bookingOffers relations elsewhere,
  // not by this endpoint.
  app.patch('/:id/modify', {
    schema: { tags: ['bookings'], summary: 'Modify a booking (dates, room, guests)', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };
      const body = z.object({
        checkIn: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
        checkOut: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
        roomId: z.string().uuid().optional(),
        adults: z.number().int().min(1).optional(),
        children: z.number().int().min(0).optional(),
        specialRequests: z.string().optional(),
        notifyGuest: z.boolean().optional(),
      }).parse(request.body ?? {});

      const existing = await db.booking.findFirst({ where: { id } });
      if (!existing) return reply.status(404).send({ success: false, error: 'Booking not found' });
      if (!['PENDING', 'CONFIRMED'].includes(existing.status)) {
        return reply.status(400).send({ success: false, error: 'Only pending or confirmed bookings can be modified' });
      }

      const newCheckIn = body.checkIn ? new Date(body.checkIn) : existing.checkIn;
      const newCheckOut = body.checkOut ? new Date(body.checkOut) : existing.checkOut;
      const newRoomId = body.roomId ?? existing.roomId;
      if (newCheckOut <= newCheckIn) {
        return reply.status(400).send({ success: false, error: 'Check-out must be after check-in' });
      }

      const datesOrRoomChanged = body.checkIn !== undefined || body.checkOut !== undefined || body.roomId !== undefined;
      const oldTotal = Number(existing.totalAmount);
      let newTotal = oldTotal;
      let room = null as Awaited<ReturnType<typeof db.room.findFirst>>;

      try {
        const updated = await prisma.$transaction(async (tx) => {
          if (datesOrRoomChanged) {
            room = await tx.room.findFirst({ where: { id: newRoomId, isActive: true } });
            if (!room) throw Object.assign(new Error('Room not found'), { statusCode: 404 });

            const conflict = await tx.booking.findFirst({
              where: {
                tenantId,
                roomId: newRoomId,
                id: { not: id }, // exclude this booking's own current row
                status: { in: ['CONFIRMED', 'CHECKED_IN', 'PENDING'] },
                checkIn: { lt: newCheckOut },
                checkOut: { gt: newCheckIn },
              },
            });
            if (conflict) {
              throw Object.assign(new Error('Room is not available for the selected dates'), { statusCode: 409 });
            }

            const nights = calculateNights(newCheckIn, newCheckOut);
            const rate = await resolveRate(tenantId, newRoomId, newCheckIn, newCheckOut, Number(room.basePrice));
            newTotal = rate?.totalPrice ?? Number(room.basePrice) * nights;
          }

          return tx.booking.update({
            where: { id },
            data: {
              checkIn: newCheckIn,
              checkOut: newCheckOut,
              roomId: newRoomId,
              adults: body.adults ?? existing.adults,
              children: body.children ?? existing.children,
              specialRequests: body.specialRequests ?? existing.specialRequests,
              totalAmount: newTotal,
            },
            include: {
              guest: { select: { firstName: true, lastName: true, email: true } },
              room: { select: { number: true, name: true } },
            },
          });
        }, { isolationLevel: Prisma.TransactionIsolationLevel.Serializable });

        if (body.notifyGuest !== false) {
          trackGuestEmail('modified-confirmation', updated.id, tenantId, sendBookingConfirmation(updated.id));
        }

        return ok({ booking: updated, priceDiff: newTotal - oldTotal, oldTotal, newTotal }, 'Booking updated');
      } catch (err: unknown) {
        const e = err as { statusCode?: number; message?: string; code?: string };
        if (e.statusCode === 409) return reply.status(409).send({ success: false, error: e.message });
        if (e.statusCode === 404) return reply.status(404).send({ success: false, error: e.message });
        if (e.code === 'P2034') return reply.status(409).send({ success: false, error: 'Room is no longer available for these dates' });
        throw err;
      }
    },
  });

  // POST /api/bookings/:id/payment
  app.post('/:id/payment', {
    schema: { tags: ['bookings'], summary: 'Record a payment', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { id } = request.params as { id: string };
      const { amount, method, reference } = request.body as { amount: number; method: string; reference?: string };

      const booking = await db.booking.findFirst({ where: { id } });
      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });

      const payment = await db.payment.create({
        data: {
          bookingId: id,
          amount,
          method: method as never,
          status: 'PAID',
          reference,
          processedAt: new Date(),
        },
      });

      const newPaid = Number(booking.paidAmount) + amount;
      const paymentStatus = paymentStatusAfterPayment(newPaid, Number(booking.totalAmount));

      await db.booking.update({ where: { id }, data: { paidAmount: newPaid, paymentStatus: paymentStatus as never } });

      return reply.status(201).send(ok(payment, 'Payment recorded'));
    },
  });

  // POST /api/bookings/:id/payment-link — generate Stripe payment link for guest
  app.post('/:id/payment-link', {
    schema: { tags: ['bookings'], summary: 'Generate guest payment link', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };

      const booking = await db.booking.findFirst({
        where: { id },
        include: {
          guest: { select: { firstName: true, lastName: true, email: true } },
          room: { select: { name: true, number: true } },
          tenant: { select: { currency: true, name: true } },
        },
      });

      if (!booking) return reply.status(404).send({ success: false, error: 'Booking not found' });
      if (booking.paymentStatus === 'PAID') {
        return reply.status(400).send({ success: false, error: 'Booking is already fully paid' });
      }
      if (!booking.guest.email) {
        return reply.status(400).send({ success: false, error: 'Guest has no email address' });
      }

      // Amount remaining to be paid
      const remaining = Number(booking.totalAmount) - Number(booking.paidAmount);

      if (!process.env.STRIPE_SECRET_KEY || process.env.STRIPE_SECRET_KEY === 'sk_test_placeholder') {
        return reply.status(400).send({
          success: false,
          error: 'Stripe is not configured. Add STRIPE_SECRET_KEY to environment variables.',
        });
      }

      const { url, sessionId } = await createGuestPaymentLink({
        booking: {
          id: booking.id,
          confirmationNo: booking.confirmationNo,
          totalAmount: remaining,
          tenantId,
        },
        guest: {
          firstName: booking.guest.firstName,
          lastName: booking.guest.lastName,
          email: booking.guest.email,
        },
        roomName: `${booking.room.name} (#${booking.room.number})`,
        currency: booking.tenant.currency,
      });

      // Save link to booking
      await db.booking.update({
        where: { id },
        data: { stripePaymentLinkId: sessionId, paymentLinkUrl: url },
      });

      // Email the link to the guest
      sendEmail({
        to: booking.guest.email,
        subject: `Payment link for your booking at ${booking.tenant.name}`,
        html: `
          <div style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
            <h2 style="color:#1a6b5e">Complete Your Payment</h2>
            <p>Hi ${booking.guest.firstName},</p>
            <p>Your booking <strong>${booking.confirmationNo}</strong> at <strong>${booking.tenant.name}</strong> has an outstanding balance.</p>
            <p style="font-size:24px;font-weight:bold;color:#1a6b5e">Amount Due: ${booking.tenant.currency} ${remaining.toFixed(2)}</p>
            <a href="${url}" style="display:inline-block;background:#1a6b5e;color:#fff;padding:14px 28px;border-radius:8px;text-decoration:none;font-weight:bold;margin:16px 0">Pay Now</a>
            <p style="color:#666;font-size:12px">This link expires in 24 hours. Use test card: <strong>4242 4242 4242 4242</strong>, any future date, any CVC.</p>
          </div>
        `,
      }).catch(() => {});

      return reply.send({ success: true, data: { url, sessionId, amount: remaining } });
    },
  });

  // ── Invoice routes ─────────────────────────────────────────────────────────

  // GET /api/bookings/:id/invoice  — compute invoice data
  app.get('/:id/invoice', {
    schema: { tags: ['bookings'], security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };

      const booking = await db.booking.findFirst({
        where: { id },
        include: {
          guest: true,
          room: true,
          payments: { where: { status: 'PAID' } },
          foodOrders: { include: { items: { include: { menuItem: true } } } },
          invoiceExtras: { orderBy: { createdAt: 'asc' } },
          invoice: { select: { id: true } },
          tenant: { select: { name: true, email: true, phone: true, address: true, currency: true, taxRate: true } },
        },
      });
      if (!booking) return reply.status(404).send({ error: 'Booking not found' });

      // Totals come from the one calculation, never re-derived here. Pricing
      // the room from room.basePrice — which this did — is wrong the moment a
      // rate plan, a staff override or a discount applies.
      const billed = await bill(tenantId, id);
      const nights = billed.nights;
      const { roomTotal, foodTotal, extrasTotal, subtotal, taxAmount, grandTotal, paidAmount, balanceDue } = billed;
      const finalizedAt = await db.invoice.findFirst({ where: { bookingId: id }, select: { finalizedAt: true } });

      return reply.send({
        success: true,
        data: {
          // Once settled, this is a historical record: the client hides the
          // controls that would edit it (see plan/billing-contract.md R4).
          finalizedAt: finalizedAt?.finalizedAt ?? null,
          booking: {
            id: booking.id,
            confirmationNo: booking.confirmationNo,
            checkIn: booking.checkIn,
            checkOut: booking.checkOut,
            actualCheckIn: booking.actualCheckIn,
            actualCheckOut: booking.actualCheckOut,
            status: booking.status,
            adults: booking.adults,
            children: booking.children,
            invoiceNumber: booking.invoiceNumber,
            invoiceSentAt: booking.invoiceSentAt,
            invoiceId: booking.invoice?.id ?? null,
          },
          guest: booking.guest,
          room: { id: booking.room.id, name: booking.room.name, number: booking.room.number, basePrice: booking.room.basePrice },
          tenant: booking.tenant,
          lineItems: {
            room: { description: `Room ${booking.room.name} (${nights} nights × ${booking.tenant.currency} ${(roomTotal / nights).toFixed(2)})`, amount: roomTotal, nights },
            food: booking.foodOrders.flatMap(o => o.items.map(i => ({
              description: i.menuItem.name,
              quantity: i.quantity,
              unitPrice: Number(i.unitPrice),
              amount: i.quantity * Number(i.unitPrice),
            }))),
            extras: booking.invoiceExtras.map(e => ({ id: e.id, description: e.description, quantity: e.quantity, amount: e.amount, total: e.amount * e.quantity })),
          },
          summary: {
            roomTotal,
            foodTotal,
            extrasTotal,
            subtotal,
            taxRate: booking.tenant.taxRate ?? 0,
            taxAmount,
            grandTotal,
            paidAmount,
            balanceDue,
          },
          payments: booking.payments,
        },
      });
    },
  });

  // POST /api/bookings/:id/invoice/extras  — add a manual charge
  app.post('/:id/invoice/extras', {
    schema: { tags: ['bookings'], security: [{ bearerAuth: [] }] },
    preHandler: [requireAuth, requireRole('OWNER', 'MANAGER', 'RECEPTIONIST')],
    handler: async (request, reply) => {
      const { db } = request;
      const { id } = request.params as { id: string };
      const body = request.body as { description: string; amount: number; quantity?: number };

      const booking = await db.booking.findFirst({ where: { id } });
      if (!booking) return reply.status(404).send({ error: 'Booking not found' });

      const extra = await db.invoiceExtra.create({
        data: {
          bookingId: id,
          description: body.description,
          amount: body.amount,
          quantity: body.quantity ?? 1,
        },
      });
      return reply.send({ success: true, data: extra });
    },
  });

  // DELETE /api/bookings/:id/invoice/extras/:extraId  — remove a manual charge
  app.delete('/:id/invoice/extras/:extraId', {
    schema: { tags: ['bookings'], security: [{ bearerAuth: [] }] },
    preHandler: [requireAuth, requireRole('OWNER', 'MANAGER', 'RECEPTIONIST')],
    handler: async (request, reply) => {
      const { db } = request;
      const { id, extraId } = request.params as { id: string; extraId: string };

      await db.invoiceExtra.deleteMany({ where: { id: extraId, bookingId: id } });
      return reply.send({ success: true });
    },
  });

  // POST /api/bookings/:id/invoice/send-email  — email invoice to guest
  app.post('/:id/invoice/send-email', {
    schema: { tags: ['bookings'], security: [{ bearerAuth: [] }] },
    preHandler: [requireAuth, requireRole('OWNER', 'MANAGER', 'RECEPTIONIST')],
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId } = request.user as JwtPayload;
      const { id } = request.params as { id: string };

      const booking = await db.booking.findFirst({
        where: { id },
        include: {
          guest: true,
          room: true,
          payments: { where: { status: 'PAID' } },
          foodOrders: { include: { items: { include: { menuItem: true } } } },
          invoiceExtras: true,
          tenant: { select: { name: true, email: true, currency: true, taxRate: true } },
        },
      });
      if (!booking) return reply.status(404).send({ error: 'Booking not found' });

      // Same figures as everywhere else. This is a guest-facing document; it
      // must not re-derive the room from room.basePrice, which is the rate
      // card rather than what the guest was charged.
      const billed = await bill(tenantId, id);
      const { nights, roomTotal, foodTotal, extrasTotal, subtotal, taxAmount, grandTotal, paidAmount, balanceDue } = billed;
      const cur = booking.tenant.currency;
      const fmt = (n: number) => `${cur} ${n.toFixed(2)}`;

      // Generate invoice number if not yet assigned. The number is the
      // document's identity and is persisted now; `invoiceSentAt` is not,
      // because nothing has been sent yet.
      const invoiceNumber = booking.invoiceNumber ?? `INV-${booking.confirmationNo}`;
      await db.booking.update({ where: { id }, data: { invoiceNumber } });

      const foodRows = booking.foodOrders.flatMap(o => o.items).map(i =>
        `<tr><td style="padding:4px 8px">${i.menuItem.name} ×${i.quantity}</td><td style="padding:4px 8px;text-align:right">${fmt(i.quantity * Number(i.unitPrice))}</td></tr>`
      ).join('');
      const extraRows = booking.invoiceExtras.map(e =>
        `<tr><td style="padding:4px 8px">${e.description} ×${e.quantity}</td><td style="padding:4px 8px;text-align:right">${fmt(e.amount * e.quantity)}</td></tr>`
      ).join('');

      const html = `
        <div style="font-family:sans-serif;max-width:650px;margin:0 auto;padding:24px;color:#1a1a1a">
          <div style="text-align:center;margin-bottom:24px">
            <h1 style="color:#1a6b5e;margin:0">${booking.tenant.name}</h1>
            <p style="color:#888;margin:4px 0">Invoice / Folio</p>
          </div>

          <div style="background:#f8f8f8;border-radius:8px;padding:16px;margin-bottom:20px">
            <table style="width:100%;border-collapse:collapse">
              <tr><td style="color:#888;padding:2px 0">Invoice #</td><td style="font-weight:bold">${invoiceNumber}</td></tr>
              <tr><td style="color:#888;padding:2px 0">Guest</td><td>${booking.guest.firstName} ${booking.guest.lastName}</td></tr>
              <tr><td style="color:#888;padding:2px 0">Room</td><td>${booking.room.name} (#${booking.room.number})</td></tr>
              <tr><td style="color:#888;padding:2px 0">Check-in</td><td>${new Date(booking.checkIn).toDateString()}</td></tr>
              <tr><td style="color:#888;padding:2px 0">Check-out</td><td>${new Date(booking.checkOut).toDateString()}</td></tr>
              <tr><td style="color:#888;padding:2px 0">Confirmation</td><td>${booking.confirmationNo}</td></tr>
            </table>
          </div>

          <table style="width:100%;border-collapse:collapse;border-top:2px solid #1a6b5e">
            <thead>
              <tr style="background:#1a6b5e;color:#fff">
                <th style="padding:8px;text-align:left">Description</th>
                <th style="padding:8px;text-align:right">Amount</th>
              </tr>
            </thead>
            <tbody>
              <tr><td style="padding:4px 8px">Room: ${booking.room.name} (${nights}n × ${fmt(roomTotal / nights)})</td><td style="padding:4px 8px;text-align:right">${fmt(roomTotal)}</td></tr>
              ${foodRows}
              ${extraRows}
              ${booking.tenant.taxRate ? `<tr style="border-top:1px solid #eee"><td style="padding:4px 8px;color:#888">Tax (${booking.tenant.taxRate}%)</td><td style="padding:4px 8px;text-align:right;color:#888">${fmt(taxAmount)}</td></tr>` : ''}
              <tr style="background:#f0faf8;font-weight:bold;border-top:2px solid #1a6b5e">
                <td style="padding:8px">Total</td>
                <td style="padding:8px;text-align:right">${fmt(grandTotal)}</td>
              </tr>
              <tr><td style="padding:4px 8px;color:#10b981">Paid</td><td style="padding:4px 8px;text-align:right;color:#10b981">- ${fmt(paidAmount)}</td></tr>
              <tr style="font-weight:bold;font-size:18px;color:${balanceDue > 0 ? '#ef4444' : '#10b981'}">
                <td style="padding:8px">Balance Due</td>
                <td style="padding:8px;text-align:right">${fmt(balanceDue)}</td>
              </tr>
            </tbody>
          </table>

          <p style="color:#888;font-size:12px;text-align:center;margin-top:32px">Thank you for staying at ${booking.tenant.name}!</p>
        </div>
      `;

      // `sendEmail` never throws; it answers `{ id, error }`. This route used
      // to discard that answer, stamp `invoiceSentAt`, and tell the desk the
      // folio had reached the guest — even on a server with no email provider,
      // where nothing had been sent at all. A desk that believes the invoice
      // went out does not hand the guest a printed copy.
      const verdict = deliveryVerdict(await sendEmail({
        to: booking.guest.email,
        subject: `Invoice ${invoiceNumber} — ${booking.tenant.name}`,
        html,
      }));

      if (!verdict.delivered) {
        return reply.status(verdict.status).send({
          success: false, error: verdict.error, code: verdict.code,
          data: { invoiceNumber } as unknown,
        });
      }

      await db.booking.update({ where: { id }, data: { invoiceSentAt: new Date() } });

      return reply.send({ success: true, data: { invoiceNumber, sentTo: booking.guest.email, id: verdict.id } });
    },
  });

  // POST /api/bookings/walk-in — create booking + immediately check in
  app.post('/walk-in', {
    schema: { tags: ['bookings'], summary: 'Create walk-in booking and check in', security: [{ bearerAuth: [] }] },
    preHandler: requireRole('OWNER', 'MANAGER', 'RECEPTIONIST'),
    handler: async (request, reply) => {
      const { db } = request;
      const { tenantId, sub: staffId } = request.user as JwtPayload;
      const body = z.object({
        guestName:     z.string().min(1),
        guestPhone:    z.string().optional(),
        // Set when the desk confirmed a returning-guest match, so the stay
        // lands on the existing record instead of minting another duplicate.
        guestId:       z.string().optional(),
        adults:        z.number().int().min(1).default(1),
        children:      z.number().int().min(0).default(0),
        roomId:        z.string(),
        checkIn:       z.string(), // YYYY-MM-DD
        checkOut:      z.string(), // YYYY-MM-DD
        ratePerNight:  z.number().optional(), // explicit staff override — wins over any rate plan
        discount:      z.number().min(0).max(100).default(0), // percentage, applied on top of whichever rate wins
        paymentMethod: z.enum(['CASH', 'CARD', 'BANK_TRANSFER', 'LATER']).default('CASH'),
        advanceAmount: z.number().optional(),
        roomNotes:     z.string().optional(),
        // Optional fields captured from an ID/passport scan at check-in time
        idType:        z.enum(['PASSPORT', 'NATIONAL_ID', 'DRIVERS_LICENSE', 'OTHER']).optional(),
        idNumber:      z.string().optional(),
        nationality:   z.string().optional(),
        dateOfBirth:   z.string().optional(), // ISO date string
      }).parse(request.body);

      const checkInDate  = new Date(body.checkIn);
      const checkOutDate = new Date(body.checkOut);
      if (checkOutDate <= checkInDate) {
        return reply.status(400).send({ success: false, error: 'Check-out must be after check-in' });
      }

      const room = await db.room.findFirst({ where: { id: body.roomId, isActive: true } });
      if (!room) return reply.status(404).send({ success: false, error: 'Room not found' });

      // Sync iCal before booking if external calendars exist
      const externalCalendars = await db.externalCalendar.findMany({
        where: { roomId: body.roomId, isActive: true },
      });
      if (externalCalendars.length > 0) await syncCalendarsForRoom(body.roomId, externalCalendars);

      // ── Atomic: conflict-check + create in serializable transaction ─────────
      const nights = calculateNights(checkInDate, checkOutDate);
      // An explicit staff-entered rate wins outright (that's what it's for).
      // Otherwise resolve the best-matching rate plan for this room/date
      // range, same as the regular booking-creation route — falls back to
      // the room's plain nightly price when nothing matches.
      let baseTotal: number;
      if (body.ratePerNight != null) {
        baseTotal = body.ratePerNight * nights;
      } else {
        const resolved = await resolveRate(tenantId, body.roomId, checkInDate, checkOutDate, Number(room.basePrice));
        baseTotal = resolved?.totalPrice ?? Number(room.basePrice) * nights;
      }
      const totalAmount = baseTotal * (1 - body.discount / 100);
      const now         = new Date();

      // Returning guests are the normal case at a resort, and this route could
      // not express one: it created a fresh guest — with a throwaway
      // walkin-<timestamp>@ email — on every single visit, so the same person
      // accumulated a new record each time and lost their history,
      // preferences and loyalty balance along with it.
      //
      // Read outside the transaction on purpose. It is a lookup, not an
      // invariant: the worst a race can do is create the duplicate we would
      // have created anyway, which is not worth widening the serializable
      // window that the conflict check needs.
      const existingGuestId = body.guestId
        ?? await findReturningGuestId(tenantId, body.guestPhone, body.guestName);

      let booking: Awaited<ReturnType<typeof prisma.booking.findFirst>> & object;
      try {
        booking = await prisma.$transaction(async (tx) => {
          const conflict = await tx.booking.findFirst({
            where: {
              tenantId,
              roomId: body.roomId,
              status: { in: ['CONFIRMED', 'CHECKED_IN', 'PENDING'] },
              checkIn: { lt: checkOutDate },
              checkOut: { gt: checkInDate },
            },
          });
          if (conflict) throw Object.assign(new Error('Room is not available for these dates'), { statusCode: 409 });

          const [firstName, ...rest] = body.guestName.trim().split(' ');
          const lastName = rest.join(' ') || '-';
          // Defense in depth: the scan-id endpoint already normalizes to ISO
          // before this ever reaches us, but an invalid/unparseable string
          // must never abort the whole check-in transaction — drop it instead.
          const parsedDob = body.dateOfBirth ? new Date(body.dateOfBirth) : undefined;
          const dateOfBirth = parsedDob && !isNaN(parsedDob.getTime()) ? parsedDob : undefined;
          const returning = existingGuestId
            ? await tx.guest.findFirst({ where: { id: existingGuestId, tenantId } })
            : null;
          if (body.guestId && !returning) {
            throw Object.assign(new Error('Guest not found'), { statusCode: 404 });
          }

          // Backfill only. A returning guest's stored details are the record of
          // account; an ID scan at this check-in may add a passport number we
          // never had, but it must not overwrite one already on file — that is
          // how a typo at the desk quietly replaces a verified document.
          const guest = returning
            ? await tx.guest.update({
                where: { id: returning.id },
                data: {
                  phone:       returning.phone       ?? body.guestPhone,
                  idType:      returning.idType      ?? body.idType,
                  idNumber:    returning.idNumber    ?? body.idNumber,
                  nationality: returning.nationality ?? body.nationality,
                  dateOfBirth: returning.dateOfBirth ?? dateOfBirth,
                },
              })
            : await tx.guest.create({
                data: {
                  tenantId, firstName, lastName, phone: body.guestPhone,
                  email: `walkin-${Date.now()}@resortpro.local`,
                  idType: body.idType, idNumber: body.idNumber, nationality: body.nationality,
                  dateOfBirth,
                },
              });

          const newBooking = await tx.booking.create({
            data: {
              tenantId,
              roomId:        body.roomId,
              guestId:       guest.id,
              checkIn:       checkInDate,
              checkOut:      checkOutDate,
              adults:        body.adults,
              children:      body.children,
              totalAmount,
              confirmationNo: generateConfirmationNo(),
              status:        'CHECKED_IN',
              actualCheckIn: now,
              checkedInBy:   staffId,
              walkIn:        true,
              roomNotes:     body.roomNotes,
              source:        'WALK_IN',
            },
            include: {
              guest: { select: { firstName: true, lastName: true, phone: true } },
              room:  { select: { number: true, name: true, type: true } },
            },
          });

          await tx.room.update({ where: { id: body.roomId }, data: { status: 'OCCUPIED' } });
          return newBooking;
        }, { isolationLevel: Prisma.TransactionIsolationLevel.Serializable });
      } catch (err: unknown) {
        const e = err as { statusCode?: number; message?: string; code?: string };
        if (e.statusCode === 409) return reply.status(409).send({ success: false, error: e.message });
        if (e.code === 'P2034') return reply.status(409).send({ success: false, error: 'Room is no longer available for these dates' });
        throw err;
      }

      // Record advance payment
      if (body.paymentMethod !== 'LATER' && body.advanceAmount && body.advanceAmount > 0) {
        const method = (body.paymentMethod ?? 'CASH') as 'CASH' | 'CARD' | 'BANK_TRANSFER';
        await db.payment.create({
          data: { bookingId: booking.id, amount: body.advanceAmount, method, status: 'PAID', processedAt: now },
        });
        await db.booking.update({
          where: { id: booking.id },
          data: { paidAmount: body.advanceAmount, paymentStatus: body.advanceAmount >= totalAmount ? 'PAID' : 'PARTIAL' },
        });
      }

      autoCreateInvoice(booking.id, tenantId).catch(() => {});

      return reply.status(201).send({ success: true, data: booking, message: 'Walk-in guest checked in' });
    },
  });
}
