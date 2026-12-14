# Restrict some rooms to staff bookings

A **Room** is either a **Standard Room** or a **Restricted Room**. Any **User** can book a **Standard Room**. Only a **Staff** **User** can book a **Restricted Room**. **Restricted Room**s and their free **Time Slot**s remain visible to **Student** **User**s and are marked "Staff only", but a **Student** cannot book them. A direct booking request for a **Restricted Room** by a **Student** is also refused by the server with the message "This room can only be booked by staff."

## Considered Options

- **A: Two room kinds — Standard Room and Restricted Room** — Chosen.
- **B: Per-room allowed roles (configurable)** — Rejected because it adds model/configuration complexity beyond the brief's stated need.
- **C: Special rooms visible but not bookable in-app** — Rejected because the app must still make availability visible and enforce the restriction clearly for students.
