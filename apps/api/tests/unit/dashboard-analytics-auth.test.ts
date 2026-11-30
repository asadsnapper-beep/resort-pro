import { afterAll, beforeAll, describe, expect, it, vi } from 'vitest';
import Fastify, { type FastifyInstance } from 'fastify';

// No database is opened: authentication still uses the real requireRole middleware,
// but account lookup and tenant-scoped analytics queries are deterministic fakes.
vi.mock('@resort-pro/database', () => {
  const db = {
    payment: { aggregate: async () => ({ _sum: { amount: 0 } }) },
    expense: { aggregate: async () => ({ _sum: { amount: 0 } }), groupBy: async () => [] },
    booking: { count: async () => 0, groupBy: async () => [], findMany: async () => [] },
    room: { count: async () => 0 },
    guest: { count: async () => 0, groupBy: async () => [] },
  };
  return {
    prisma: {
      user: { findUnique: async () => ({ tenantId: 'test-tenant', isActive: true, emailVerifiedAt: new Date() }) },
      $disconnect: async () => {},
    },
    tenantPrisma: () => db,
  };
});

import { dashboardRoutes } from '../../src/routes/dashboard';

let app: FastifyInstance;

beforeAll(async () => {
  app = Fastify();
  app.addHook('onRequest', async (request) => {
    // Stand in for JWT verification; authorization and route wiring are real.
    (request as any).jwtVerify = async () => {
      const role = request.headers['x-test-role'];
      if (typeof role !== 'string') throw new Error('No test identity');
      (request as any).user = { sub: 'test-user', tenantId: 'test-tenant', role };
    };
  });
  await app.register(dashboardRoutes, { prefix: '/api/dashboard' });
  await app.ready();
});

afterAll(async () => { await app.close(); });

describe('analytics access control with fake tenant data', () => {
  it.each(['OWNER', 'MANAGER'])('permits %s', async (role) => {
    const res = await app.inject({ method: 'GET', url: '/api/dashboard/analytics', headers: { 'x-test-role': role } });
    expect(res.statusCode).toBe(200);
    expect(res.json().success).toBe(true);
  });

  it.each(['RECEPTIONIST', 'STAFF', 'SHAREHOLDER', 'CHEF', 'UNKNOWN'])('forbids %s', async (role) => {
    const res = await app.inject({ method: 'GET', url: '/api/dashboard/analytics', headers: { 'x-test-role': role } });
    expect(res.statusCode).toBe(403);
  });

  it('rejects missing authentication', async () => {
    const res = await app.inject({ method: 'GET', url: '/api/dashboard/analytics' });
    expect(res.statusCode).toBe(401);
  });
});
