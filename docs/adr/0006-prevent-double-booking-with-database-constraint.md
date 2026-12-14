# Prevent double booking with a database constraint

A **Room**, date, and **Time Slot** can hold only one **Booking**. This is guaranteed by a database constraint (unique on room, date, and time slot), not only by an application-level check. When two **User**s submit a booking for the same **Room**, date, and **Time Slot** at the same time, one succeeds and the other sees the message "This time slot is already booked."

Booking request validation shows only one error message when several rules fail, checked in this order: role, Sunday, past, 14-day limit, already booked, upcoming-booking limit.

## Considered Options

- **Database constraint (plus application check/message handling)** — Chosen, because it makes double booking impossible even under concurrent submissions.
- **Check only in the application code** — Rejected, because concurrent requests can both pass the check and create conflicting **Booking**s.
