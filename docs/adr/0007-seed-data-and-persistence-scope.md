# Seed predefined data and persist bookings in a file-based H2 database

The app seeds predefined **User**s and **Room**s only when the database is empty. The seeded **User**s are Alice (`Student`), Bob (`Staff`), and Carol (`Student`), with Alice as the default **Selected User** on first visit. The seeded **Room**s are Lecture Hall A101 (**Standard Room**), Study Room B202 (**Standard Room**), and Staff Meeting Room C301 (**Restricted Room**).

H2 runs in file mode so **Booking**s survive an application restart. Automated tests use an in-memory H2 database. Adding, editing, or deleting **User**s or **Room**s is out of scope; there are no admin screens.

## Considered Options

- **Seed only when empty + file-based H2 + in-memory H2 for tests** — Chosen, because it preserves demo bookings across restarts while keeping tests isolated and repeatable.
- **Seed on every startup / reset data on startup** — Rejected, because it would discard bookings and defeat the purpose of restart persistence.
- **In-memory H2 for the app runtime** — Rejected, because bookings would be lost on restart.
