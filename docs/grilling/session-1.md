# Grilling Session 1 — Campus room booking plan

- Date: 2026-12-14
- Topic: Grill the plan in `docs/brief.md`
- Skill used: `grilling` (plus `domain-modeling` guidance for glossary/ADR capture)
- Constraint: no application code written
- Outcome: shared understanding confirmed; out-of-scope items accepted

## Context (brief)

Source: `docs/brief.md`

> # Client brief
> We need a simple way for students and staff to book rooms on campus. Today rooms get double-booked all the time and nobody knows who has a room. People should be able to see what is free, book it, and cancel if their plans change. Some rooms are special and not everyone should be able to book them. It has to be easy to use.

## Q1 - How does the system know who is booking?

**Question:** The brief says “students and staff” and “some rooms are special and not everyone should be able to book them,” but it doesn’t mention accounts. How should a person be identified when booking/cancelling?

- **A (Recommended): No login; pick a person/role per action.** The UI asks for a name (free text) and role (`Student` or `Staff`) when making/cancelling a booking. Simple, fits H2/demo scope, and is enough to enforce “special rooms” rules.
- **B: Simple sign-in with predefined users.** A small user list (seeded in H2) and a login/select-user screen; role comes from the user record.
- **C: Real authentication.** Accounts/passwords (and likely registration/admin). Biggest scope.

**Recommendation:** A

**User answer (exact):**
> B, without any password: a user switcher with predefined Users seeded in H2.
> Each User has a name and one role, Student or Staff. The role comes from the
> User record and cannot be chosen when booking. The selected User is shown on
> every page. Record this as an ADR with A and C as rejected options.

**Recorded:** `docs/adr/0001-user-identity-via-predefined-switcher.md`, `docs/GLOSSARY.md` (User, Role, Selected User)

## Q2 - What is the time model for a booking?

**Question:** The brief says “see what is free, book it” and “double-booked all the time,” but doesn’t define when a room is occupied. Which model should we use?

- **A (Recommended): Fixed time slots on a date.** A **Booking** is for one **Room** on one date in one predefined slot (e.g., hourly slots like 08:00–09:00 … 16:00–17:00). Availability is a simple room/date/slot view; double-booking is “same room+date+slot already booked.”
- **B: Free-form start/end time.** User picks date and start/end times. Flexible, but requires overlap checks, duration rules, and more error cases.
- **C: Whole-day bookings only.** One booking reserves the room for the full day. Very simple, but too coarse for campus rooms.

**Recommendation:** A (fixed slots)

**User answer (exact):**
> A. One-hour slots from 08:00 to 18:00 (10 slots per day), Monday to Saturday.
> One Booking is one Room, one date and one slot. To get two hours, the User
> makes two Bookings. Past slots cannot be booked. A Booking can be made at most
> 14 days in advance. Refused requests show a clear error message.
> Record this as an ADR with B and C as rejected options.

**Recorded:** `docs/adr/0002-fixed-one-hour-time-slots.md`, `docs/GLOSSARY.md` (Room, Time Slot, Booking)

## Q3 - Which rooms are “special”, and who may book them?

**Question:** The brief says “Some rooms are special and not everyone should be able to book them.” Given we have `Student` and `Staff` roles, what’s the rule?

- **A (Recommended): Two room kinds — Standard and Staff-only.** Any **User** can book a **Standard Room**. Only a **Staff** **User** can book a **Staff-only Room**. If a Student tries to book a Staff-only Room, the app refuses and shows a clear error (e.g., “This room can only be booked by staff.”).
- **B: Per-room allowed roles (configurable).** Each **Room** stores which **Role**s may book it. More flexible, slightly more model complexity.
- **C: Special rooms are visible but not bookable in-app.** They appear as “restricted/unavailable to book”; handling is outside the app (but we have no admin role).

**Recommendation:** A

**User answer (exact):**
> A. Terms: "Standard Room" and "Restricted Room". Any User can book a Standard
> Room; only a Staff User can book a Restricted Room. Students still see
> Restricted Rooms and their free slots, marked "Staff only", but cannot book
> them. A direct request from a Student is also refused by the server with the
> message "This room can only be booked by staff."
> Record this as an ADR with B and C as rejected options.

**Recorded:** `docs/adr/0003-room-restriction-by-role.md`, `docs/GLOSSARY.md` (Standard Room, Restricted Room)

## Q4 - Who may cancel a Booking?

**Question:** The brief says “cancel if their plans change,” but not who can cancel whose **Booking**. Since actions happen as the **Selected User**, what’s the permission rule?

