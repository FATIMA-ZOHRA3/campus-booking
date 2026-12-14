# Use fixed one-hour time slots for bookings

A **Booking** is for one **Room**, one date, and one **Time Slot**. **Time Slot**s are fixed one-hour periods from 08:00 to 18:00 (10 slots per day), Monday to Saturday. To reserve a longer period, a **User** makes multiple **Booking**s. A **Booking** cannot be made for a past **Time Slot** and cannot be made more than 14 days in advance. Refused booking requests show a clear error message. We chose this to make availability and double-booking rules simple and predictable.

## Considered Options

- **A: Fixed one-hour time slots on a date** — Chosen.
- **B: Free-form start/end time** — Rejected because overlap checks, duration rules, and edge cases add complexity beyond the brief's needs.
- **C: Whole-day bookings only** — Rejected because it is too coarse for campus room use and would block reasonable same-day sharing.
