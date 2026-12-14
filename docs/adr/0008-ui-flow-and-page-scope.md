# Define minimal UI flow and page scope

The app has three pages with a shared layout that stays readable on a phone screen: **Rooms** (`/`, home), **Room Schedule** (`/rooms/{id}`), and **My Bookings** (`/my-bookings`), with navigation links to Rooms and My Bookings on every page. The **Selected User** switcher appears on every page and switching the **Selected User** reloads the current page for the new **User**.

Booking is done from the **Room Schedule** page and keeps the same date. Cancellation is done only from the **My Bookings** page and asks for confirmation before cancelling. **My Bookings** lists the **Selected User**'s upcoming **Booking**s sorted by date and **Time Slot**; if empty, it shows "You have no upcoming bookings." An unknown room shows a "Room not found" page.

Adding, editing, or deleting **User**s or **Room**s is out of scope.

## Considered Options

- **Three pages with booking on Room Schedule and cancellation on My Bookings** — Chosen, because it keeps each task clear and minimal.
- **Single page for all tasks** — Rejected because it becomes crowded and awkward with room/date/slot selection.
- **Separate booking form page** — Rejected because it adds an extra step without benefit.
