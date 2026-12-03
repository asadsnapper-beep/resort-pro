import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import type { FastifyInstance } from 'fastify';
import { prisma } from '@resort-pro/database';
import { buildApp } from '../../src/app';

let app: FastifyInstance;
let tenantId: string;
let invoiceId: string;
let paymentId: string;
let bookingId: string;
const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
const tokens: Record<string, string> = {};
const roles = ['OWNER', 'MANAGER', 'RECEPTIONIST', 'STAFF', 'SHAREHOLDER'] as const;

beforeAll(async () => {
  app = await buildApp();
  await app.ready();
  const tenant = await prisma.tenant.create({ data: {
    name: 'Billing permissions test', slug: `billing-roles-${suffix}`, plan: 'ENTERPRISE', planStatus: 'active',
  } });
  tenantId = tenant.id;
  for (const role of roles) {
    const user = await prisma.user.create({ data: {
      tenantId, email: `${role.toLowerCase()}-${suffix}@example.test`, passwordHash: 'test-only',
      firstName: role, lastName: 'Test', role, emailVerifiedAt: new Date(),
    } });
    tokens[role] = app.jwt.sign({ sub: user.id, tenantId, role, email: user.email });
  }
  const room = await prisma.room.create({ data: {
    tenantId, number: '101', name: 'Test room', type: 'DELUXE', basePrice: 120, maxOccupancy: 2,
  } });
  const guest = await prisma.guest.create({ data: {
    tenantId, firstName: 'Test', lastName: 'Guest', email: `guest-${suffix}@example.test`,
  } });
  const today = new Date();
  const tomorrow = new Date(today.getTime() + 86400000);
  const booking = await prisma.booking.create({ data: {
    tenantId, roomId: room.id, guestId: guest.id, checkIn: today, checkOut: tomorrow,
    status: 'CHECKED_IN', totalAmount: 120, paidAmount: 30, confirmationNo: `BILL-${suffix}`,
  } });
  bookingId = booking.id;
  const invoice = await prisma.invoice.create({ data: {
    tenantId, bookingId: booking.id, invoiceNumber: `BILL-${suffix}`, guestName: 'Test Guest',
    total: 120, paidAmount: 30, subtotal: 120,
  } });
  invoiceId = invoice.id;
  const payment = await prisma.payment.create({ data: {
    tenantId, bookingId: booking.id, amount: 30, currency: 'USD', status: 'PAID', method: 'CASH',
  } });
  paymentId = payment.id;
  const menu = await prisma.menuItem.create({ data: { tenantId, name: 'Test meal', price: 25 } });
  await prisma.foodOrder.create({ data: {
    tenantId, bookingId: booking.id, totalAmount: 25,
    items: { create: [{ menuItemId: menu.id, quantity: 1, unitPrice: 25 }] },
  } });
  await prisma.housekeepingTask.create({ data: { tenantId, roomId: room.id, scheduledDate: today } });
}, 30000);

afterAll(async () => {
  if (tenantId) await prisma.tenant.deleteMany({ where: { id: tenantId } });
  await app?.close();
});

const request = (role: string, path: string) => app.inject({
  method: 'GET', url: path, headers: { authorization: `Bearer ${tokens[role]}` },
});

describe('billing and sync role policy', () => {
  const paths = [
    () => '/api/invoices',
    () => '/api/invoices/stats',
    () => `/api/invoices/${invoiceId}`,
    () => `/api/invoices/${invoiceId}/pdf`,
    () => '/api/payments/history',
    () => `/api/payments/history/${paymentId}`,
    () => '/api/sync/pull',
  ];
  for (const path of paths) for (const role of roles) {
    it(`${role} may access ${path.toString()}`, async () => {
      const url = path();
      const response = await request(role, url);
      const isSync = url === '/api/sync/pull';
      const denied = role === 'SHAREHOLDER' || (role === 'STAFF' && !isSync);
      expect(response.statusCode).toBe(denied ? 403 : 200);
      if (denied || !isSync) return;
      const data = response.json().data;
      expect(data.rooms).toHaveLength(1);
      expect(data.bookings).toHaveLength(1);
      expect(data.foodOrders).toHaveLength(1);
      expect(data.housekeepingTasks).toHaveLength(1);
      expect(data.foodOrders[0].items).toHaveLength(1);
      if (role === 'STAFF') {
        expect(data.rooms[0]).not.toHaveProperty('basePrice');
        expect(data.bookings[0]).not.toHaveProperty('totalAmount');
        expect(data.bookings[0]).not.toHaveProperty('paidAmount');
        expect(data.bookings[0]).not.toHaveProperty('paymentStatus');
        expect(data.foodOrders[0]).not.toHaveProperty('totalAmount');
        expect(data.foodOrders[0].items[0]).not.toHaveProperty('unitPrice');
      } else {
        expect(data.rooms[0]).toHaveProperty('basePrice');
        expect(data.bookings[0]).toHaveProperty('totalAmount');
        expect(data.bookings[0]).toHaveProperty('paidAmount');
        expect(data.foodOrders[0]).toHaveProperty('totalAmount');
        expect(data.foodOrders[0].items[0]).toHaveProperty('unitPrice');
      }
    });
  }

  it('preserves Receptionist access to tenant-wide invoice totals', async () => {
    const response = await request('RECEPTIONIST', '/api/invoices/stats');
    expect(response.statusCode).toBe(200);
    expect(response.json().data).toHaveProperty('totalInvoiced');
    expect(response.json().data).toHaveProperty('collected');
  });

  it('leaves the public guest checkout booking summary available', async () => {
    const response = await app.inject({ method: 'GET', url: `/api/payments/checkout/booking/${bookingId}` });
    expect(response.statusCode).toBe(200);
    expect(response.json().data).toHaveProperty('totalAmount');
  });

  it('Staff incremental sync also strips money and preserves operational data', async () => {
    const response = await request('STAFF', '/api/sync/pull?since=2000-01-01T00:00:00.000Z');
    expect(response.statusCode).toBe(200);
    const data = response.json().data;
    expect(data.rooms).toHaveLength(1);
    expect(data.housekeepingTasks).toHaveLength(1);
    expect(data.rooms[0]).not.toHaveProperty('basePrice');
    expect(data.bookings[0]).not.toHaveProperty('paidAmount');
    expect(data.foodOrders[0].items[0]).not.toHaveProperty('unitPrice');
  });
});
