# ResortPro owner sidebar and room availability calendar

Implementation handoff for the next development agent

## Assignment

Implement and verify two connected changes in the existing dashboard. Put frequent booking tasks within one click of the owner. Give staff a room-by-date view that answers “Can I offer the same room for every night from 20 to 23 December?” and shows which reservations still need confirmation.

The supplied screenshot shows Dashboard, Rooms, Front Desk, Bookings and Calendar in that order. It establishes that a Calendar link exists. Its implementation, data sources and permissions remain unverified. The owner wants Rooms moved out of the daily workflow and a clear view of free, booked and pending nights. The layout and defaults below are proposed implementation decisions. Preserve established reservation policies and record any deviations in the handoff.

## 1. Start safely and inspect the current product

1. Follow AGENTS.md and the mandatory remote development instructions. Use the server selected for this implementation session. Obtain the required choice if absent. Work on a feature branch in the isolated remote workspace. Keep production untouched. Use synthetic data only.
2. Use CodeGraph where initialized. Trace desktop and mobile navigation, owner and staff visibility rules, active route matching, badge sources and persisted section state. Capture the current menu for each affected role, including entries below the screenshot.
3. Open Calendar and Rooms. Trace the booking form, detail view, check-in flow, inventory rules, property timezone and room blocks through the API. Find where pending holds expire and where concurrent allocations are prevented. Record actual status names and their inventory effects before mapping them to the UI.
4. Reuse the Calendar route and its existing capabilities. If it already has a room timeline, improve that view. If it has a useful month or events view, retain it as a selectable view and make the room timeline the owner default. Preserve old links and query parameters. Avoid a second Calendar sidebar entry.
5. Implement in the order below. Resolve routine details from existing patterns. If a policy cannot be established, show uncertainty and disable unsafe actions for affected inventory. Document the gap and finish independent work.

## 2. Reorder the sidebar

Keep the property switcher, plan information, collapse behavior and Help & Docs. Use the same navigation source across desktop and mobile where possible.

| Position | Destination | Owner task |
| --- | --- | --- |
| 1 | Dashboard | Review today |
| 2 | Bookings | Find, create and manage reservations |
| 3 | Room Calendar | Check availability across dates |
| 4 | Front Desk | Process arrivals and departures |
| 5 | Guests | Find a guest |
| Finance | Invoices, Expenses, existing payment pages | Review transactions |
| Reports | Analytics, Reports | Review performance |
| Operations | Existing housekeeping, maintenance and service pages | Manage daily operations |
| Sales | Packages, Group Bookings, Channels, Venues & Events, Corporate Accounts, Vehicle Rental | Manage sales and add-ons |
| Property Setup | Properties, Rooms, Rate Plans | Configure inventory and pricing |
| Footer | Existing Settings, Help & Docs | Manage preferences and get help |

- Keep the first five permitted links visible without opening a group. Retain the Front Desk badge and its existing meaning. Preserve role-specific shortcuts for staff. Move room configuration into Property Setup. If Rooms also contains a live operational board, preserve access to that board from Front Desk.
- Map every existing destination exactly once in the sidebar. Keep any unlisted destinations in their nearest existing group. Omit empty groups and unavailable features. This change does not require building extra finance or operations pages.
- Preserve route permissions, feature flags, plan restrictions and deep links. Expand the active group on direct navigation. Highlight only the current item. Make collapsed icons accessible by name. Close the mobile drawer after selection.

## 3. Build the room timeline

Use the dashboard patterns in apps/web/DESIGN_TOKENS.md, including PageShell, PageHeader and suitable actions. Use semantic tokens for text, surfaces, spacing, borders and status colors in both themes. Follow the project design ratchet. Use ModalShell for any new modal and reuse existing booking forms and sheets.

### Layout and controls

- Header shows Room Calendar, the active property, the visible date range and New Booking for authorized users.
- Provide Today, previous and next period, a date picker, 7 / 14 / 30 day views and a room type filter. Default to 14 days on desktop and 7 days on mobile, starting today in the property timezone. Step by the selected period. Retain date and filter state when closing a detail view or navigating back.
- Freeze the room column and date header inside the scrolling grid. Show room number or name and type on the left. Show weekday, date and free-room count for each night above the grid. Mark today. Keep horizontal scrolling inside the grid on narrow screens.
- Render one row per physical room, ordered by the property's established room order. Draw each stay as a continuous labeled bar across occupied nights. Clip at range edges with continuation cues. Show full arrival and departure dates in details. Never merge adjacent bookings.
- Show an always-visible legend. Give each state a text label or symbol alongside color. Use accessible names including room, date and status. Support keyboard navigation, Enter to open or select, Escape to dismiss and focus return. Provide tap and date inputs for every drag interaction.

### Example for a call on 20 December

Each column represents the night beginning on that date. Repeated names below represent a single continuous bar in the product.

