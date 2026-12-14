# Use campus time zone and explicit time boundaries

All dates and times use the campus time zone `Africa/Casablanca`. The current time comes from one injectable clock so tests can fix "now".

A **Time Slot** is past when its start time is at or before the current time (for example, at 09:00 the 09:00-10:00 slot is past). An in-progress or past **Time Slot** cannot be booked and cannot be cancelled. Allowed booking dates are today through today plus 14 calendar days, inclusive (`today+14` allowed, `today+15` refused). A **Booking** is "upcoming" when its **Time Slot** start is in the future.

## Considered Options

- **Calendar-day/slot-start boundaries with campus time zone and injectable clock** — Chosen, because it makes edge cases explicit and testable.
- **Implicit system-default time and ad hoc "now" checks** — Rejected, because it makes tests brittle and boundary behavior ambiguous.
