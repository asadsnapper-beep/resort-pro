import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import type { FastifyInstance } from 'fastify';
import { prisma } from '@resort-pro/database';
import { buildApp } from '../../src/app';

let app: FastifyInstance;
const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
const tenants: string[] = [];
type Fixture = { tenantId: string; guestId: string; token: string };
let usd: Fixture;
let bdt: Fixture;
let roomCounter = 0;

async function fixture(currency: 'USD' | 'BDT'): Promise<Fixture> {
  const tenant = await prisma.tenant.create({ data: {
    name: `${currency} Checkout test`, slug: `checkout-money-${currency.toLowerCase()}-${suffix}`,
    currency, planStatus: 'active', plan: 'ENTERPRISE', taxRate: 0,
  } });
  tenants.push(tenant.id);
  const user = await prisma.user.create({ data: {
    tenantId: tenant.id, email: `checkout-${currency.toLowerCase()}-${suffix}@example.test`,
    passwordHash: 'test-only', firstName: 'Test', lastName: 'Owner', role: 'OWNER', emailVerifiedAt: new Date(),
  } });
  const guest = await prisma.guest.create({ data: {
    tenantId: tenant.id, firstName: 'Test', lastName: 'Guest', email: `guest-${currency.toLowerCase()}-${suffix}@example.test`,
  } });
  await prisma.emailSettings.create({ data: { tenantId: tenant.id, sendCheckoutInvoice: false } });
  const token = app.jwt.sign({ sub: user.id, tenantId: tenant.id, role: 'OWNER', email: user.email });
  return { tenantId: tenant.id, guestId: guest.id, token };
}

async function stay(f: Fixture, paid = 0, paymentStatus: 'PENDING' | 'PARTIAL' | 'PAID' = 'PENDING') {
  const room = await prisma.room.create({ data: {
    tenantId: f.tenantId, number: `P${++roomCounter}`, name: 'Payment test room',
    type: 'DELUXE', basePrice: 120, maxOccupancy: 2, status: 'OCCUPIED',
  } });
  const booking = await prisma.booking.create({ data: {
    tenantId: f.tenantId, guestId: f.guestId, roomId: room.id,
    checkIn: new Date('2029-01-01'), checkOut: new Date('2029-01-02'),
    status: 'CHECKED_IN', actualCheckIn: new Date(), totalAmount: 120,
    paidAmount: paid, paymentStatus, confirmationNo: `PAY-${suffix}-${roomCounter}`,
  } });
  // Normal bookings already have a draft invoice; use a globally unique
  // number so unrelated cross-tenant number generation does not affect this test.
  await prisma.invoice.create({ data: { tenantId: f.tenantId, bookingId: booking.id,
    invoiceNumber: `TEST-${suffix}-${roomCounter}`, guestName: 'Test Guest' } });
  return booking;
}

const checkout = (f: Fixture, id: string, amount: number) => app.inject({
  method: 'PATCH', url: `/api/bookings/${id}/check-out`,
  headers: { Authorization: `Bearer ${f.token}` },
  payload: { additionalPayment: amount, paymentMethod: 'CASH' },
});

beforeAll(async () => {
  app = await buildApp();
  await app.ready();
  usd = await fixture('USD');
  bdt = await fixture('BDT');
}, 30000);

afterAll(async () => {
  if (tenants.length) await prisma.tenant.deleteMany({ where: { id: { in: tenants } } });
  await app?.close();
});

describe('checkout payment currency and booking status', () => {
  it('records a partial USD payment in tenant currency and marks booking PARTIAL', async () => {
    const b = await stay(usd, 10, 'PENDING');
    expect((await checkout(usd, b.id, 50)).statusCode).toBe(200);
    const payment = await prisma.payment.findFirstOrThrow({ where: { bookingId: b.id } });
    expect(payment.currency).toBe('USD');
    expect(Number(payment.amount)).toBe(50);
    const updated = await prisma.booking.findUniqueOrThrow({ where: { id: b.id } });
    expect(Number(updated.paidAmount)).toBe(60);
    expect(updated.paymentStatus).toBe('PARTIAL');
  });

  it('marks a full payment PAID', async () => {
    const b = await stay(usd);
    expect((await checkout(usd, b.id, 120)).statusCode).toBe(200);
    const updated = await prisma.booking.findUniqueOrThrow({ where: { id: b.id } });
    expect(updated.paymentStatus).toBe('PAID');
    expect(Number(updated.paidAmount)).toBe(120);
  });

  it('leaves payment status unchanged and creates no payment for zero', async () => {
    const b = await stay(usd, 0, 'PENDING');
    expect((await checkout(usd, b.id, 0)).statusCode).toBe(200);
    expect((await prisma.booking.findUniqueOrThrow({ where: { id: b.id } })).paymentStatus).toBe('PENDING');
    expect(await prisma.payment.count({ where: { bookingId: b.id } })).toBe(0);
  });

  it('keeps BDT tenant payments in BDT', async () => {
    const b = await stay(bdt);
    expect((await checkout(bdt, b.id, 50)).statusCode).toBe(200);
    expect((await prisma.payment.findFirstOrThrow({ where: { bookingId: b.id } })).currency).toBe('BDT');
  });

  it('rejects the second checkout without another payment', async () => {
    const b = await stay(usd);
    expect((await checkout(usd, b.id, 50)).statusCode).toBe(200);
    expect((await checkout(usd, b.id, 50)).statusCode).toBe(409);
    expect(await prisma.payment.count({ where: { bookingId: b.id } })).toBe(1);
    const updated = await prisma.booking.findUniqueOrThrow({ where: { id: b.id } });
    expect(Number(updated.paidAmount)).toBe(50);
    expect(updated.paymentStatus).toBe('PARTIAL');
  });
});