- **A (Recommended): Only the booking owner can cancel.** A **Booking** records the **User** who made it (the owner). Only that same **User**, when chosen as **Selected User**, may cancel it. A **Staff** **User** cannot cancel someone else’s **Booking**. A direct cancel request for a non-owned **Booking** is refused by the server with a clear error like “You can only cancel your own bookings.”
- **B: Owner or any Staff.** The owner can cancel their own **Booking**; any **Staff** **User** can also cancel any **Booking**.
- **C: Any Selected User can cancel any Booking.** Simplest, but makes cancellations unreliable.

**Recommendation:** A

**User answer (exact):**
> A. Term: "Owner" is the User who made the Booking. Only the Owner can cancel
> it, and only before the slot starts. Cancelling frees the slot immediately.
> The app asks for confirmation before cancelling. A "My Bookings" page lists the
> Selected User's upcoming Bookings, each with a Cancel button. A direct request
> from another User is refused by the server with the message
> "You can only cancel your own bookings."
> Record this as an ADR with B and C as rejected options.

**Recorded:** `docs/adr/0004-booking-cancellation-by-owner-only.md`, `docs/GLOSSARY.md` (Owner, Booking updated)

## Q5 - What does the availability view show for a booked slot?

**Question:** The brief says “nobody knows who has a room” (a pain point to fix) and “see what is free.” When a **Time Slot** is already booked, what should other **User**s see?

- **A (Recommended): Show the Owner’s name.** Each slot shows one of: `Free` (bookable action), `Booked by <Owner name>`, `Booked by you` (when the **Selected User** is the **Owner**), or `Staff only` (free **Restricted Room** slot shown to a **Student**). This directly solves “nobody knows who has a room” while keeping details minimal.
- **B: Show only “Booked” (no name).** Reveals availability but not who holds the room; doesn’t fully address the stated pain point.
- **C: Show owner name only on My Bookings / to Staff.** Adds role-based visibility rules and complexity.

**Recommendation:** A

**User answer (exact):**
> A. The room page shows one day at a time, today by default, with a date picker
> limited to the next 14 days. Each slot has exactly one label, in this order of
> priority: "Past", "Booked by you", "Booked by <Owner name>", "Staff only",
> "Free". Only "Free" slots have a Book button. Sunday shows the message
> "Rooms cannot be booked on Sunday." Each label has text, not only a colour.
> Record the decision and the terms in the glossary and an ADR.

**Recorded:** `docs/adr/0005-room-schedule-visibility-and-slot-labels.md`, `docs/GLOSSARY.md` (Room Schedule)

## Q6 - Which screens/pages should the app have (and how do you navigate)?

**Question:** We need to cover “see what is free, book it, and cancel…” plus the **Selected User** switcher shown on every page. I propose a minimal screen set:

- **A (Recommended): 3 pages + persistent switcher.**
  - **Top of every page:** “Selected User” switcher (dropdown of predefined **User**s + “Switch” button). Shows current **Selected User** name and **Role**.
  - **Rooms page (home, `/`):** lists all **Room**s (name, kind: Standard/Restricted). Clicking a room opens its **Room Schedule**.
  - **Room Schedule page (`/rooms/{id}`):** shows room name/kind, date picker (default today, max 14 days ahead, no Sundays selectable/handled), the day’s 10 **Time Slot**s with the labels from Q5, and a `Book` button only on `Free` slots. Booking posts and returns to the same room/date with a success message.
  - **My Bookings page (`/my-bookings`):** lists upcoming **Booking**s for the **Selected User** (room, date, slot) with a `Cancel` button each; cancel asks for confirmation (`Are you sure you want to cancel this booking?` / confirm form) then returns with a success message.
  - Simple nav links: “Rooms”, “My Bookings”.
- **B: Single page.** Rooms + schedule + my bookings all on one page (gets crowded/awkward with date+slots).
- **C: Separate “Book” form page.** Extra step instead of booking directly from a free slot.

**Recommendation:** A

**User answer (exact):** (answered after Q9 confirmation prompt)
> Yes, with these additions.
> - Switching the Selected User reloads the current page for the new User.
> - Booking is done from the Room Schedule page and keeps the same date.
>   Cancelling is done only from My Bookings.
> - My Bookings is sorted by date and slot. If empty, it shows
>   "You have no upcoming bookings."
> - An unknown room shows a "Room not found" page.
> - All pages share one layout and stay readable on a phone screen.

**Recorded:** `docs/adr/0008-ui-flow-and-page-scope.md`

## Q7 - What exact error/status messages should users see for refused or invalid actions?

**Question:** You already specified two: **Restricted Room** booked by a **Student** → `This room can only be booked by staff.` and cancelling someone else’s **Booking** → `You can only cancel your own bookings.` I recommend we pin down the rest now (shown as clear on-page messages, not stack traces):

