import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import type { FastifyInstance } from 'fastify';
import { prisma } from '@resort-pro/database';
import { buildApp } from '../../src/app';

let app: FastifyInstance;
let tenantId: string;
const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
const tokens: Record<string, string> = {};
const roles = ['OWNER', 'MANAGER', 'RECEPTIONIST', 'STAFF', 'SHAREHOLDER'] as const;
const paths = ['/api/dashboard', '/api/dashboard/revenue', '/api/dashboard/analytics', '/api/dashboard/today', '/api/dashboard/occupancy'];

beforeAll(async () => {
  app = await buildApp();
  await app.ready();
  const tenant = await prisma.tenant.create({ data: {
    name: 'Dashboard role test', slug: `dashboard-roles-${suffix}`, plan: 'ENTERPRISE', planStatus: 'active',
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
  const guest = await prisma.guest.create({ data: { tenantId, firstName: 'Test', lastName: 'Guest', email: `guest-${suffix}@example.test` } });
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const tomorrow = new Date(today); tomorrow.setDate(tomorrow.getDate() + 1);
  await prisma.booking.create({ data: {
    tenantId, roomId: room.id, guestId: guest.id, checkIn: today, checkOut: tomorrow,
    status: 'CONFIRMED', totalAmount: 120, paidAmount: 30, confirmationNo: `ROLE-${suffix}`,
  } });
  const yesterday = new Date(today); yesterday.setDate(yesterday.getDate() - 1);
  await prisma.booking.create({ data: {
    tenantId, roomId: room.id, guestId: guest.id, checkIn: yesterday, checkOut: today,
    status: 'CHECKED_IN', totalAmount: 240, paidAmount: 60, confirmationNo: `OUT-${suffix}`,
  } });
  await prisma.inventoryItem.create({ data: {
    tenantId, name: 'Test stock', unit: 'item', currentStock: 0, minimumStock: 1, unitCost: 55,
  } });
}, 30000);

afterAll(async () => {
  if (tenantId) await prisma.tenant.deleteMany({ where: { id: tenantId } });
  await app?.close();
});

describe('dashboard money access by role', () => {
  for (const path of paths) {
    for (const role of roles) {
      it(`${role} GET ${path}`, async () => {
        const response = await app.inject({ method: 'GET', url: path, headers: { authorization: `Bearer ${tokens[role]}` } });
        const denied = role === 'SHAREHOLDER' || ((path.endsWith('/revenue') || path.endsWith('/analytics')) && role !== 'OWNER' && role !== 'MANAGER');
        expect(response.statusCode).toBe(denied ? 403 : 200);
        if (denied) return;
        const data = response.json().data;
        if (path === '/api/dashboard' && (role === 'RECEPTIONIST' || role === 'STAFF')) {
          expect(data.stats).not.toHaveProperty('monthlyRevenue');
          expect(data.stats).not.toHaveProperty('revenueGrowth');
          expect(data.recentBookings).toHaveLength(2);
          for (const booking of data.recentBookings) {
            expect(Object.keys(booking).sort()).toEqual(['checkIn', 'checkOut', 'guest', 'id', 'room', 'status'].sort());
          }
          expect(data.lowStockAlerts).toHaveLength(1);
          expect(Object.keys(data.lowStockAlerts[0]).sort()).toEqual(['currentStock', 'id', 'name', 'unit'].sort());
        }
        if (path === '/api/dashboard/today' && (role === 'RECEPTIONIST' || role === 'STAFF')) {
          expect(data.arrivals).toHaveLength(1);
          expect(data.arrivals[0]).not.toHaveProperty('totalAmount');
          expect(data.arrivals[0]).not.toHaveProperty('paidAmount');
          expect(data.summary.arrivalsCount).toBe(1);
          expect(data.departures.length).toBeGreaterThan(0);
          for (const departure of data.departures) {
            expect(departure).not.toHaveProperty('totalAmount');
            expect(departure).not.toHaveProperty('paidAmount');
          }
        }
        if (path === '/api/dashboard' && (role === 'OWNER' || role === 'MANAGER')) {
          expect(data.stats).toHaveProperty('monthlyRevenue');
          expect(data.recentBookings[0]).toHaveProperty('totalAmount');
          expect(data.lowStockAlerts[0]).toHaveProperty('unitCost');
        }
      });
    }
  }
});