| Room | Dec 20 | Dec 21 | Dec 22 | Dec 23 |
| --- | --- | --- | --- | --- |
| 101 Deluxe | Confirmed A | Confirmed A | Free | Free |
| 102 Deluxe | Free | Pending B | Pending B | Free |
| 103 Suite | Maintenance | Free | Free | Free |
| 104 Suite | In house C | In house C | In house C | Free |
| Free rooms | 1 | 1 | 2 | 4 |

This fixture assumes B holds inventory, maintenance ends on Dec 21 and no pooled reservations exist. Only 103 is free for the whole stay arriving Dec 21 and departing Dec 23. No room is free for the whole stay arriving Dec 20 and departing Dec 23, even though each night has at least one free room.

### Check a stay and act

1. Let the user choose arrival and departure dates and optionally a room type. Show the number and list of rooms available for **every night**. Offer an Available for stay filter. Check the full requested range even when it extends beyond the viewport. Keep daily counts scoped to the selected property and room type and label that scope.
2. Selecting a free night opens the existing booking flow with the room, arrival and next-day departure prefilled. Selecting multiple nights sets departure to the day after the last selected night. If stay dates are set, use those exact dates. Keep prices, minimum stays, guest validation and payment logic in the existing flow.
3. Selecting a booking opens its details. Show the guest name only when authorized, dates, room and status. Expose existing permitted actions such as confirming pending bookings. Keep confirmation explicit. Prevent accidental edits from dragging a bar.
4. Selecting a blocked night shows the reason and dates where permitted. Explain conflicts and keep the draft when another user takes the room. Refresh affected inventory and show alternatives. After create, edit, cancellation, confirmation or room change, refresh bars, counts and stay results together.

## 4. Apply reservation rules consistently

| Display | Inventory behavior |
| --- | --- |
| Available | Room is sellable for that night and authoritative availability confirms it |
| Pending | Show pending dates distinctly. Indicate whether the reservation holds inventory under current policy |
| Confirmed | Block assigned nights according to the reservation |
| In house | Reflect actual occupancy and extensions using front desk rules |
| Blocked | Exclude maintenance, closures and out-of-service periods |
| Cancelled, expired, no-show, checked out | Respect effective release dates and historical occupancy from the existing system |
| Unknown or conflict | Display a warning and withhold booking until availability is verified |

- Use property-local calendar dates and half-open intervals. A stay occupies arrival through the night before departure. Two intervals overlap when startA < endB and startB < endA. Apply existing turnover and same-day restrictions. Keep payment status separate from reservation status.
- Include stays starting before the visible window and ending inside or after it. Handle moves by room segment. Preserve overlapping records visibly and count each unavailable room once per night.
- For bookings assigned only to a room type, show unassigned demand separately by type and date. Never invent a room assignment. Reconcile totals and eligible rooms with the inventory service, including holds and pooled limits. If exact allocation cannot be verified, distinguish unassigned capacity from confirmed room availability.
- Use a bounded range query for rooms, stays, blocks and availability. Reuse existing endpoints where sufficient. Avoid per-cell requests. Scope reads and writes to the authorized property. Return only permitted guest data. Discard stale responses when switching property or dates.
- Revalidate inventory on the server at save and confirmation using the existing concurrency controls. Two simultaneous requests for the last room must not both succeed. Never rely on a cached grid to authorize a booking.
- Distinguish loading, failed fetch with Retry, no configured rooms, no filter matches and sold out. A failed or incomplete response must never paint rooms as free.

## 5. Verify before handoff

Use the example above as a deterministic fixture. Add automated tests at the relevant existing layers and exercise the UI in the remote dev environment.

- [ ] Owner reaches Bookings and Room Calendar in one click. Rooms is discoverable under Property Setup. Desktop, mobile, direct links, restricted roles, badges and every original destination still work.
- [ ] Fixture daily totals are 1, 1, 2, 4. Both whole-stay examples return the expected results. Deluxe-only totals are 1, 0, 1, 2.
- [ ] A Dec 22 arrival in 101 succeeds after A departs when turnover permits. A Dec 21 arrival conflicts. Adjacent bars open the correct records.
- [ ] Test pending confirmation, release, cancellation, maintenance, unassigned inventory, room moves, month and year boundaries, different browser and property timezones and stays spanning both edges.
- [ ] Verify booking creation from a tap and a range, preserved dates after editing, refreshed totals and simultaneous attempts for the last room.
- [ ] Verify unauthorized access is denied server-side. Switching properties during loading never reveals the previous property's data. Failed requests show Retry.
- [ ] Check 390px mobile and desktop widths, dark and light themes, keyboard use, sticky headers and a 30-day view with realistic room volume. Capture screenshots using synthetic records.
- [ ] Verify affected routes return 200 when authenticated. Run the design-system ratchet, type checks against the starting baseline, relevant tests and production build on the selected remote server. Report exact failures and unrun checks.

## 6. Deliver

Report server, remote path, branch, changed files, containers, ports, preview instructions, screenshots, test and build results, policy decisions and remaining risks. Include server-specific handoff checks and confirm production remained untouched. No deployment, production migration, merge or push is authorized by this document.
