# Limit each user to 3 upcoming bookings

A **User** can hold at most 3 **Upcoming Booking**s, for both `Student` and `Staff` **Role**s. A booking request that would create a 4th **Upcoming Booking** is refused with the message "You already have 3 upcoming bookings." This check is applied last in the booking validation order (after role, Sunday, past, 14-day limit, and already booked).

"Easy to use" means a **User** can book a free **Time Slot** from the home page in at most 3 clicks, without instructions, and every action shows a clear message.

## Considered Options

- **Limit of 3 Upcoming Bookings per User** — Chosen, to keep room access fair and prevent one user from hoarding slots.
- **No limit** — Rejected, because a single user could reserve many slots and make rooms unavailable to others.
