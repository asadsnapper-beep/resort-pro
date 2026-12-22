/**
 * Full demo tenant seed — rich data for every dashboard section.
 * Run: npx tsx src/scripts/seed-demo.ts
 */

import {
  PrismaClient, UserRole, RoomType, RoomStatus, StaffDepartment,
  BookingStatus, PaymentMethod, HousekeepingStatus, HousekeepingType,
  MaintenanceStatus, MaintenancePriority, MaintenanceIssueType,
  TicketStatus, TicketPriority, TicketCategory,
  VenueType, VenueBookingStatus, EventType,
  VehicleType, VehicleAvailability, RentalStatus,
} from '@prisma/client';
import bcrypt from 'bcryptjs';
import { randomBytes } from 'node:crypto';
import { purgeGuestDocumentFiles } from '../utils/guest-documents';

const prisma = new PrismaClient();

// ── Demo imagery ──────────────────────────────────────────────────────────────
// Every image slot in the demo gets filled. A tour where the rooms, the
// gallery, the menu and the public site are grey placeholder boxes reads as an
// unfinished product no matter how good the numbers next to them are.
//
// Unsplash, with the same photo ids the theme-preview page already uses, so
// the demo and the theme previews show one coherent resort. Their CDN is
// built for hotlinking and next.config.js already allows any https host, so
// no upload pipeline or asset checked into the repo is needed for this.
// `w=` is sized per slot to keep the demo quick to load.
const IMG = {
  hero:  'https://images.unsplash.com/photo-1566073771259-6a8506099945?w=1600&q=80',
  about: 'https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?w=1200&q=80',
  cover: 'https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9?w=1600&q=80',
  gallery: [
    'https://images.unsplash.com/photo-1571896349842-33c89424de2d?w=1000&q=80',
    'https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?w=1000&q=80',
    'https://images.unsplash.com/photo-1455587734955-081b22074882?w=1000&q=80',
    'https://images.unsplash.com/photo-1582719508461-905c673771fd?w=1000&q=80',
    'https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?w=1000&q=80',
    'https://images.unsplash.com/photo-1414235077428-338989a2e8c0?w=1000&q=80',
    'https://images.unsplash.com/photo-1540541338287-41700207dee6?w=1000&q=80',
    'https://images.unsplash.com/photo-1584132967334-10e028bd69f7?w=1000&q=80',
  ],
  // Two photos per room so the gallery/carousel on a room card has something
  // to page through rather than a single static frame.
  rooms: {
    standard: ['https://images.unsplash.com/photo-1631049307264-da0ec9d70304?w=1000&q=80', 'https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?w=1000&q=80'],
    deluxe:   ['https://images.unsplash.com/photo-1590490360182-c33d57733427?w=1000&q=80', 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?w=1000&q=80'],
    suite:    ['https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=1000&q=80', 'https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?w=1000&q=80'],
    villa:    ['https://images.unsplash.com/photo-1613490493576-7fde63acd811?w=1000&q=80', 'https://images.unsplash.com/photo-1615880484746-a134be9a6ecf?w=1000&q=80'],
    bungalow: ['https://images.unsplash.com/photo-1602002418082-a4443e081dd1?w=1000&q=80', 'https://images.unsplash.com/photo-1444201983204-c43cbd584d93?w=1000&q=80'],
  },
  food: {
    breakfast: 'https://images.unsplash.com/photo-1533089860892-a7c6f0a88666?w=600&q=80',
    lunch:     'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=600&q=80',
    dinner:    'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=600&q=80',
    seafood:   'https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?w=600&q=80',
    dessert:   'https://images.unsplash.com/photo-1551024506-0bccd828d307?w=600&q=80',
    beverage:  'https://images.unsplash.com/photo-1544145945-f90425340c7e?w=600&q=80',
  },
  packages: [
    'https://images.unsplash.com/photo-1540555700478-4be289fbecef?w=1000&q=80',
    'https://images.unsplash.com/photo-1530549387789-4c1017266635?w=1000&q=80',
    'https://images.unsplash.com/photo-1497366754035-f200968a6e72?w=1000&q=80',
    'https://images.unsplash.com/photo-1519046904884-53103b34b206?w=1000&q=80',
  ],
  venues: {
    conference: ['https://images.unsplash.com/photo-1517502884422-41eaead166d4?w=1000&q=80', 'https://images.unsplash.com/photo-1505373877841-8d25f7d46678?w=1000&q=80'],
    banquet:    ['https://images.unsplash.com/photo-1519671482749-fd09be7ccebf?w=1000&q=80', 'https://images.unsplash.com/photo-1464366400600-7168b8af9bc3?w=1000&q=80'],
    lawn:       ['https://images.unsplash.com/photo-1523438885200-e635ba2c371e?w=1000&q=80', 'https://images.unsplash.com/photo-1478146896981-b80fe463b330?w=1000&q=80'],
  },
  vehicles: {
    car:     ['https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=1000&q=80'],
    microbus:['https://images.unsplash.com/photo-1464219789935-c2d9d9aba644?w=1000&q=80'],
    bike:    ['https://images.unsplash.com/photo-1558981403-c5f9899a28bc?w=1000&q=80'],
    scooter: ['https://images.unsplash.com/photo-1571068316344-75bc76f77890?w=1000&q=80'],
    cycle:   ['https://images.unsplash.com/photo-1485965120184-e220f721d03e?w=1000&q=80'],
  },
  // Portraits for the team. The Team page, the notification feed and every
  // "assigned to" chip render an avatar, so eight initial-circles is the most
  // visible empty state left in the dashboard.
  staff: {
    owner:        'https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=200&q=80',
    manager:      'https://images.unsplash.com/photo-1573497019940-1c28c88b4f3e?w=200&q=80',
    receptionist: 'https://images.unsplash.com/photo-1531427186611-ecfd6d936c79?w=200&q=80',
    housekeeper:  'https://images.unsplash.com/photo-1580489944761-15a19d654956?w=200&q=80',
    shareholder:  'https://images.unsplash.com/photo-1560250097-0b93528c311a?w=200&q=80',
    marketer:     'https://images.unsplash.com/photo-1487412720507-e7ab37603c6f?w=200&q=80',
    developer:    'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=200&q=80',
    chef:         'https://images.unsplash.com/photo-1577219491135-ce391730fb2c?w=200&q=80',
  },
  // Portraits for guest testimonials on the public site.
  faces: [
    'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200&q=80',
    'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200&q=80',
    'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=200&q=80',
    'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&q=80',
    'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=200&q=80',
  ],
};

const roomImagesFor = (type: RoomType): string[] => {
  switch (type) {
    case RoomType.DELUXE:   return IMG.rooms.deluxe;
    case RoomType.SUITE:    return IMG.rooms.suite;
    case RoomType.VILLA:    return IMG.rooms.villa;
    case RoomType.BUNGALOW: return IMG.rooms.bungalow;
    default:                return IMG.rooms.standard;
  }
};

// The navbar renders the logo as `h-9 w-auto object-contain`, so a cropped
// photograph would sit there as a stray rectangle. An inline SVG wordmark is a
// real logo shape, needs no hosting, and cannot fail to load.
const DEMO_LOGO = 'data:image/svg+xml,%3Csvg%20xmlns%3D%22http%3A%2F%2Fwww.w3.org%2F2000%2Fsvg%22%20viewBox%3D%220%200%20232%2048%22%3E%3Cpath%20d%3D%22M8%2034c6-9%2012-9%2018%200s12%209%2018%200%22%20fill%3D%22none%22%20stroke%3D%22%23d4a853%22%20stroke-width%3D%223%22%20stroke-linecap%3D%22round%22%2F%3E%3Ccircle%20cx%3D%2226%22%20cy%3D%2215%22%20r%3D%226%22%20fill%3D%22%231a6b5e%22%2F%3E%3Ctext%20x%3D%2256%22%20y%3D%2224%22%20font-family%3D%22Georgia%2Cserif%22%20font-size%3D%2219%22%20font-weight%3D%22700%22%20fill%3D%22%231a6b5e%22%20letter-spacing%3D%221.5%22%3ECORAL%20BAY%3C%2Ftext%3E%3Ctext%20x%3D%2257%22%20y%3D%2238%22%20font-family%3D%22Helvetica%2CArial%2Csans-serif%22%20font-size%3D%229%22%20fill%3D%22%238a8375%22%20letter-spacing%3D%224.2%22%3ERESORT%3C%2Ftext%3E%3C%2Fsvg%3E';
const IMG_COVER = IMG.cover;
const IMG_GALLERY = IMG.gallery;

const d = (offsetDays: number, h = 12) => {
  const date = new Date();
  date.setDate(date.getDate() + offsetDays);
  date.setHours(h, 0, 0, 0);
  return date;
};

/**
 * A date pinned to a day inside the current (or a previous) calendar month.
 *
 * The dashboard's revenue figure sums payments by `processedAt >= startOfMonth`,
 * so day-offset dates are not good enough: seed on the 3rd and `d(-15)` lands in
 * the previous month, making "this month's revenue" collapse for no reason a
 * visitor could understand. Anchoring to the month directly keeps the headline
 * number stable whichever day the demo is refreshed.
 *
 * Days are clamped to 28 so February behaves like every other month.
 */
const monthDay = (monthsAgo: number, day: number, h = 12) => {
  const date = new Date();
  date.setDate(1); // set day first — going to a short month from the 31st would skip one
  date.setMonth(date.getMonth() - monthsAgo);
  date.setDate(Math.min(day, 28));
  date.setHours(h, 0, 0, 0);
  return date;
};
const thisMonth = (day: number, h = 12) => monthDay(0, day, h);
const lastMonth = (day: number, h = 12) => monthDay(1, day, h);

/** Yesterday, so a "collected today" payment never sits in the future. */
const notFuture = (date: Date) => (date.getTime() > Date.now() ? d(-1) : date);


/**
 * Seed inserts used to end in `.catch(softFail)`, which meant a broken row was
 * indistinguishable from a written one — the script printed "20 expenses" for a
 * table that had none, and nobody found out until the demo looked empty. These
 * still do not abort the run (one bad section should not cost the whole seed),
 * but every failure is now reported and summarised at the end.
 */
const seedFailures: string[] = [];
const softFail = (err: unknown) => {
  const msg = String((err as Error)?.message ?? err)
    .split('\n').map((l) => l.trim()).filter(Boolean).pop() ?? 'unknown error';
  seedFailures.push(msg);
};

/**
 * Seeds (or refreshes) the demo tenant.
 *
 * Exported so the daily refresh job can call it in-process — see
 * jobs/refresh-demo.ts. `refresh` forces a rebuild; left undefined it falls
 * back to the CLI flag / env var, which is how the deploy invokes it.
 */
export async function seedDemo(opts: { refresh?: boolean } = {}) {
  console.log('🎭 Seeding full demo tenant...\n');

  // ── Idempotency guard / refresh ───────────────────────────────────────────────
  // Operational data below uses create() (not upsert), so re-running would
  // duplicate bookings/payments/etc. Skip if the demo tenant is already seeded.
  // This makes the script safe to run on every deploy.
  //
  // `--refresh` (or SEED_DEMO_REFRESH=1) instead rebuilds it from scratch. The
  // demo's dates are all relative to the day it was seeded, so without this it
  // decays: arrivals drift into the past, "today" empties out, and within a
  // month a prospective customer is shown a dead resort. A daily refresh keeps
  // the tour looking like the business it is meant to be selling.
  const REFRESH = opts.refresh ?? (process.argv.includes('--refresh') || process.env.SEED_DEMO_REFRESH === '1');

  const existing = await prisma.tenant.findUnique({
    where: { slug: 'demo' },
    select: { id: true, isDemo: true, name: true },
  });

  if (existing && REFRESH) {
    // Deleting a tenant destroys every booking, guest and payment under it, so
    // this refuses to run unless the row is both the `demo` slug AND flagged
    // isDemo. A real resort must never reach this line, however the script is
    // invoked or whatever a future env var is set to.
    if (!existing.isDemo) {
      // Throws rather than exits: this now also runs inside the long-lived API
      // process, where process.exit() would take the whole server down.
      throw new Error(`Refusing to refresh: tenant "${existing.name}" (slug 'demo') is not flagged isDemo.`);
    }
    // Relations cascade from Tenant (migration 20260809000000_tenant_delete_cascade_relations),
    // so this clears operational data, config rows and users in one step —
    // everything below recreates them.
    // Staging is left holding orphaned ID scans otherwise — it already had
    // four against zero guest_documents rows.
    await purgeGuestDocumentFiles({ tenantId: existing.id });
    await prisma.tenant.delete({ where: { id: existing.id } });
    console.log('♻️  Refresh: previous demo tenant removed, rebuilding with today\'s dates…');
  } else if (existing) {
    const bookingCount = await prisma.booking.count({ where: { tenantId: existing.id } });
    if (bookingCount > 0) {
      // The demo is a resort that is already running, so it must not present
      // itself as one waiting to be set up. Signing in through the normal login
      // form sends a tenant with no onboardingCompletedAt to the setup wizard —
      // and this branch, not the upsert below, is the one that runs on a
      // deployed environment, so the correction has to live here too.
      if (existing.isDemo) {
        await prisma.tenant.updateMany({
          where: { id: existing.id, onboardingCompletedAt: null },
          data: { onboardingStep: 6, onboardingCompletedAt: new Date() },
        });
      }
      console.log(`✅ Demo tenant already seeded (${bookingCount} bookings). Skipping to avoid duplicates.`);
      console.log('   Run with --refresh to rebuild it with current dates.');
      return;
    }
  }

  // ── Demo Tenant ─────────────────────────────────────────────────────────────
  const demo = await prisma.tenant.upsert({
    where: { slug: 'demo' },
    update: {
      isDemo: true, plan: 'PROFESSIONAL', planStatus: 'active',
      logoUrl: DEMO_LOGO, coverImageUrl: IMG_COVER, galleryImages: IMG_GALLERY,
      // Seeded complete: everything the wizard would ask for is created below.
      onboardingStep: 6, onboardingCompletedAt: new Date(),
    },
    create: {
      name: 'Coral Bay Resort',
      slug: 'demo',
      plan: 'PROFESSIONAL',
      planStatus: 'active',
      isDemo: true,
      // The wizard exists to collect rooms, rates and contact details. This
      // script has just written all of them, so asking again would be asking a
      // visitor to set up a resort that is already running.
      onboardingStep: 6,
      onboardingCompletedAt: new Date(),
      // The discovery page (stay.resortpro.site) renders a card per resort;
      // without a cover the demo shows up as the one grey tile in the grid.
      logoUrl: DEMO_LOGO,
      coverImageUrl: IMG_COVER,
      galleryImages: IMG_GALLERY,
      phone: '+880-1700-000000',
      email: 'info@coralbay.demo',
      address: "1 Ocean Drive, Cox's Bazar, Bangladesh",
      currency: 'BDT',
      timezone: 'Asia/Dhaka',
      checkInTime: '14:00',
      checkOutTime: '11:00',
      taxRate: 10,
      smsEnabled: false,
      waEnabled: false,
      smsQuotaMonthly: 500,
      waQuotaMonthly: 200,
    },
  });
  console.log(`✅ Tenant: ${demo.name}`);

  // ── Demo Users ───────────────────────────────────────────────────────────────
  // The demo is entered through /try (POST /api/auth/demo-login), which needs
  // no password. A fixed password here was printed in this public repository,
  // so anyone could sign in through the normal login form and get a long-lived
  // session as the demo owner. Each run now gets a random one that nobody
  // knows. Set SEED_DEMO_PASSWORD only on a local machine if you want to sign
  // in to the demo with the ordinary form.
  const demoPassword = process.env.SEED_DEMO_PASSWORD || randomBytes(24).toString('base64');
  const passwordHash = await bcrypt.hash(demoPassword, 12);

  const demoOwner = await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'demo@resortpro.site' } },
    update: { avatarUrl: IMG.staff.owner },
    create: { tenantId: demo.id, email: 'demo@resortpro.site', passwordHash, avatarUrl: IMG.staff.owner, firstName: 'Demo', lastName: 'User', role: UserRole.OWNER },
  });

  const demoManager = await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'manager@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.manager },
    create: { tenantId: demo.id, email: 'manager@coralbay.demo', passwordHash, avatarUrl: IMG.staff.manager, firstName: 'Nasrin', lastName: 'Sultana', role: UserRole.MANAGER },
  });

  const demoStaff1 = await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'reception@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.receptionist },
    create: { tenantId: demo.id, email: 'reception@coralbay.demo', passwordHash, avatarUrl: IMG.staff.receptionist, firstName: 'Rubel', lastName: 'Mia', role: UserRole.RECEPTIONIST },
  });

  const demoStaff2 = await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'hk@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.housekeeper },
    create: { tenantId: demo.id, email: 'hk@coralbay.demo', passwordHash, avatarUrl: IMG.staff.housekeeper, firstName: 'Rina', lastName: 'Akter', role: UserRole.STAFF },
  });

  await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'partner@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.shareholder },
    create: { tenantId: demo.id, email: 'partner@coralbay.demo', passwordHash, avatarUrl: IMG.staff.shareholder, firstName: 'Rafiq', lastName: 'Ahmed', role: UserRole.SHAREHOLDER },
  });

  await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'marketer@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.marketer },
    create: { tenantId: demo.id, email: 'marketer@coralbay.demo', passwordHash, avatarUrl: IMG.staff.marketer, firstName: 'Mitu', lastName: 'Islam', role: UserRole.MARKETER },
  });

  await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'dev@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.developer },
    create: { tenantId: demo.id, email: 'dev@coralbay.demo', passwordHash, avatarUrl: IMG.staff.developer, firstName: 'Shanto', lastName: 'Das', role: UserRole.DEVELOPER },
  });

  await prisma.user.upsert({
    where: { tenantId_email: { tenantId: demo.id, email: 'chef@coralbay.demo' } },
    update: { avatarUrl: IMG.staff.chef },
    create: { tenantId: demo.id, email: 'chef@coralbay.demo', passwordHash, avatarUrl: IMG.staff.chef, firstName: 'Karim', lastName: 'Molla', role: UserRole.CHEF },
  });

  console.log('✅ Users (owner, manager, receptionist, staff, partner, marketer, developer, chef)');

  // ── Staff Records ─────────────────────────────────────────────────────────────
  await prisma.staff.upsert({ where: { userId: demoOwner.id }, update: {}, create: { tenantId: demo.id, userId: demoOwner.id, department: StaffDepartment.MANAGEMENT, position: 'Resort Owner', hireDate: new Date('2022-01-01') } });
  await prisma.staff.upsert({ where: { userId: demoManager.id }, update: {}, create: { tenantId: demo.id, userId: demoManager.id, department: StaffDepartment.MANAGEMENT, position: 'General Manager', hireDate: new Date('2022-03-15') } });
  const staff1 = await prisma.staff.upsert({ where: { userId: demoStaff1.id }, update: {}, create: { tenantId: demo.id, userId: demoStaff1.id, department: StaffDepartment.FRONT_DESK, position: 'Senior Receptionist', hireDate: new Date('2022-06-01') } });
  const staff2 = await prisma.staff.upsert({ where: { userId: demoStaff2.id }, update: {}, create: { tenantId: demo.id, userId: demoStaff2.id, department: StaffDepartment.HOUSEKEEPING, position: 'Housekeeping Supervisor', hireDate: new Date('2023-01-10') } });
  console.log('✅ Staff records');

  // ── Rooms ────────────────────────────────────────────────────────────────────
  // Room status drives the dashboard's occupancy figure directly
  // (occupancy = OCCUPIED / active rooms), and the demo exists to show a resort
  // worth running. Eight of ten sold, one being turned over, one free reads as a
  // strong week — a fuller board would look staged, an emptier one dead.
  // The eight OCCUPIED rooms match the eight CHECKED_IN bookings below.

  const roomsData = [
    { number: '101', name: 'Sea View Standard',   type: RoomType.STANDARD, floor: 1, maxOccupancy: 2, basePrice: 4500,  status: RoomStatus.OCCUPIED  },
    { number: '102', name: 'Sea View Standard',   type: RoomType.STANDARD, floor: 1, maxOccupancy: 2, basePrice: 4500,  status: RoomStatus.OCCUPIED  },
    { number: '103', name: 'Garden Standard',     type: RoomType.STANDARD, floor: 1, maxOccupancy: 2, basePrice: 3800,  status: RoomStatus.CLEANING  },
    { number: '201', name: 'Ocean Deluxe',        type: RoomType.DELUXE,   floor: 2, maxOccupancy: 3, basePrice: 7500,  status: RoomStatus.OCCUPIED  },
    { number: '202', name: 'Ocean Deluxe',        type: RoomType.DELUXE,   floor: 2, maxOccupancy: 3, basePrice: 7500,  status: RoomStatus.OCCUPIED  },
    { number: '301', name: 'Sunset Suite',        type: RoomType.SUITE,    floor: 3, maxOccupancy: 4, basePrice: 14000, status: RoomStatus.OCCUPIED  },
    { number: '302', name: 'Honeymoon Suite',     type: RoomType.SUITE,    floor: 3, maxOccupancy: 2, basePrice: 16000, status: RoomStatus.OCCUPIED  },
    { number: 'V1',  name: 'Beachfront Villa',    type: RoomType.VILLA,    floor: 0, maxOccupancy: 6, basePrice: 28000, status: RoomStatus.OCCUPIED  },
    { number: 'V2',  name: 'Garden Pool Villa',   type: RoomType.VILLA,    floor: 0, maxOccupancy: 6, basePrice: 24000, status: RoomStatus.OCCUPIED  },
    { number: 'C1',  name: 'Tropical Bungalow',   type: RoomType.BUNGALOW, floor: 0, maxOccupancy: 2, basePrice: 9500,  status: RoomStatus.AVAILABLE },
  ];

  const createdRooms: any[] = [];
  for (const room of roomsData) {
    const r = await prisma.room.upsert({
      where: { tenantId_number: { tenantId: demo.id, number: room.number } },
      // Photos are pushed on update too: an already-seeded demo predates this
      // and would otherwise keep showing empty room cards forever.
      update: { status: room.status, images: roomImagesFor(room.type) },
      create: { tenantId: demo.id, ...room, amenities: ['WiFi', 'AC', 'Smart TV', 'Mini Bar'], images: roomImagesFor(room.type) },
    });
    createdRooms.push(r);
  }
  console.log(`✅ ${createdRooms.length} rooms`);

  // ── Rate Plans ────────────────────────────────────────────────────────────────
  // RatePlan has no `description` or `multiplier` column — passing them made
  // every one of these fail silently, so the demo had no rate plans at all.
  // `price` is the nightly rate the plan actually charges; the old `price: 0`
  // would have shown a resort selling rooms for nothing even had they saved.
  const ratePlans = [
    { name: 'Best Available Rate',  type: 'STANDARD'   as const, price: 7500, minNights: 1, isActive: true },
    { name: 'Non-Refundable Rate',  type: 'PROMO'      as const, price: 6375, minNights: 1, isActive: true },
    { name: 'Weekly Saver',         type: 'PROMO'      as const, price: 6000, minNights: 7, isActive: true },
    { name: 'Early Bird (30 days)', type: 'EARLY_BIRD' as const, price: 6750, minNights: 2, isActive: true },
    { name: 'Weekend Premium',      type: 'WEEKEND'    as const, price: 9000, minNights: 2, isActive: true },
  ];
  let ratePlansCreated = 0;
  for (const rp of ratePlans) {
    await prisma.ratePlan.create({ data: { tenantId: demo.id, ...rp } });
    ratePlansCreated++;
  }
  console.log(`✅ ${ratePlansCreated} rate plans`);

  // ── Packages ─────────────────────────────────────────────────────────────────
  const packages = [
    { name: 'Romantic Getaway', description: 'Perfect for couples — includes couple spa, candlelit dinner, and rose petal room decor.', price: 8500, isActive: true, inclusions: ['Couple Spa (60 min)', 'Candlelit Dinner', 'Rose Petal Decoration', 'Late Checkout (2 PM)', 'Welcome Drink'] },
    { name: 'Family Fun Package', description: 'Everything your family needs — water sports, kids club, and buffet breakfast included.', price: 12000, isActive: true, inclusions: ['Buffet Breakfast (daily)', 'Water Sports Session', 'Kids Club Access', 'Family Room Upgrade', 'Airport Transfer'] },
    { name: 'Business Stay', description: 'For the corporate traveler — fast WiFi, meeting room access, and express laundry.', price: 6000, isActive: true, inclusions: ['Meeting Room (2hrs)', 'Express Laundry', 'Airport Transfer', 'Daily Breakfast', 'High-Speed WiFi'] },
    { name: 'Honeymoon Bliss', description: 'Start your new journey in paradise — champagne, spa, and a private beach picnic.', price: 22000, isActive: true, inclusions: ['Champagne on Arrival', 'Private Beach Picnic', 'Couple Spa (90 min)', 'Honeymoon Suite Upgrade', 'Professional Photo Session'] },
  ];
  for (const [i, pkg] of packages.entries()) {
    await prisma.package.create({
      data: { tenantId: demo.id, ...pkg, imageUrl: IMG.packages[i % IMG.packages.length] },
    }).catch(softFail);
  }
  console.log('✅ Packages');

  // ── Venues + event bookings ─────────────────────────────────────────────────
  // Conference room and banquet hall were the two things named as "what a guest
  // needs to see" for the public site, and until now the module was empty in the
  // demo — so the Venues page and any theme's venue widget rendered nothing.
  const venuesData = [
    {
      name: 'Coral Conference Hall', type: VenueType.INDOOR, capacity: 120,
      description: 'Sea-facing hall with projector, PA system and breakout corner — the corporate offsite room.',
      photos: IMG.venues.conference,
      amenities: ['Projector + Screen', 'PA System', 'Whiteboard', 'AC', 'High-Speed WiFi', 'Tea/Coffee Station'],
      halfDayRate: 18000, fullDayRate: 30000, hourlyRate: 4000, overtimeRate: 5000,
    },
    {
      name: 'Pearl Banquet Hall', type: VenueType.INDOOR, capacity: 300,
      description: 'Chandelier-lit banquet hall for weddings and receptions, with stage and bridal room.',
      photos: IMG.venues.banquet,
      amenities: ['Stage', 'Bridal Room', 'In-house Catering', 'Sound System', 'Valet Parking'],
      halfDayRate: 45000, fullDayRate: 80000, hourlyRate: 12000, overtimeRate: 15000,
    },
    {
      name: 'Sunset Beach Lawn', type: VenueType.OUTDOOR, capacity: 400,
      description: 'Open lawn on the sand — sunset ceremonies, mehendi nights and corporate barbecues.',
      photos: IMG.venues.lawn,
      amenities: ['Open Air', 'Fairy Lighting', 'BBQ Setup', 'Backup Generator', 'Beach Access'],
      halfDayRate: 35000, fullDayRate: 60000, hourlyRate: 9000, overtimeRate: 12000,
    },
  ];

  const createdVenues: { id: string; name: string }[] = [];
  for (const [i, v] of venuesData.entries()) {
    const venue = await prisma.venue.create({
      data: { tenantId: demo.id, ...v, sortOrder: i },
    }).catch(softFail);
    if (venue) createdVenues.push({ id: venue.id, name: venue.name });
  }

  // Events span last month → next month so the calendar has history, today and
  // pipeline rather than one lonely marker.
  const venueBookingsData = [
    { venue: 0, clientName: 'Beximco Pharma — Sales Offsite', clientPhone: '+8801711002200', eventType: EventType.CORPORATE, date: monthDay(1, 12), startTime: '09:00', endTime: '17:00', guestCount: 95,  baseAmount: 30000, addonsAmount: 22000, paidAmount: 52000, addons: { catering: 19000, stationery: 3000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 1, clientName: 'Tanjina & Rakib Wedding',        clientPhone: '+8801811334455', eventType: EventType.WEDDING,   date: monthDay(1, 22), startTime: '17:00', endTime: '23:00', guestCount: 280, baseAmount: 80000, addonsAmount: 145000, paidAmount: 225000, addons: { catering: 120000, decoration: 25000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 2, clientName: 'Coral Bay Staff Iftar',           clientPhone: '+8801911556677', eventType: EventType.SOCIAL,    date: monthDay(0, 6),  startTime: '17:30', endTime: '20:30', guestCount: 60,  baseAmount: 35000, addonsAmount: 18000, paidAmount: 53000, addons: { catering: 18000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 0, clientName: 'Grameenphone Regional Training',  clientPhone: '+8801611778899', eventType: EventType.CORPORATE, date: monthDay(0, 15), startTime: '10:00', endTime: '16:00', guestCount: 70,  baseAmount: 30000, addonsAmount: 12000, paidAmount: 21000, addons: { catering: 12000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 1, clientName: 'Sadia 30th Birthday',             clientPhone: '+8801511889900', eventType: EventType.BIRTHDAY,  date: monthDay(0, 24), startTime: '19:00', endTime: '23:00', guestCount: 120, baseAmount: 80000, addonsAmount: 40000, paidAmount: 36000, addons: { catering: 32000, decoration: 8000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 2, clientName: 'Ahmed–Nawal Reception',           clientPhone: '+8801311223344', eventType: EventType.WEDDING,   date: monthDay(-1, 8), startTime: '18:00', endTime: '23:30', guestCount: 350, baseAmount: 60000, addonsAmount: 165000, paidAmount: 60000, addons: { catering: 140000, decoration: 25000 }, status: VenueBookingStatus.CONFIRMED },
    { venue: 0, clientName: 'BRAC Bank Quarterly Review',      clientPhone: '+8801411556600', eventType: EventType.CORPORATE, date: monthDay(-1, 19), startTime: '09:30', endTime: '13:30', guestCount: 45, baseAmount: 18000, addonsAmount: 6000, paidAmount: 0, addons: { catering: 6000 }, status: VenueBookingStatus.TENTATIVE },
  ];

  for (const vb of venueBookingsData) {
    const venue = createdVenues[vb.venue];
    if (!venue) continue;
    const { venue: _slot, ...rest } = vb;
    await prisma.venueBooking.create({
      data: {
        tenantId: demo.id,
        venueId: venue.id,
        ...rest,
        totalAmount: vb.baseAmount + vb.addonsAmount,
        createdBy: demoOwner.id,
      },
    }).catch(softFail);
  }
  console.log(`✅ Venues + ${venueBookingsData.length} event bookings`);

  // ── Vehicles + rentals ──────────────────────────────────────────────────────
  // The bike rental was the other module called out for the public site. One of
  // each class, with two out on rent right now so the fleet board is not all
  // green.
  const vehiclesData = [
    { type: VehicleType.CAR,      name: 'Toyota Premio (AC Sedan)',   registrationNumber: 'DHAKA METRO GA 15-2244', capacity: 4, hourlyRate: 700,  dailyRate: 5500, depositAmount: 5000, availability: VehicleAvailability.RENTED,      photos: IMG.vehicles.car,      notes: 'Airport transfer favourite. Driver included.' },
    { type: VehicleType.VAN,      name: 'Hiace Microbus (11 seat)',   registrationNumber: 'DHAKA METRO CHA 11-8890', capacity: 11, hourlyRate: 1100, dailyRate: 8500, depositAmount: 8000, availability: VehicleAvailability.AVAILABLE,   photos: IMG.vehicles.microbus, notes: 'Group tours and Himchari day trips.' },
    { type: VehicleType.BIKE,     name: 'Yamaha FZ-S 150',            registrationNumber: "COX'S BAZAR LA 12-3456",  capacity: 2, hourlyRate: 250,  dailyRate: 1500, depositAmount: 3000, availability: VehicleAvailability.RENTED,      photos: IMG.vehicles.bike,     notes: 'Helmet + rain cover provided. Licence required.' },
    { type: VehicleType.SCOOTY,   name: 'Honda Dio Scooter',          registrationNumber: "COX'S BAZAR LA 14-7789",  capacity: 2, hourlyRate: 180,  dailyRate: 1100, depositAmount: 2500, availability: VehicleAvailability.AVAILABLE,   photos: IMG.vehicles.scooter,  notes: 'Automatic — the easy option for the marine drive.' },
    { type: VehicleType.BICYCLE,  name: 'Beach Cruiser Bicycle',      registrationNumber: null,                      capacity: 1, hourlyRate: 80,   dailyRate: 400,  depositAmount: 500,  availability: VehicleAvailability.AVAILABLE,   photos: IMG.vehicles.cycle,    notes: 'Free for the first hour with any villa booking.' },
    { type: VehicleType.CAR,      name: 'Nissan X-Trail (SUV)',       registrationNumber: 'DHAKA METRO GHA 17-5512', capacity: 5, hourlyRate: 950,  dailyRate: 7500, depositAmount: 7000, availability: VehicleAvailability.MAINTENANCE, photos: IMG.vehicles.car,      notes: 'In for a brake service — back on the road Monday.' },
  ];

  const createdVehicles: { id: string; name: string }[] = [];
  for (const v of vehiclesData) {
    const vehicle = await prisma.vehicle.create({ data: { tenantId: demo.id, ...v } }).catch(softFail);
    if (vehicle) createdVehicles.push({ id: vehicle.id, name: vehicle.name });
  }

  // The two OUT rentals are the two vehicles marked RENTED above, so the fleet
  // status and the rental list agree with each other.
  const rentalsData = [
    { vehicle: 0, guestName: 'James Miller',   guestPhone: '+8801700111222', startAt: d(-1, 9),  endAt: d(1, 18),  status: RentalStatus.OUT,      rate: 5500, totalAmount: 16500, depositCollected: 5000, odometerOut: 84210, fuelOut: 'Full',      conditionNotesOut: 'Minor scratch on rear bumper, noted at handover.' },
    { vehicle: 2, guestName: 'Priya Sharma',   guestPhone: '+8801700333444', startAt: d(0, 8),   endAt: d(0, 20),  status: RentalStatus.OUT,      rate: 1500, totalAmount: 1500,  depositCollected: 3000, odometerOut: 12480, fuelOut: 'Half',      conditionNotesOut: 'Helmet and rain cover issued.' },
    { vehicle: 1, guestName: 'Chen Family',    guestPhone: '+8801700555666', startAt: d(2, 7),   endAt: d(2, 21),  status: RentalStatus.RESERVED,  rate: 8500, totalAmount: 8500,  depositCollected: 0 },
    { vehicle: 3, guestName: 'Nusrat Jahan',   guestPhone: '+8801700777888', startAt: d(3, 10),  endAt: d(4, 10),  status: RentalStatus.RESERVED,  rate: 1100, totalAmount: 2200,  depositCollected: 0 },
    { vehicle: 4, guestName: 'Daniel Okafor',  guestPhone: '+8801700999000', startAt: d(-4, 16), endAt: d(-4, 18), status: RentalStatus.RETURNED, rate: 80,   totalAmount: 160,   depositCollected: 500,  depositReturned: 500, odometerOut: 0, odometerIn: 0, actualReturnAt: d(-4, 18), billed: true },
    { vehicle: 0, guestName: 'Michael Chen',   guestPhone: '+8801700222333', startAt: d(-9, 8),  endAt: d(-7, 19), status: RentalStatus.RETURNED, rate: 5500, totalAmount: 16500, depositCollected: 5000, depositReturned: 5000, odometerOut: 83640, odometerIn: 84210, fuelOut: 'Full', fuelIn: 'Half', actualReturnAt: d(-7, 19), billed: true },
    { vehicle: 2, guestName: 'Arif Hossain',   guestPhone: '+8801700444555', startAt: d(-14, 9), endAt: d(-12, 9), status: RentalStatus.RETURNED, rate: 1500, totalAmount: 3000,  depositCollected: 3000, depositReturned: 2700, odometerOut: 12100, odometerIn: 12480, actualReturnAt: d(-12, 11), billed: true, conditionNotesIn: 'Returned 2 hrs late — ৳300 held from deposit.' },
  ];

  for (const r of rentalsData) {
    const vehicle = createdVehicles[r.vehicle];
    if (!vehicle) continue;
    const { vehicle: _slot, ...rest } = r;
    await prisma.vehicleRental.create({
      data: { tenantId: demo.id, vehicleId: vehicle.id, ...rest },
    }).catch(softFail);
  }
  console.log(`✅ Vehicles + ${rentalsData.length} rentals`);

  // ── Guests ───────────────────────────────────────────────────────────────────
  // `dateOfBirth` is set because without it the CRM's birthday trigger can
  // never fire here: its audience query matches on the month and day of this
  // column, so ten guests with none meant "Nothing to send today" on every day
  // of the year and a feature that reads as broken rather than unfed.
  //
  // `bornToday` is relative to seed time, the same way the bookings below are.
  // Seed data chosen to exercise a real feature is not a claim that something
  // happened — the sends themselves are still only what the sender records.
  const bornToday = (year: number) => {
    const n = new Date();
    return new Date(Date.UTC(year, n.getMonth(), n.getDate(), 12));
  };
  const born = (y: number, m: number, d: number) => new Date(Date.UTC(y, m - 1, d, 12));

  const guestData = [
    { firstName: 'Karim',   lastName: 'Hossain',   email: 'karim@example.com',   phone: '+8801711111111', nationality: 'BD', address: "Cox's Bazar", dateOfBirth: bornToday(1986) },
    { firstName: 'Rina',    lastName: 'Begum',     email: 'rina@example.com',    phone: '+8801811111112', nationality: 'BD', address: 'Dhaka', dateOfBirth: born(1991, 4, 18) },
    { firstName: 'James',   lastName: 'Miller',    email: 'james@example.com',   phone: '+447911111111',  nationality: 'GB', address: 'London', dateOfBirth: born(1979, 9, 2) },
    { firstName: 'Priya',   lastName: 'Sharma',    email: 'priya@example.com',   phone: '+919811111111',  nationality: 'IN', address: 'Mumbai', dateOfBirth: born(1994, 1, 23) },
    { firstName: 'Ahmed',   lastName: 'Rahman',    email: 'ahmed@example.com',   phone: '+8801911111113', nationality: 'BD', address: 'Chittagong', dateOfBirth: born(1983, 11, 7) },
    { firstName: 'Sara',    lastName: 'Khan',      email: 'sara@example.com',    phone: '+8801611111114', nationality: 'BD', address: 'Sylhet', dateOfBirth: born(1996, 6, 30) },
    { firstName: 'Michael', lastName: 'Chen',      email: 'michael@example.com', phone: '+6591111111',    nationality: 'SG', address: 'Singapore', dateOfBirth: born(1974, 3, 11) },
    { firstName: 'Fatema',  lastName: 'Akter',     email: 'fatema@example.com',  phone: '+8801511111115', nationality: 'BD', address: 'Dhaka', dateOfBirth: born(1988, 8, 5) },
    { firstName: 'Tanvir',  lastName: 'Islam',     email: 'tanvir@example.com',  phone: '+8801311111116', nationality: 'BD', address: 'Rajshahi', dateOfBirth: born(1992, 12, 19) },
    { firstName: 'Nadia',   lastName: 'Chowdhury', email: 'nadia@example.com',   phone: '+8801211111117', nationality: 'BD', address: 'Dhaka', dateOfBirth: born(1981, 2, 14) },
    // Guest 10 exists for the ANNIVERSARY trigger and nothing else. It wants a
    // first checkout 355–375 days ago AND nothing in the last 60, and none of
    // the ten above can be both — every one of them has a stay inside the last
    // month, because the rest of this file is built around today's board. So
    // the trigger had no candidate at all.
    { firstName: 'Shireen', lastName: 'Kabir',     email: 'shireen@example.com', phone: '+8801711111119', nationality: 'BD', address: 'Khulna', dateOfBirth: born(1984, 6, 12) },
  ];

  const createdGuests: any[] = [];
  for (const g of guestData) {
    const guest = await prisma.guest.upsert({
      where: { tenantId_email: { tenantId: demo.id, email: g.email } },
      update: {},
      create: { tenantId: demo.id, ...g },
    });
    createdGuests.push(guest);
  }
  console.log(`✅ ${createdGuests.length} guests`);

  // ── Bookings + Payments ───────────────────────────────────────────────────────
  // A visitor judges the product on one screen: today's board and this month's
  // money. So the set below is built backwards from the dashboard's own queries
  // — arrivals need `checkIn` inside today with CONFIRMED status, departures
  // need `checkOut` inside today with CHECKED_IN, occupancy needs eight rooms
  // held, and revenue needs paid Payment rows dated inside this calendar month.
  // `payAt` is the date money actually changed hands; it defaults to check-in.
  type Seed = {
    g: number; r: number; ci: Date; co: Date; status: BookingStatus;
    total: number; paid: number; adults: number; ch: number; cn: string;
    src: string; payAt?: Date; notes?: string;
  };

  /** Historical stays: money in the bank, and the graphs behind it. */
  const past = (
    n: number, g: number, r: number, monthsAgo: number, day: number,
    nights: number, total: number, src: string,
  ): Seed => ({
    g, r,
    ci: monthDay(monthsAgo, day),
    co: monthDay(monthsAgo, day + nights),
    status: BookingStatus.CHECKED_OUT,
    total, paid: total, adults: 2, ch: 0,
    cn: `CBR-H-${String(n).padStart(3, '0')}`,
    src,
    payAt: monthDay(monthsAgo, day),
  });

  const bookingsData: Seed[] = [
    // ── In-house right now — these eight match the eight OCCUPIED rooms ──────
    { g: 0, r: 0, ci: d(-2), co: d(2),  status: BookingStatus.CHECKED_IN, total: 18000,  paid: 18000,  adults: 2, ch: 0, cn: 'CBR-2026-001', src: 'DIRECT' },
    { g: 4, r: 1, ci: d(-1), co: d(3),  status: BookingStatus.CHECKED_IN, total: 18000,  paid: 9000,   adults: 2, ch: 1, cn: 'CBR-2026-002', src: 'BOOKING_COM' },
    { g: 6, r: 3, ci: d(-3), co: d(0),  status: BookingStatus.CHECKED_IN, total: 22500,  paid: 22500,  adults: 2, ch: 0, cn: 'CBR-2026-003', src: 'AIRBNB' },
    { g: 7, r: 4, ci: d(-1), co: d(4),  status: BookingStatus.CHECKED_IN, total: 37500,  paid: 20000,  adults: 3, ch: 1, cn: 'CBR-2026-004', src: 'DIRECT' },
    { g: 2, r: 5, ci: d(-4), co: d(0),  status: BookingStatus.CHECKED_IN, total: 56000,  paid: 56000,  adults: 2, ch: 2, cn: 'CBR-2026-005', src: 'DIRECT' },
    { g: 5, r: 6, ci: d(-2), co: d(5),  status: BookingStatus.CHECKED_IN, total: 112000, paid: 56000,  adults: 2, ch: 0, cn: 'CBR-2026-006', src: 'DIRECT' },
    { g: 3, r: 7, ci: d(-5), co: d(1),  status: BookingStatus.CHECKED_IN, total: 168000, paid: 168000, adults: 5, ch: 2, cn: 'CBR-2026-007', src: 'AIRBNB' },
    { g: 9, r: 8, ci: d(-1), co: d(6),  status: BookingStatus.CHECKED_IN, total: 168000, paid: 84000,  adults: 4, ch: 2, cn: 'CBR-2026-008', src: 'BOOKING_COM' },

    // ── Arriving today — this is what fills "Today's Arrivals" ───────────────
    { g: 1, r: 9, ci: d(0),  co: d(3),  status: BookingStatus.CONFIRMED, total: 28500, paid: 28500, adults: 2, ch: 0, cn: 'CBR-2026-009', src: 'DIRECT' },
    { g: 8, r: 2, ci: d(0),  co: d(2),  status: BookingStatus.CONFIRMED, total: 7600,  paid: 3800,  adults: 2, ch: 0, cn: 'CBR-2026-010', src: 'WALK_IN' },
    { g: 5, r: 3, ci: d(0),  co: d(4),  status: BookingStatus.CONFIRMED, total: 30000, paid: 30000, adults: 2, ch: 1, cn: 'CBR-2026-011', src: 'BOOKING_COM' },

    // ── Upcoming — a booked-out week ahead ───────────────────────────────────
    { g: 2, r: 0, ci: d(1),  co: d(4),  status: BookingStatus.CONFIRMED, total: 13500,  paid: 6750,  adults: 2, ch: 0, cn: 'CBR-2026-012', src: 'DIRECT' },
    { g: 6, r: 5, ci: d(2),  co: d(6),  status: BookingStatus.CONFIRMED, total: 56000,  paid: 56000, adults: 2, ch: 0, cn: 'CBR-2026-013', src: 'DIRECT' },
    { g: 0, r: 7, ci: d(3),  co: d(7),  status: BookingStatus.CONFIRMED, total: 112000, paid: 56000, adults: 4, ch: 2, cn: 'CBR-2026-014', src: 'AIRBNB' },
    { g: 4, r: 4, ci: d(4),  co: d(7),  status: BookingStatus.CONFIRMED, total: 22500,  paid: 22500, adults: 2, ch: 0, cn: 'CBR-2026-015', src: 'BOOKING_COM' },
    { g: 7, r: 6, ci: d(6),  co: d(9),  status: BookingStatus.CONFIRMED, total: 48000,  paid: 24000, adults: 2, ch: 0, cn: 'CBR-2026-016', src: 'DIRECT' },
    { g: 3, r: 8, ci: d(8),  co: d(12), status: BookingStatus.CONFIRMED, total: 96000,  paid: 48000, adults: 4, ch: 1, cn: 'CBR-2026-017', src: 'DIRECT' },
    { g: 9, r: 1, ci: d(9),  co: d(11), status: BookingStatus.CONFIRMED, total: 9000,   paid: 0,     adults: 2, ch: 0, cn: 'CBR-2026-018', src: 'WALK_IN' },
    { g: 1, r: 5, ci: d(12), co: d(16), status: BookingStatus.CONFIRMED, total: 56000,  paid: 28000, adults: 2, ch: 0, cn: 'CBR-2026-019', src: 'DIRECT' },

    // ── This month, already collected ────────────────────────────────────────
    past(1,  0, 0, 0, 2,  3, 13500,  'DIRECT'),
    past(2,  1, 3, 0, 3,  2, 15000,  'BOOKING_COM'),
    past(3,  2, 7, 0, 4,  3, 84000,  'AIRBNB'),
    past(4,  3, 6, 0, 5,  2, 32000,  'DIRECT'),
    past(5,  4, 2, 0, 6,  4, 15200,  'WALK_IN'),
    past(6,  5, 8, 0, 7,  3, 72000,  'DIRECT'),
    past(7,  6, 1, 0, 9,  2, 9000,   'DIRECT'),
    past(8,  7, 5, 0, 10, 3, 42000,  'BOOKING_COM'),
    past(9,  8, 4, 0, 11, 2, 15000,  'DIRECT'),
    past(10, 9, 7, 0, 12, 4, 112000, 'DIRECT'),
    past(11, 0, 6, 0, 14, 2, 32000,  'AIRBNB'),
    past(12, 2, 0, 0, 15, 3, 13500,  'DIRECT'),
    past(13, 4, 8, 0, 16, 2, 48000,  'DIRECT'),
    past(14, 6, 3, 0, 18, 3, 22500,  'BOOKING_COM'),
    past(15, 8, 5, 0, 19, 2, 28000,  'DIRECT'),
    past(16, 1, 9, 0, 20, 3, 28500,  'WALK_IN'),

    // ── Last month, for the growth comparison ────────────────────────────────
    // Deliberately close to this month's total. A demo showing +180% growth
    // reads as invented data; a strong-but-plausible high-teens rise is what a
    // real resort having a good season looks like, and it is what a prospective
    // buyer will believe.
    past(20, 0, 7, 1, 3,  3, 84000,  'DIRECT'),
    past(21, 1, 5, 1, 5,  2, 28000,  'AIRBNB'),
    past(22, 2, 4, 1, 7,  4, 30000,  'DIRECT'),
    past(23, 3, 6, 1, 9,  2, 32000,  'BOOKING_COM'),
    past(24, 4, 8, 1, 11, 3, 72000,  'DIRECT'),
    past(25, 5, 0, 1, 13, 2, 9000,   'WALK_IN'),
    past(26, 6, 2, 1, 15, 3, 11400,  'DIRECT'),
    past(27, 7, 9, 1, 17, 2, 19000,  'DIRECT'),
    past(28, 8, 3, 1, 19, 3, 22500,  'BOOKING_COM'),
    past(29, 9, 7, 1, 21, 4, 112000, 'AIRBNB'),
    past(30, 0, 1, 1, 23, 2, 9000,   'DIRECT'),
    past(31, 2, 5, 1, 25, 3, 42000,  'DIRECT'),
    past(32, 1, 7, 1, 4,  3, 84000,  'DIRECT'),
    past(33, 3, 8, 1, 6,  4, 96000,  'AIRBNB'),
    past(34, 5, 5, 1, 8,  3, 42000,  'DIRECT'),
    past(35, 7, 6, 1, 10, 2, 32000,  'BOOKING_COM'),
    past(36, 9, 4, 1, 12, 3, 22500,  'DIRECT'),
    past(37, 2, 7, 1, 14, 4, 112000, 'DIRECT'),
    past(38, 4, 3, 1, 16, 2, 15000,  'WALK_IN'),
    past(39, 6, 8, 1, 18, 3, 72000,  'DIRECT'),
    past(40, 8, 5, 1, 20, 2, 28000,  'AIRBNB'),
    past(41, 0, 6, 1, 22, 3, 48000,  'DIRECT'),
    past(42, 1, 9, 1, 24, 2, 19000,  'DIRECT'),
    past(43, 3, 0, 1, 26, 3, 13500,  'BOOKING_COM'),
    past(44, 5, 7, 1, 25, 2, 56000,  'DIRECT'),

    // Her only stay, a year back. Twelve months ago plus three nights lands
    // between 355 and 375 days whichever day the demo is refreshed, so she
    // stays a candidate for about three weeks rather than one exact date.
    past(45, 10, 0, 12, 15, 3, 9500, 'DIRECT'),

    // ── The honest bits — a real resort loses some too ───────────────────────
    { g: 8, r: 1, ci: d(-5), co: d(-2), status: BookingStatus.CANCELLED, total: 9000,  paid: 0, adults: 2, ch: 0, cn: 'CBR-2026-090', src: 'BOOKING_COM', notes: 'Guest requested cancellation' },
    { g: 3, r: 2, ci: d(-8), co: d(-6), status: BookingStatus.NO_SHOW,   total: 7600,  paid: 0, adults: 2, ch: 0, cn: 'CBR-2026-091', src: 'WALK_IN',     notes: 'Guest never arrived' },
  ];

  const createdBookings: any[] = [];
  for (const b of bookingsData) {
    const existing = await prisma.booking.findFirst({ where: { tenantId: demo.id, confirmationNo: b.cn } });
    if (!existing) {
      // paymentStatus must reflect paid vs total — GET /bookings/:id/invoice and
      // the balance-consistency audit (scripts/audit-balances.ts) both check
      // this against the actual Payment rows below, so it has to be right.
      const paymentStatus =
        b.paid <= 0 ? 'PENDING' :
        b.paid >= b.total ? 'PAID' : 'PARTIAL';

      const booking = await prisma.booking.create({
        data: {
          tenantId: demo.id,
          guestId: createdGuests[b.g].id,
          roomId: createdRooms[b.r].id,
          checkIn: b.ci,
          checkOut: b.co,
          status: b.status,
          adults: b.adults,
          children: b.ch,
          totalAmount: b.total,
          paidAmount: b.paid,
          paymentStatus: paymentStatus as any,
          confirmationNo: b.cn,
          source: b.src as any,
          notes: b.notes,
        },
      });
      createdBookings.push(booking);

      // Add payment records for paid bookings. `status` must be a real
      // PaymentStatus enum value ('PAID', not 'COMPLETED' — that value never
      // existed) — the previous 'COMPLETED' + a silent .catch(softFail) meant
      // every one of these inserts had been failing invisibly, leaving every
      // "paid" demo booking with zero backing Payment rows.
      if (b.paid > 0 && b.status !== BookingStatus.CANCELLED) {
        // processedAt is not optional in practice, whatever the schema says:
        // the dashboard sums revenue with `processedAt >= startOfMonth`, so a
        // payment without one is invisible to it. Leaving it unset is why the
        // demo showed ৳0 earned while displaying eighteen paid bookings —
        // the single most damaging thing a visitor could see.
        const paidOn = notFuture(b.payAt ?? b.ci);
        await prisma.payment.create({
          data: {
            tenantId: demo.id,
            bookingId: booking.id,
            amount: b.paid,
            method: b.src === 'BOOKING_COM' || b.src === 'AIRBNB' ? PaymentMethod.BANK_TRANSFER : PaymentMethod.CASH,
            status: 'PAID',
            reference: `PAY-${b.cn}`,
            notes: 'Demo payment',
            processedAt: paidOn,
            paidAt: paidOn,
            createdAt: paidOn,
          },
        }).catch((err) => console.error(`⚠️  Payment create failed for ${b.cn}:`, err.message));
      }
    } else {
      createdBookings.push(existing);
    }
  }
  console.log(`✅ ${bookingsData.length} bookings + payments`);

  // ── Invoices ─────────────────────────────────────────────────────────────────
  // status/paidAmount used to come from an independent hardcoded array while
  // paidAmount was never set at all (defaulted to 0) — so several rows
  // showed e.g. "Paid" while a nonzero amount was still "Due", even though
  // each invoice is linked to a real booking with its own consistent
  // paidAmount/paymentStatus just above. Derive both from that booking
  // instead, the same "booking is the real source of truth" rule
  // withBookingPaymentTruth() enforces at read time in routes/invoices.ts —
  // seeding it self-contradictory defeats that safety net for demo data
  // nobody ever makes a real payment against afterwards.
  for (let i = 0; i < Math.min(7, createdBookings.length); i++) {
    const bk = createdBookings[i];
    const guest = createdGuests.find((g: any) => g.id === bk.guestId);
    const existing = await prisma.invoice.findFirst({ where: { tenantId: demo.id, bookingId: bk.id } });
    if (!existing) {
      const subtotal = Number(bk.totalAmount);
      const taxAmt = Math.round(subtotal * 0.10);
      const total = subtotal + taxAmt;

      // i===0 and i===5 are deliberately shown as "never sent" / "overdue"
      // demo examples (kept from the original hardcoded array) — everything
      // else derives status straight from the booking's real paidAmount so
      // it can never contradict the "Due" amount shown next to it.
      let status: 'DRAFT' | 'SENT' | 'PAID' | 'PARTIAL' | 'OVERDUE';
      let paidAmount: number;
      if (i === 0) {
        status = 'DRAFT';
        paidAmount = 0;
      } else if (i === 5) {
        status = 'OVERDUE';
        paidAmount = Math.min(Number(bk.paidAmount), total * 0.5);
      } else {
        paidAmount = Math.min(Number(bk.paidAmount), total);
        status = paidAmount <= 0 ? 'SENT' : paidAmount >= total ? 'PAID' : 'PARTIAL';
      }

      const inv = await prisma.invoice.create({
        data: {
          invoiceNumber: `INV-2026-${String(i + 1).padStart(3, '0')}`,
          tenantId:      demo.id,
          bookingId:     bk.id,
          guestName:     guest ? `${guest.firstName} ${guest.lastName}` : 'Guest',
          guestEmail:    guest?.email,
          guestPhone:    guest?.phone,
          status:        status as any,
          subtotal,
          taxRate:       10,
          taxAmount:     taxAmt,
          paidAmount,
          total,
          dueDate:       d(status === 'OVERDUE' ? -3 : 7),
          notes:         'Thank you for choosing Coral Bay Resort.',
        },
      });
      await prisma.invoiceItem.create({
        data: {
          invoiceId:   inv.id,
          description: 'Room accommodation',
          category:    'ROOM' as any,
          quantity:    1,
          unitPrice:   subtotal,
          total:       subtotal,
        },
      }).catch(softFail);
    }
  }
  console.log('✅ Invoices');

  // ── Housekeeping Tasks ────────────────────────────────────────────────────────
  const hkTasks = [
    { r: 2,  type: HousekeepingType.CHECKOUT,   status: HousekeepingStatus.PENDING,     notes: 'Guest checked out — full clean needed', scheduledDate: d(0) },
    { r: 1,  type: HousekeepingType.DAILY,      status: HousekeepingStatus.IN_PROGRESS, notes: 'Daily turn-down service',               scheduledDate: d(0) },
    { r: 4,  type: HousekeepingType.DAILY,      status: HousekeepingStatus.PENDING,     notes: 'Daily clean for occupied room',         scheduledDate: d(0) },
    { r: 6,  type: HousekeepingType.TURNDOWN,   status: HousekeepingStatus.PENDING,     notes: 'Evening turn-down for honeymoon suite', scheduledDate: d(0) },
    { r: 0,  type: HousekeepingType.CHECKIN,    status: HousekeepingStatus.COMPLETED,   notes: 'Room prepared for new arrival',         scheduledDate: d(0) },
    { r: 3,  type: HousekeepingType.DEEP_CLEAN, status: HousekeepingStatus.PENDING,     notes: 'Weekly deep clean',                     scheduledDate: d(1) },
    { r: 8,  type: HousekeepingType.CHECKOUT,   status: HousekeepingStatus.PENDING,     notes: 'Villa deep clean after long stay',      scheduledDate: d(1) },
    { r: 5,  type: HousekeepingType.DAILY,      status: HousekeepingStatus.COMPLETED,   notes: 'Morning clean completed',               scheduledDate: d(-1) },
  ];
  for (const hk of hkTasks) {
    await prisma.housekeepingTask.create({
      data: {
        tenantId:      demo.id,
        roomId:        createdRooms[hk.r].id,
        // HousekeepingTask.assignedToId is a Staff FK, not a User FK — using
        // demoStaff2.id (the User id) here violated the FK constraint on any
        // fresh DB where housekeeping_tasks didn't already have stale rows
        // from before this bug (this is what broke CI's E2E job, which seeds
        // against a brand-new database every run).
        assignedToId:  staff2.id,
        type:          hk.type,
        status:        hk.status,
        notes:         hk.notes,
        scheduledDate: hk.scheduledDate,
        completedAt:   hk.status === HousekeepingStatus.COMPLETED ? d(-1) : null,
      },
    }).catch(softFail);
  }
  console.log(`✅ ${hkTasks.length} housekeeping tasks`);

  // ── Maintenance Tickets ───────────────────────────────────────────────────────
  const maintenanceTasks = [
    { r: 1, type: MaintenanceIssueType.AC,         priority: MaintenancePriority.HIGH,   status: MaintenanceStatus.OPEN,        title: 'AC not cooling properly',          desc: 'Guest reported AC is not cooling. Room temp stuck at 28°C.' },
    { r: 4, type: MaintenanceIssueType.PLUMBING,   priority: MaintenancePriority.URGENT, status: MaintenanceStatus.IN_PROGRESS, title: 'Bathroom shower draining slowly',   desc: 'Shower drain partially blocked. Plumber dispatched.' },
    { r: 6, type: MaintenanceIssueType.TV,         priority: MaintenancePriority.NORMAL, status: MaintenanceStatus.OPEN,        title: 'Smart TV remote not working',      desc: 'TV remote unresponsive. Batteries replaced — still faulty.' },
    { r: 8, type: MaintenanceIssueType.WIFI,       priority: MaintenancePriority.HIGH,   status: MaintenanceStatus.OPEN,        title: 'WiFi signal weak in villa',        desc: 'Guest complaining about weak WiFi signal. Need extender.' },
    { r: 0, type: MaintenanceIssueType.DOOR,       priority: MaintenancePriority.NORMAL, status: MaintenanceStatus.RESOLVED,    title: 'Room door lock stiff',             desc: 'Door lock was stiff. Lubricated and adjusted — resolved.' },
    { r: 3, type: MaintenanceIssueType.ELECTRICAL, priority: MaintenancePriority.HIGH,   status: MaintenanceStatus.OPEN,        title: 'Power socket not working',         desc: 'Bedside power socket dead. Electrician scheduled.' },
    { r: 2, type: MaintenanceIssueType.FURNITURE,  priority: MaintenancePriority.LOW,    status: MaintenanceStatus.RESOLVED,    title: 'Wardrobe door hinge loose',        desc: 'Wardrobe hinge was loose. Fixed by maintenance team.' },
  ];
  for (const mt of maintenanceTasks) {
    await prisma.maintenanceTicket.create({
      data: {
        tenantId:    demo.id,
        roomId:      createdRooms[mt.r].id,
        createdBy:   demoStaff1.id,
        issueType:   mt.type,
        priority:    mt.priority,
        status:      mt.status,
        description: mt.desc,
        resolvedAt:  mt.status === MaintenanceStatus.RESOLVED ? d(-1) : null,
      },
    }).catch(softFail);
  }
  console.log(`✅ ${maintenanceTasks.length} maintenance tickets`);

  // ── Support Tickets ───────────────────────────────────────────────────────────
  const tickets = [
    { g: 0, priority: TicketPriority.HIGH,   status: TicketStatus.OPEN,        category: TicketCategory.FOOD_BEVERAGE, subject: 'Room service delay',             msg: 'I ordered breakfast 45 minutes ago and it still has not arrived. Room 102.' },
    { g: 4, priority: TicketPriority.MEDIUM, status: TicketStatus.IN_PROGRESS, category: TicketCategory.REQUEST,       subject: 'Extra towels and pillow',        msg: 'Please send 2 extra towels and 1 extra pillow to Villa V2.' },
    { g: 6, priority: TicketPriority.LOW,    status: TicketStatus.RESOLVED,    category: TicketCategory.HOUSEKEEPING,  subject: 'Room not cleaned by 2pm',        msg: 'Our room was not cleaned today. We had Do Not Disturb until 1pm.' },
    { g: 2, priority: TicketPriority.HIGH,   status: TicketStatus.OPEN,        category: TicketCategory.BILLING,       subject: 'Invoice amount incorrect',       msg: 'The invoice I received shows a different amount than quoted at booking.' },
    { g: 7, priority: TicketPriority.MEDIUM, status: TicketStatus.RESOLVED,    category: TicketCategory.MAINTENANCE,   subject: 'TV remote not working',          msg: 'The remote for the TV in Villa V2 is not responding.' },
    { g: 1, priority: TicketPriority.LOW,    status: TicketStatus.OPEN,        category: TicketCategory.REQUEST,       subject: 'Early check-in request',         msg: 'Our flight arrives at 10am. Is early check-in possible for room 101?' },
    { g: 3, priority: TicketPriority.URGENT, status: TicketStatus.IN_PROGRESS, category: TicketCategory.COMPLAINT,     subject: 'Noise from neighboring villa',   msg: 'There is loud music coming from the next villa. It is after midnight.' },
  ];
  for (const t of tickets) {
    await prisma.supportTicket.create({
      data: {
        tenantId:    demo.id,
        guestId:     createdGuests[t.g].id,
        assignedToId: demoStaff1.id,
        title:       t.subject,
        description: t.msg,
        priority:    t.priority,
        status:      t.status,
        category:    t.category,
        resolvedAt:  t.status === TicketStatus.RESOLVED ? d(-1) : null,
      },
    }).catch(softFail);
  }
  console.log(`✅ ${tickets.length} support tickets`);

  // ── Food Orders ───────────────────────────────────────────────────────────────
  const menuItemsDB = await prisma.menuItem.findMany({ where: { tenantId: demo.id } });
  if (menuItemsDB.length === 0) {
    // Create menu items first
    // A menu with photos is the difference between a restaurant module a guest
    // would order from and a price list.
    const menuItems = [
      { name: 'Deshi Breakfast Set',    category: 'BREAKFAST', price: 350,  image: IMG.food.breakfast },
      { name: 'Continental Breakfast',  category: 'BREAKFAST', price: 550,  image: IMG.food.breakfast },
      { name: 'Hilsa Fish Curry',       category: 'LUNCH',     price: 680,  image: IMG.food.lunch },
      { name: 'Grilled Sea Bass',       category: 'DINNER',    price: 950,  image: IMG.food.seafood },
      { name: 'Lobster Thermidor',      category: 'DINNER',    price: 1800, image: IMG.food.seafood },
      { name: 'Prawn Cocktail',         category: 'APPETIZER', price: 580,  image: IMG.food.seafood },
      { name: 'Mango Pudding',          category: 'DESSERT',   price: 220,  image: IMG.food.dessert },
      { name: 'Fresh Coconut Water',    category: 'BEVERAGE',  price: 120,  image: IMG.food.beverage },
      { name: 'Tropical Smoothie',      category: 'BEVERAGE',  price: 280,  image: IMG.food.beverage },
      { name: "Chef's Special",         category: 'SPECIAL',   price: 1250, image: IMG.food.dinner },
    ];
    for (const item of menuItems) {
      await prisma.menuItem.create({ data: { tenantId: demo.id, ...(item as any), isAvailable: true } }).catch(softFail);
    }
  }
  const menuItems2 = await prisma.menuItem.findMany({ where: { tenantId: demo.id } });
  const foodOrderStatuses = ['PENDING', 'PREPARING', 'READY', 'DELIVERED', 'DELIVERED', 'DELIVERED'];
  for (let i = 0; i < 6 && i < createdBookings.length && menuItems2.length > 0; i++) {
    const bk = createdBookings[i];
    if (bk.status === BookingStatus.CANCELLED) continue;
    const item1 = menuItems2[i % menuItems2.length];
    const item2 = menuItems2[(i + 2) % menuItems2.length];
    const total = Number(item1.price) + Number(item2.price);
    await prisma.foodOrder.create({
      data: {
        tenantId:   demo.id,
        bookingId:  bk.id,
        guestId:    bk.guestId,
        // Demo data has to be data the product could actually produce: an order
        // on a stay is charged to the room.
        settlement: 'CHARGE_TO_ROOM',
        status:     foodOrderStatuses[i] as any,
        totalAmount: total,
        notes:      i % 2 === 0 ? 'No spicy please' : 'Extra sauce on side',
        items: {
          create: [
            { menuItemId: item1.id, quantity: 1, unitPrice: item1.price, notes: '' },
            { menuItemId: item2.id, quantity: 1, unitPrice: item2.price, notes: '' },
          ],
        },
      },
    }).catch(softFail);
  }
  console.log('✅ Food orders');

  // ── Expenses ──────────────────────────────────────────────────────────────────
  const expenses = [
    { description: 'Electricity Bill — May',       amount: 45000,  category: 'UTILITIES',     date: d(-5), paymentMode: 'BANK' },
    { description: 'Water Supply — May',           amount: 8500,   category: 'UTILITIES',     date: d(-5), paymentMode: 'BANK' },
    { description: 'Internet & WiFi — May',        amount: 5000,   category: 'UTILITIES',     date: d(-10), paymentMode: 'BANK' },
    { description: 'Staff Salary — May',           amount: 280000, category: 'SALARIES',      date: d(-3), paymentMode: 'BANK' },
    { description: 'Contract Housekeeping Staff',  amount: 45000,  category: 'SALARIES',      date: d(-3), paymentMode: 'BANK' },
    { description: 'Pool Maintenance & Chemicals', amount: 12000,  category: 'MAINTENANCE',   date: d(-7), paymentMode: 'BANK' },
    { description: 'AC Servicing (4 units)',       amount: 8000,   category: 'MAINTENANCE',   date: d(-12), paymentMode: 'BANK' },
    { description: 'Food & Beverage Supplies',     amount: 38000,  category: 'SUPPLIES',      date: d(-2), paymentMode: 'BANK' },
    { description: 'Laundry & Linen Service',      amount: 8500,   category: 'CLEANING',      date: d(-1), paymentMode: 'BANK' },
    { description: 'Towels & Linens (restock)',    amount: 22000,  category: 'SUPPLIES',      date: d(-4), paymentMode: 'BANK' },
    { description: 'Marketing — Social Media',     amount: 15000,  category: 'MARKETING',     date: d(-8), paymentMode: 'BANK' },
    { description: 'Google Ads Campaign',          amount: 20000,  category: 'MARKETING',     date: d(-15), paymentMode: 'BANK' },
    { description: 'Property Insurance — Q2',      amount: 35000,  category: 'OTHER',         date: d(-20), paymentMode: 'BANK' },
    { description: 'Garden & Landscaping',         amount: 9500,   category: 'MAINTENANCE',   date: d(-6), paymentMode: 'CASH' },
    { description: 'CCTV Maintenance Contract',    amount: 6000,   category: 'MAINTENANCE',   date: d(-30), paymentMode: 'BANK' },
    // Previous months for analytics
    { description: 'Electricity Bill — April',     amount: 42000,  category: 'UTILITIES',     date: d(-35), paymentMode: 'BANK' },
    { description: 'Staff Salary — April',         amount: 280000, category: 'SALARIES',      date: d(-33), paymentMode: 'BANK' },
    { description: 'Food & Beverage — April',      amount: 35000,  category: 'SUPPLIES',      date: d(-32), paymentMode: 'BANK' },
    { description: 'Electricity Bill — March',     amount: 40000,  category: 'UTILITIES',     date: d(-65), paymentMode: 'BANK' },
    { description: 'Staff Salary — March',         amount: 275000, category: 'SALARIES',      date: d(-63), paymentMode: 'BANK' },
  ];
  // No silent catch here. An earlier version swallowed every error and then
  // logged the array length, so the seed cheerfully reported "20 expenses"
  // while the table stayed empty — the expense page, the P&L and every
  // profitability figure in the demo were quietly blank because of it.
  // createdBy wants a user id, not a staff id.
  let expensesCreated = 0;
  for (const e of expenses) {
    await prisma.expense.create({ data: { tenantId: demo.id, createdBy: demoOwner.id, ...e as any } });
    expensesCreated++;
  }
  console.log(`✅ ${expensesCreated} expenses`);

  // ── Inventory ─────────────────────────────────────────────────────────────────
  const inventory = [
    { name: 'Bath Towels (Large)',      category: 'LINEN',         unit: 'pcs',     currentStock: 180, minimumStock: 60,  unitCost: 350  },
    { name: 'Bed Sheets (King)',        category: 'LINEN',         unit: 'sets',    currentStock: 65,  minimumStock: 25,  unitCost: 1200 },
    { name: 'Bed Sheets (Queen)',       category: 'LINEN',         unit: 'sets',    currentStock: 45,  minimumStock: 20,  unitCost: 950  },
    { name: 'Shampoo (100ml)',          category: 'TOILETRIES',    unit: 'bottles', currentStock: 420, minimumStock: 150, unitCost: 65   },
    { name: 'Conditioner (100ml)',      category: 'TOILETRIES',    unit: 'bottles', currentStock: 380, minimumStock: 120, unitCost: 70   },
    { name: 'Body Lotion (100ml)',      category: 'TOILETRIES',    unit: 'bottles', currentStock: 45,  minimumStock: 120, unitCost: 80   }, // low stock!
    { name: 'All-Purpose Cleaner',      category: 'CLEANING',      unit: 'liters',  currentStock: 38,  minimumStock: 15,  unitCost: 180  },
    { name: 'Coffee Beans (Premium)',   category: 'FOOD_BEVERAGE', unit: 'kg',      currentStock: 12,  minimumStock: 8,   unitCost: 1800 },
    { name: 'Tea Bags (Assorted)',      category: 'FOOD_BEVERAGE', unit: 'boxes',   currentStock: 85,  minimumStock: 30,  unitCost: 350  },
    { name: 'Mineral Water (500ml)',    category: 'FOOD_BEVERAGE', unit: 'cases',   currentStock: 8,   minimumStock: 20,  unitCost: 480  }, // low stock!
    { name: 'Toilet Paper Rolls',       category: 'CLEANING',      unit: 'packs',   currentStock: 120, minimumStock: 40,  unitCost: 220  },
    { name: 'Laundry Detergent',        category: 'CLEANING',      unit: 'kg',      currentStock: 25,  minimumStock: 10,  unitCost: 320  },
  ];
  for (const item of inventory) {
    await prisma.inventoryItem.create({ data: { tenantId: demo.id, ...item as any } }).catch(softFail);
  }
  console.log(`✅ ${inventory.length} inventory items`);

  // ── Guest Tags (CRM) ──────────────────────────────────────────────────────────
  const TAG_COLOURS: Record<string, string> = {
    VIP: '#b89040', 'Repeat Guest': '#2f8f7a', Honeymoon: '#c43c3c',
    Corporate: '#183153', Family: '#7c5cbf', International: '#3c7fc4',
  };
  const tagNames = ['VIP', 'Repeat Guest', 'Honeymoon', 'Corporate', 'Family', 'International'];
  const createdTags: any[] = [];
  for (const name of tagNames) {
    const t = await prisma.guestTag.create({
      // `#gold` was not a colour. CSS rejects it, so the VIP tag rendered with
      // no fill at all — invisible until the CRM grew a Tags tab that draws
      // the dot from this value. One colour per tag now, from the same palette
      // the dashboard offers when you create one by hand.
      data: { tenantId: demo.id, name, color: TAG_COLOURS[name] ?? '#6b7280' },
    }).catch(softFail);
    if (t) createdTags.push(t);
  }

  // Tag some guests
  if (createdTags.length > 0) {
    const tagMap = Object.fromEntries(createdTags.map((t: any) => [t.name, t]));
    const guestTagPairs = [
      { g: 0, tag: 'Repeat Guest' }, { g: 0, tag: 'VIP' },
      { g: 2, tag: 'International' }, { g: 2, tag: 'Corporate' },
      { g: 3, tag: 'International' },
      { g: 5, tag: 'Repeat Guest' },
      { g: 6, tag: 'International' }, { g: 6, tag: 'VIP' },
      { g: 7, tag: 'Family' },
      { g: 1, tag: 'Honeymoon' },
    ];
    for (const gtp of guestTagPairs) {
      const tag = tagMap[gtp.tag];
      if (tag) {
        await prisma.guestTagRelation.create({
          data: { guestId: createdGuests[gtp.g].id, tagId: tag.id },
        }).catch(softFail);
      }
    }
  }

  // ── Guest Scores (CRM) ────────────────────────────────────────────────────────
  for (let i = 0; i < createdGuests.length; i++) {
    await prisma.guestScore.upsert({
      where: { guestId: createdGuests[i].id },
      update: {},
      create: {
        tenantId:      demo.id,
        guestId:       createdGuests[i].id,
        totalStays:    i < 4 ? Math.floor(Math.random() * 5) + 1 : 1,
        totalSpend:    [13500, 22500, 30000, 28500, 120000, 28500, 48000, 120000, 11400, 84000][i] ?? 10000,
      },
    }).catch(softFail);
  }
  console.log('✅ CRM: guest tags + scores');

  // ── CRM Campaigns + Sequences ────────────────────────────────────────────────
  // Campaigns and Sequences were the two CRM tabs the demo left empty. A
  // prospect who clicked them saw "no campaigns yet", which reads as a feature
  // that does not exist rather than one nobody has used yet.
  //
  // Templates are deliberately not seeded: `GET /crm/templates` creates the
  // defaults on first load, so that tab fills itself and seeding it here would
  // only risk a duplicate set.
  //
  // Nothing is written to the open or click columns. There is no open pixel,
  // no click redirect and no provider webhook in the API, so any number there
  // would be invented — which is what an earlier demo did (87 opens and 34
  // clicks on 142 sends, a 61% open rate for a feature that records nothing)
  // and what CRM QA 2026-10-07 finding 008 called out. `sent` and `bounced`
  // are the two the sender actually writes, so they are the two shown.
  const mailStyle = 'font-family:sans-serif;max-width:600px;margin:0 auto;color:#1f2937';
  const mailHeader = (line: string) =>
    `<div style="background:#1a6b5e;padding:28px 24px;text-align:center">` +
    `<h1 style="color:#d4a853;font-size:22px;margin:0">{{tenantName}}</h1>` +
    `<p style="color:#a7f3d0;margin:8px 0 0">${line}</p></div>`;
  const mailBody = (body: string) =>
    `<div style="padding:28px 24px;background:#ffffff">${body}` +
    `<p style="color:#6b7280;font-size:14px;margin-top:28px">{{tenantName}}<br>{{tenantPhone}} | {{tenantEmail}}</p></div>`;
  const mail = (line: string, body: string) =>
    `<div style="${mailStyle}">${mailHeader(line)}${mailBody(body)}</div>`;

  const sentCampaign = await prisma.campaign.create({
    data: {
      tenantId:       demo.id,
      name:           'Monsoon Weekend Getaway',
      subject:        'Two nights by the water, 20% off this monsoon',
      html:           mail('A monsoon offer for you', '<p>Dear <strong>{{guestName}}</strong>,</p><p>The garden is at its greenest and the weekends are quiet. Stay two nights this month and the second is 20% off.</p>'),
      segment:        { tags: ['Repeat Guest'] },
      status:         'SENT',
      sentAt:         d(-12),
      recipientCount: 24,
    },
  }).catch(softFail);

  if (sentCampaign) {
    // One bounce, because a campaign where every address is perfect is not what
    // a real list looks like — and `bounced` is a column the sender does write.
    await prisma.campaignStats.create({
      data: { campaignId: sentCampaign.id, sent: 24, bounced: 1 },
    }).catch(softFail);
  }

  await prisma.campaign.create({
    data: {
      tenantId:    demo.id,
      name:        'Eid Package — Early Access',
      subject:     'Our Eid packages open to you first',
      html:        mail('Eid packages, early', '<p>Dear <strong>{{guestName}}</strong>,</p><p>Our Eid packages go on sale next week. As a returning guest you can book yours today.</p>'),
      segment:     { tiers: ['GOLD', 'PLATINUM'] },
      status:      'SCHEDULED',
      scheduledAt: d(6, 9),
    },
  }).catch(softFail);

  await prisma.campaign.create({
    data: {
      tenantId: demo.id,
      name:     'Winter Season Preview',
      subject:  'Winter dates are open',
      html:     mail('Winter is opening', '<p>Dear <strong>{{guestName}}</strong>,</p><p>December and January are now open for booking.</p>'),
      status:   'DRAFT',
    },
  }).catch(softFail);

  const seededSequences: any[] = [];
  const sequenceSpecs = [
    {
      name: 'Pre-arrival welcome', trigger: 'PRE_ARRIVAL', status: 'ACTIVE',
      triggerMeta: { daysOffset: -3 },
      steps: [
        { stepOrder: 1, delayDays: 0, subject: 'Your stay is almost here', body: '<p>We are looking forward to welcoming you on {{checkInDate}}.</p>' },
        { stepOrder: 2, delayDays: 2, subject: 'Getting here, and what to bring', body: '<p>Directions, check-in time and a short list of what is worth packing.</p>' },
      ],
    },
    {
      name: 'After the stay', trigger: 'POST_STAY', status: 'ACTIVE',
      triggerMeta: null,
      steps: [
        { stepOrder: 1, delayDays: 1, subject: 'Thank you for staying with us', body: '<p>It was a pleasure having you. We hope the journey home was easy.</p>' },
        { stepOrder: 2, delayDays: 3, subject: 'How did we do?', body: '<p>If you have two minutes, we would value hearing what we could do better.</p>' },
      ],
    },
    {
      name: 'Birthday wish', trigger: 'BIRTHDAY', status: 'ACTIVE',
      triggerMeta: null,
      steps: [
        { stepOrder: 1, delayDays: 0, subject: 'Happy birthday from all of us', body: '<p>Many happy returns. Your next stay comes with a complimentary dinner for two.</p>' },
      ],
    },
    {
      // Paused on purpose: the Sequences tab should show that a sequence can be
      // off without being deleted, which is the state most of them sit in.
      name: 'Win back a quiet guest', trigger: 'WIN_BACK', status: 'PAUSED',
      triggerMeta: { inactiveDays: 180 },
      steps: [
        { stepOrder: 1, delayDays: 0, subject: 'It has been a while', body: '<p>We have changed a few things since your last visit, and we would love to show you.</p>' },
      ],
    },
  ];

  for (const spec of sequenceSpecs) {
    const seq = await prisma.sequence.create({
      data: {
        tenantId:    demo.id,
        name:        spec.name,
        trigger:     spec.trigger as any,
        status:      spec.status as any,
        triggerMeta: spec.triggerMeta ?? undefined,
        steps: {
          create: spec.steps.map((st) => ({
            stepOrder: st.stepOrder,
            delayDays: st.delayDays,
            subject:   st.subject,
            html:      mail(st.subject, st.body),
          })),
        },
      },
    }).catch(softFail);
    if (seq) seededSequences.push(seq);
  }

  // A couple of enrolments, so the contact sheet's "Sequences" list is not
  // empty on the first guest a visitor opens. One finished, one still running.
  const seqByName = Object.fromEntries(seededSequences.map((q: any) => [q.name, q]));
  const enrolments = [
    { seq: 'After the stay',      g: 0, status: 'COMPLETED', currentStep: 2, completedAt: d(-4) },
    { seq: 'Pre-arrival welcome', g: 5, status: 'ACTIVE',    currentStep: 1, completedAt: null },
  ];
  for (const e of enrolments) {
    const seq = seqByName[e.seq];
    const guest = createdGuests[e.g];
    if (!seq || !guest) continue;
    await prisma.sequenceEnrollment.create({
      data: {
        tenantId:    demo.id,
        sequenceId:  seq.id,
        guestId:     guest.id,
        status:      e.status as any,
        currentStep: e.currentStep,
        completedAt: e.completedAt ?? undefined,
      },
    }).catch(softFail);
  }

  console.log(`✅ CRM: 3 campaigns, ${seededSequences.length} sequences, ${enrolments.length} enrolments`);

  // ── Amenities ─────────────────────────────────────────────────────────────────
  const amenities = [
    { name: 'Infinity Pool',      category: 'POOL',          icon: '🏊' },
    { name: 'Spa & Wellness',     category: 'SPA',           icon: '💆' },
    { name: 'Private Beach',      category: 'BEACH',         icon: '🏖️' },
    { name: 'Fitness Center',     category: 'GYM',           icon: '🏋️' },
    { name: 'Water Sports',       category: 'SPORTS',        icon: '🏄' },
    { name: 'Airport Transfer',   category: 'TRANSPORT',     icon: '🚌' },
    { name: 'Fine Dining',        category: 'ENTERTAINMENT', icon: '🍽️' },
    { name: 'Rooftop Bar',        category: 'ENTERTAINMENT', icon: '🍹' },
    { name: 'Kids Club',          category: 'ENTERTAINMENT', icon: '🎠' },
  ];
  for (const a of amenities) {
    await prisma.amenity.create({ data: { tenantId: demo.id, ...a as any } }).catch(softFail);
  }
  console.log('✅ Amenities');

  // ── Loyalty Program ───────────────────────────────────────────────────────────
  const existingLP = await prisma.loyaltyProgram.findUnique({ where: { tenantId: demo.id } });
  if (!existingLP) {
    const lp = await prisma.loyaltyProgram.create({
      data: {
        tenantId:         demo.id,
        programName:      'Coral Bay Rewards',
        pointsPerDollar:  10,
        redemptionRate:   100,
        bronzeThreshold:  0,
        silverThreshold:  5000,
        goldThreshold:    15000,
        platinumThreshold:50000,
        isEnabled:        true,
      },
    });
    // Give some guests loyalty accounts
    for (let i = 0; i < Math.min(5, createdGuests.length); i++) {
      const points = [12500, 3200, 8700, 1500, 25000][i] ?? 0;
      await prisma.loyaltyAccount.create({
        data: {
          tenantId:      demo.id,
          guestId:       createdGuests[i].id,
          points,
          tier:          points >= 50000 ? 'PLATINUM' : points >= 15000 ? 'GOLD' : points >= 5000 ? 'SILVER' : 'BRONZE',
          lifetimePoints:points + Math.floor(points * 0.2),
        },
      }).catch(softFail);
    }
  }
  console.log('✅ Loyalty program + accounts');

  // ── Website Content ───────────────────────────────────────────────────────────
  // The public site is the part a prospective owner is most likely to open in a
  // second tab, so hero/about/gallery are filled rather than left null. `update`
  // carries the imagery too — a demo seeded before this would otherwise keep
  // serving a text-only website.
  const demoTestimonials = [
    { name: 'James Miller',  rating: 5, text: 'Absolutely stunning resort. The staff went above and beyond. The beachfront villa was worth every penny!', date: '2026-04-15', avatar: IMG.faces[0] },
    { name: 'Priya Sharma',  rating: 5, text: 'Perfect honeymoon destination. The spa, the food, the views — everything was magical.',                    date: '2026-03-20', avatar: IMG.faces[1] },
    { name: 'Michael Chen',  rating: 4, text: 'Great location and beautiful rooms. The Hilsa curry at dinner was the best I have ever had.',              date: '2026-05-01', avatar: IMG.faces[2] },
    { name: 'Nusrat Jahan',  rating: 5, text: 'We booked the pool villa for a family weekend and nobody wanted to leave. Spotless and so well run.',      date: '2026-05-18', avatar: IMG.faces[3] },
    { name: 'Daniel Okafor', rating: 5, text: 'Checked in late after a delayed flight and they still had dinner waiting. That is the difference.',         date: '2026-06-02', avatar: IMG.faces[4] },
  ];

  await prisma.websiteContent.upsert({
    where: { tenantId: demo.id },
    update: {
      heroImage: IMG.hero,
      aboutImage: IMG.about,
      galleryImages: IMG.gallery,
      testimonials: demoTestimonials,
    },
    create: {
      tenantId: demo.id,
      heroImage: IMG.hero,
      aboutImage: IMG.about,
      heroTitle: 'Where Ocean Meets Luxury',
      heroSubtitle: "Experience the finest hospitality on the shores of Cox's Bazar",
      aboutTitle: 'About Coral Bay Resort',
      aboutText: "Perched on the world's longest natural sandy beach, Coral Bay Resort is a sanctuary of elegance and warmth. Our 10 exquisitely designed rooms and villas blend contemporary comfort with local Bengali hospitality. From infinity pool sunsets to private beach mornings — every moment here is extraordinary.",
      seoTitle: "Coral Bay Resort | Cox's Bazar Luxury Beach Hotel",
      seoDescription: "Book your dream beach vacation at Coral Bay Resort. Luxury villas, suites and rooms with stunning sea views on Cox's Bazar beach.",
      primaryColor: '#1a6b5e',
      accentColor: '#d4a853',
      galleryImages: IMG.gallery,
      testimonials: demoTestimonials,
    },
  });
  console.log('✅ Website content + testimonials');

  // ── Marketing Campaign (SMS Marketing demo) ───────────────────────────────────
  const existingCampaign = await prisma.marketingCampaign.findFirst({ where: { tenantId: demo.id } });
  if (!existingCampaign) {
    const camp1 = await prisma.marketingCampaign.create({
      data: {
        tenantId:       demo.id,
        name:           'Eid Special Offer 2026',
        channel:        'sms',
        status:         'sent',
        audienceType:   'all',
        recipientCount: 142,
        message:        'Coral Bay Resort: Eid Mubarak! বিশেষ Eid অফার — 2 রাত বুক করলে 20% ছাড়। বুক করুন: coralbay.com/eid',
        sentAt:         d(-7),
        deliveredCount: 138,
        failedCount:    4,
      },
    });
    const camp2 = await prisma.marketingCampaign.create({
      data: {
        tenantId:       demo.id,
        name:           'Summer Package Launch',
        channel:        'whatsapp',
        status:         'scheduled',
        audienceType:   'past',
        recipientCount: 89,
        message:        'Coral Bay Resort: গ্রীষ্মের বিশেষ প্যাকেজ এসে গেছে! পরিবার নিয়ে আসুন — 3 রাত + Water Sports + Breakfast মাত্র ৳12,000। Book: coralbay.com/summer',
        scheduledAt:    d(5),
        deliveredCount: 0,
        failedCount:    0,
      },
    });
    await prisma.marketingCampaign.create({
      data: {
        tenantId:       demo.id,
        name:           'Monsoon Weekend Deal',
        channel:        'both',
        status:         'draft',
        audienceType:   'vip',
        recipientCount: 0,
        message:        'Coral Bay Resort: বর্ষায় রিসোর্টের এক আলাদা সৌন্দর্য! VIP গেস্টদের জন্য বিশেষ ছাড়।',
        deliveredCount: 0,
        failedCount:    0,
      },
    });

    // Add sample logs for sent campaign
    for (let i = 0; i < Math.min(5, createdGuests.length); i++) {
      await prisma.campaignLog.create({
        data: {
          campaignId: camp1.id,
          guestId:    createdGuests[i].id,
          guestName:  `${createdGuests[i].firstName} ${createdGuests[i].lastName}`,
          phone:      createdGuests[i].phone ?? '+8801700000000',
          channel:    'sms',
          status:     i < 4 ? 'delivered' : 'failed',
          sentAt:     i < 4 ? d(-7) : null,
        },
      }).catch(softFail);
    }
  }
  console.log('✅ Marketing campaigns (sent, scheduled, draft)');

  // ── Message Templates ─────────────────────────────────────────────────────────
  const templates = [
    { name: 'Booking Confirmation',   channel: 'both', message: '{resort_name}: প্রিয় {guest_name}, আপনার বুকিং নিশ্চিত হয়েছে। Check-in এর সময় 2:00 PM। ধন্যবাদ।' },
    { name: 'Eid Offer Template',     channel: 'sms',  message: '{resort_name}: Eid Mubarak! বিশেষ Eid অফার — 2 রাত বুক করলে 20% ছাড়। সীমিত আসন।' },
    { name: 'Check-in Reminder',      channel: 'both', message: '{resort_name}: প্রিয় {guest_name}, আপনার check-in আগামীকাল। আমরা আপনার জন্য প্রস্তুত!' },
    { name: 'Feedback Request',       channel: 'sms',  message: '{resort_name}: প্রিয় {guest_name}, আমাদের সেবা কেমন লাগলো? আপনার মতামত আমাদের অনুপ্রেরণা।' },
  ];
  for (const t of templates) {
    await prisma.messageTemplate.create({ data: { tenantId: demo.id, ...t as any } }).catch(softFail);
  }
  console.log('✅ Message templates');

  // ── Group Bookings ────────────────────────────────────────────────────────────
  const existingGB = await prisma.groupBooking.findFirst({ where: { tenantId: demo.id } });
  if (!existingGB) {
    await prisma.groupBooking.create({
      data: {
        tenantId:      demo.id,
        name:          'Dhaka Corporate Retreat — TechCorp BD',
        contactName:   'Tanvir Islam',
        contactEmail:  'tanvir@example.com',
        contactPhone:  '+8801311111116',
        checkIn:       d(15),
        checkOut:      d(18),
        status:        'CONFIRMED' as any,
        notes:         'Corporate team-building event. Meeting room required on Day 1 and Day 2.',
      },
    }).catch(softFail);
  }
  console.log('✅ Group booking');

  // ── Notifications ─────────────────────────────────────────────────────────────
  const notifData = [
    { title: 'New Booking',         body: 'Ahmed Rahman booked Ocean Deluxe for 3 nights.',          type: 'BOOKING',     isRead: false },
    { title: 'Payment Received',    body: 'Payment of ৳30,000 received from James Miller.',          type: 'PAYMENT',     isRead: false },
    { title: 'Check-in Alert',      body: 'Rina Begum is due to check in to Room 101 today.',        type: 'CHECKIN',     isRead: true  },
    { title: 'Support Ticket',      body: 'Guest in Villa V2 reported AC not cooling properly.',     type: 'MAINTENANCE', isRead: false },
    { title: 'Low Inventory Alert', body: 'Mineral Water (500ml) stock is below minimum level.',     type: 'SYSTEM',      isRead: false },
    { title: 'New Review',          body: 'Michael Chen left a 5-star review on Booking.com.',       type: 'REVIEW',      isRead: true  },
  ];
  let notifsCreated = 0;
  for (const n of notifData) {
    await prisma.notification.create({
      data: { tenantId: demo.id, userId: demoOwner.id, ...n as any, createdAt: d(-Math.floor(Math.random() * 3)) },
    });
    notifsCreated++;
  }
  console.log(`✅ ${notifsCreated} notifications`);

  if (seedFailures.length > 0) {
    console.warn(`\n⚠️  ${seedFailures.length} row(s) failed to insert:`);
    for (const f of new Set(seedFailures)) console.warn('   •', f);
  }

  console.log('\n🎉 Demo tenant fully seeded!');
  console.log(`   Tenant:   ${demo.name} (slug: demo)`);
  console.log(`   Rooms:    ${createdRooms.length}`);
  console.log(`   Guests:   ${createdGuests.length}`);
  console.log(`   Bookings: ${createdBookings.length}`);
  console.log('   Refresh daily so "today" stays today: pnpm seed:demo --refresh');
}

// Only self-executes when run as a script (`node dist/scripts/seed-demo.js`,
// which is what the container CMD does). Importing it — as the refresh job
// does — must not kick off a seed as a side effect of the import.
if (require.main === module) {
  seedDemo()
    .catch((e) => { console.error(e); process.exit(1); })
    .finally(() => prisma.$disconnect());
}
