# Identify users with a predefined user switcher (no password)

For this demo app, people are identified by selecting a predefined **User** from a switcher seeded in H2. Each **User** has a name and one **Role** (`Student` or `Staff`); the **Role** comes from the **User** record and cannot be chosen when booking. The **Selected User** is shown on every page. We chose this to support role-based booking rules with minimal scope and no authentication complexity.

## Considered Options

- **A: No login; pick name/role per action** — Rejected because role would be self-selected at booking time, making “special room” restrictions unenforceable and easy to bypass.
- **B: Predefined user switcher seeded in H2 (no password)** — Chosen.
- **C: Real authentication (accounts/passwords)** — Rejected as out of scope for the brief and the demo/H2 setup; adds significant complexity without helping answer the core booking questions.