- **A (Recommended): Use these specific messages.**
  - Book a past slot / past date: `Past time slots cannot be booked.`
  - Book more than 14 days in advance (or outside allowed date): `Bookings can be made at most 14 days in advance.`
  - Book on Sunday: `Rooms cannot be booked on Sunday.` (also shown on schedule page as decided)
  - Book a slot that is already booked (double-book/race): `This time slot is already booked.`
  - Book a **Restricted Room** as **Student** (server-side): `This room can only be booked by staff.` (already decided)
  - Cancel a **Booking** you don’t own (server-side): `You can only cancel your own bookings.` (already decided)
  - Cancel a **Booking** whose slot has started/passed: `This booking can no longer be cancelled.`
  - Cancel a **Booking** that no longer exists (already cancelled): `This booking no longer exists.`
  - Successful book: `Booking confirmed.`
  - Successful cancel: `Booking cancelled.`
- **B: Same cases, but you want different wording.** (Reply with the exact text you want per case.)
- **C: Keep messages generic/undecided for now.** (Not recommended—“clear error message” is a stated requirement.)

**Recommendation:** A

**User answer (exact):**
> A, with these additions.
> 1. If several rules fail, show only one message, checked in this order:
> role, Sunday, past, 14-day limit, already booked.
> 2. Double booking must be impossible even if two Users submit at the same time:
> one Room, date and slot can hold only one Booking, guaranteed by the database.
> The second User sees "This time slot is already booked."
> Record point 2 as an ADR, with "check only in the application code" as the
> rejected option.

**Recorded:** `docs/adr/0006-prevent-double-booking-with-database-constraint.md` (also captured validation order)

## Q8 - What predefined Users and Rooms should be seeded in H2?

**Question:** The app needs demo data on startup (no admin UI). We should fix a small, concrete set so behavior is easy to test and explain.

- **A (Recommended): Seed 3 Users and 3 Rooms.**
  - **Users:** `Alice` (Student), `Bob` (Staff), `Carol` (Student). Default **Selected User** on first visit = `Alice`.
  - **Rooms:** `Lecture Hall A101` (Standard Room), `Study Room B202` (Standard Room), `Staff Meeting Room C301` (Restricted Room).
  - This covers both roles and both room kinds, including the Student-vs-Restricted case.
- **B: Same structure, different names.** (Reply with the exact user names/roles and room names/kinds you want.)
- **C: Larger seed set.** More rooms/users, but more noise for a small demo.

**Recommendation:** A

**User answer (exact):**
> A. Seed the data only when the database is empty. Use H2 in file mode so that
> Bookings survive an application restart. Tests use an in-memory H2 database.
> There is no screen to add, edit or delete Users or Rooms: mark this as out of
> scope.

**Recorded:** `docs/adr/0007-seed-data-and-persistence-scope.md`

## Q9 - Do you confirm the screen/navigation plan (Q6)?

**Question:** This is the proposed minimal UI shape:

- **Top of every page:** **Selected User** switcher (predefined users dropdown + Switch). Shows **Selected User** name and **Role**.
- **Rooms page (`/`, home):** lists all **Room**s with name and kind (**Standard Room** / **Restricted Room**); click to open **Room Schedule**.
- **Room Schedule page (`/rooms/{id}`):** room name/kind, date picker (default today, max 14 days ahead, Sunday handled with the decided message), 10 **Time Slot**s with the decided labels, `Book` button only on `Free` slots; booking/cancel actions return to the relevant page with the decided success/error message.
- **My Bookings page (`/my-bookings`):** upcoming **Booking**s for **Selected User** (room, date, slot) with `Cancel` button; cancel asks `Are you sure you want to cancel this booking?` then confirms.
- **Nav:** links to Rooms and My Bookings on every page.

**Recommendation:** Yes (accept Q6 as written)

**User answer (exact):**
> Yes, with these additions.
> - Switching the Selected User reloads the current page for the new User.
> - Booking is done from the Room Schedule page and keeps the same date.
>   Cancelling is done only from My Bookings.
> - My Bookings is sorted by date and slot. If empty, it shows
>   "You have no upcoming bookings."
> - An unknown room shows a "Room not found" page.
> - All pages share one layout and stay readable on a phone screen.

**Recorded:** `docs/adr/0008-ui-flow-and-page-scope.md` (also confirms Q6)

## Q10 - What are the exact boundaries for “past” and “14 days in advance”?

**Question:** We’ve decided past slots can’t be booked, cancellation is only before the slot starts, and bookings can be made at most 14 days in advance. The exact boundary affects tests and edge cases.

