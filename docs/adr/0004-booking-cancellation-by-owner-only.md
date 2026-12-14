# Only the booking owner may cancel, and only before the slot starts

A **Booking** has an **Owner**: the **User** who made the **Booking**. Only the **Owner** may cancel a **Booking**, and only before the **Time Slot** starts. Cancellation is confirmed in the app before it happens and frees the **Time Slot** immediately. A "My Bookings" page lists the **Selected User**'s upcoming **Booking**s, each with a Cancel action. A direct cancellation request from a **User** other than the **Owner** is refused by the server with the message "You can only cancel your own bookings."

## Considered Options

- **A: Only the Owner can cancel their own Booking (before slot start)** — Chosen.
- **B: Owner or any Staff can cancel** — Rejected because it allows staff to remove other users' bookings without an explicit administrative need in the brief.
- **C: Any Selected User can cancel any Booking** — Rejected because it makes bookings unreliable and undermines trust.
