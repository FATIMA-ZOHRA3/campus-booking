# Keep unspecified brief areas out of scope

The following items are not specified by `docs/brief.md` and are explicitly out of scope for this plan: room attributes beyond name and kind (capacity, building/location, equipment, description), room search/filtering, booking notes/purpose, notifications, recurring bookings, waitlists, room-capacity conflict handling beyond room/date/slot booking, and any booking history/admin views beyond the defined **My Bookings** upcoming list. Existing admin/user/room management remains out of scope (see ADR 0007/0008).

## Considered Options

- **Treat unspecified items as out of scope** — Chosen, to keep the app small and aligned with the brief.
- **Add extra features to cover unspecified areas** — Rejected, because they add scope and new product decisions not required by the brief.
