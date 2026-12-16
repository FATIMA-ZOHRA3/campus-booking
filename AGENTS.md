# Campus room booking
A small Spring Boot web app to view, book and cancel campus rooms.

## Commands
- ./mvnw verify (compile and run all tests; Windows: .\mvnw.cmd verify)
- ./mvnw spring-boot:run (start the app on http://localhost:8080)

## Rules
- Java 21, Spring Boot, Thymeleaf, Spring Data JPA, H2. Use jakarta.* imports.
- Organise code by feature (room, booking), not by layer.
- Use the terms defined in docs/GLOSSARY.md, exactly, in class and method names too.
- Write a failing test before any code.
- Run verify before every commit.
- Never delete or weaken an existing test without asking.
- Tests fix the Clock from the campus local time (LocalDateTime at Africa/Casablanca), never from a UTC instant. Run the tests with Java 21 like the CI.
