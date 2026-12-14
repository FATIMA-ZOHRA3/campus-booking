# Show room availability per day with explicit slot labels

The **Room Schedule** shows one **Room** for one day at a time, defaulting to today, with a date picker limited to the next 14 days. Each **Time Slot** shows exactly one text label, in this priority order: "Past", "Booked by you", "Booked by <Owner name>", "Staff only", "Free". Only "Free" slots have a Book action. On Sunday the page shows the message "Rooms cannot be booked on Sunday." Each label is shown as text, not by colour alone. We chose this to make availability and room ownership clear, which addresses the brief's double-booking and "nobody knows who has a room" problems.

## Considered Options

- **A: Show Owner name on booked slots with explicit text labels** — Chosen.
- **B: Show only "Booked" with no Owner name** — Rejected because it does not solve the "nobody knows who has a room" problem.
- **C: Show Owner name only to Staff or only on My Bookings** — Rejected because it adds visibility rules and leaves the main availability view ambiguous.
