# Campus room booking

A simple web app for seeing campus room availability and managing room bookings for students and staff.

## Language

**User**:
A predefined person (student or staff member) who can use the app. A **User** has a name and one **Role**.
_Avoid_: account, login, profile

**Role**:
The permission category of a **User**: either `Student` or `Staff`. A **User**'s **Role** determines which **Room**s they may book.
_Avoid_: user type, permission level

**Selected User**:
The **User** currently chosen in the user switcher. The **Selected User** is shown on every page and is the actor for booking and cancellation actions.
_Avoid_: current user, logged-in user, session user

**Room**:
A campus space that can be reserved by a **User** through a **Booking**. A **Room** is either a **Standard Room** or a **Restricted Room**.
_Avoid_: space, venue, location

**Standard Room**:
A **Room** that any **User** may book.
_Avoid_: normal room, regular room, public room

**Restricted Room**:
A **Room** that only a **User** with the `Staff` **Role** may book. It is visible to all **User**s; for a `Student`, its free **Time Slot**s are marked "Staff only".
_Avoid_: special room, private room, staff room

**Time Slot**:
A fixed one-hour period in which a **Room** may be reserved. A **Booking** occupies exactly one **Time Slot**.
_Avoid_: time block, period, meeting time

**Booking**:
A reservation made by a **User** for one **Room** on one date in one **Time Slot**. A **Booking** has an **Owner**.
_Avoid_: reservation, appointment, booking request

**Owner**:
The **User** who made a **Booking**. Only the **Owner** may cancel that **Booking**.
_Avoid_: creator, booker, reserver

**Upcoming Booking**:
A **Booking** whose **Time Slot** start is in the future.
_Avoid_: future booking, active booking

**Room Schedule**:
The day view of a **Room** showing each **Time Slot** and its booking status for that date.
_Avoid_: calendar, timetable, availability grid