- **A (Recommended): Use calendar-day + slot-start boundaries.**
  - **Past (booking/cancel):** a **Time Slot** is past when its start time is at or before the current time. So an in-progress slot cannot be booked and cannot be cancelled.
  - **14-day limit:** allowed booking dates are **today through today + 14 calendar days** (inclusive). The date picker offers only that range.
  - **Sunday:** if a Sunday falls inside that range, it can be selected/shown but the **Room Schedule** shows `Rooms cannot be booked on Sunday.` and no slot is bookable.
  - **“Upcoming Booking” (My Bookings):** a **Booking** whose slot start is in the future.
- **B: Different boundaries.** (Reply with the exact rule you want, e.g. “today + 13 days”, or “past only after slot end”, or “Sundays excluded from picker”.)
- **C: Leave boundaries to implementation.** (Not recommended—these rules are easy to misinterpret and test.)

**Recommendation:** A

**User answer (exact):**
> A. All dates and times use the campus time zone Africa/Casablanca. The current
> time comes from one injectable clock so that tests can fix "now". Examples to
> keep: at 09:00 exactly, the 09:00 slot is past; today+14 is allowed and
> today+15 is refused.

**Recorded:** `docs/adr/0009-time-boundaries-and-campus-time-zone.md`

## Q11 - Does “Past” override all other slot labels (and is anything else missing)?

**Question:** You specified label priority as: `Past`, `Booked by you`, `Booked by <Owner name>`, `Staff only`, `Free`. That means a past slot shows only `Past` (even if it was booked by you / by someone else / was a Staff-only free slot). That fits because past slots can’t be booked or cancelled.

- **A (Recommended): Yes — `Past` overrides everything.** Keep the priority exactly as stated. No other screens or booking/cancel rules beyond what we’ve decided (no admin screens, no past-booking list, no edit-user/room screens, no waitlist/notes/room capacity).
- **B: Different priority.** (Reply with the exact priority you want.)
- **C: There’s something missing.** (Tell me what’s missing.)

**Recommendation:** A

**User answer (exact):**
> C. Keep "Past" as top priority. Two things are still missing.
> 1. "Easy to use" means: from the home page a User can book a free slot in at
> most 3 clicks, without any instructions; every action shows a clear message.
> 2. A User can hold at most 3 upcoming Bookings, Students and Staff alike.
> A 4th is refused with "You already have 3 upcoming bookings." This check comes
> last in the validation order. Record it as an ADR with "no limit" rejected.
> Then list all glossary terms and all ADRs, and tell me any brief phrase that is
> still undecided. Do not write code.

**Recorded:** `docs/adr/0010-upcoming-booking-limit.md`, `docs/GLOSSARY.md` (Upcoming Booking), `docs/adr/0006-prevent-double-booking-with-database-constraint.md` (validation order updated to include upcoming-booking limit)

## Final confirmation

**Agent message (summary):** Listed remaining brief phrases/unspecified areas and asked for confirmation that they are out of scope.

**User answer (exact):**
> Confirmed. The listed items are out of scope for this plan. Record them in the
> glossary or an ADR only if needed, without new features.
> Then save the whole grilling (every question, its recommendation and my exact
> answer) in docs/grilling/session-1.md. Do not write application code.

**Recorded:** `docs/adr/0011-explicit-out-of-scope-items.md`

## Out-of-scope items (confirmed)

- Room attributes beyond name and kind (capacity, building/location, equipment, description)
- Room search/filtering
- Booking notes/purpose
- Notifications
- Recurring bookings
- Waitlists
- Room-capacity conflict handling beyond room/date/slot booking
- Booking history/admin views beyond the defined My Bookings upcoming list
- Admin/user/room management screens (add/edit/delete Users or Rooms)

## Documents produced

- `docs/GLOSSARY.md`
- `docs/adr/0001-user-identity-via-predefined-switcher.md`
- `docs/adr/0002-fixed-one-hour-time-slots.md`
- `docs/adr/0003-room-restriction-by-role.md`
- `docs/adr/0004-booking-cancellation-by-owner-only.md`
- `docs/adr/0005-room-schedule-visibility-and-slot-labels.md`
- `docs/adr/0006-prevent-double-booking-with-database-constraint.md`
- `docs/adr/0007-seed-data-and-persistence-scope.md`
- `docs/adr/0008-ui-flow-and-page-scope.md`
- `docs/adr/0009-time-boundaries-and-campus-time-zone.md`
- `docs/adr/0010-upcoming-booking-limit.md`
- `docs/adr/0011-explicit-out-of-scope-items.md`
- `docs/grilling/session-1.md` (this file)
