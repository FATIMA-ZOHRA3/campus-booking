package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.User;
import edu.campus.booking.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.datasource.url=jdbc:h2:mem:booking-limit-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
class BookingLimitTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            return Clock.fixed(
                    LocalDateTime.of(2026, 12, 15, 9, 0)
                            .atZone(ZoneId.of("Africa/Casablanca"))
                            .toInstant(),
                    ZoneId.of("Africa/Casablanca"));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void clearBookings() {
        bookingRepository.deleteAll();
    }

    @Test
    void fourthUpcomingBookingIsRefusedForStudentAndStaff() throws Exception {
        Room standardRoom = room("Lecture Hall A101");
        Room restrictedRoom = room("Staff Meeting Room C301");
        User alice = user("Alice");
        User bob = user("Bob");
        LocalDate existingDate = LocalDate.of(2026, 12, 21);
        seedBookings(alice, standardRoom, existingDate, LocalTime.of(10, 0),
                LocalTime.of(11, 0), LocalTime.of(12, 0));
        seedBookings(bob, restrictedRoom, existingDate, LocalTime.of(10, 0),
                LocalTime.of(11, 0), LocalTime.of(12, 0));

        LocalDate aliceRequestDate = LocalDate.of(2026, 12, 22);
        MvcResult aliceResult = postBooking(standardRoom, aliceRequestDate, LocalTime.of(13, 0), alice);
        LocalDate bobRequestDate = LocalDate.of(2026, 12, 23);
        MvcResult bobResult = postBooking(restrictedRoom, bobRequestDate, LocalTime.of(13, 0), bob);

        assertAll(
                () -> assertEquals(302, aliceResult.getResponse().getStatus()),
                () -> assertEquals("/rooms/" + standardRoom.getId() + "?date=" + aliceRequestDate,
                        aliceResult.getResponse().getRedirectedUrl()),
                () -> assertEquals("You already have 3 upcoming bookings.",
                        aliceResult.getFlashMap().get("message")),
                () -> assertEquals(3, countBookingsOwnedBy(alice)),
                () -> assertEquals(302, bobResult.getResponse().getStatus()),
                () -> assertEquals("/rooms/" + restrictedRoom.getId() + "?date=" + bobRequestDate,
                        bobResult.getResponse().getRedirectedUrl()),
                () -> assertEquals("You already have 3 upcoming bookings.",
                        bobResult.getFlashMap().get("message")),
                () -> assertEquals(3, countBookingsOwnedBy(bob)));
    }

    @Test
    void cancellingOneOfThreeUpcomingBookingsAllowsAnotherBooking() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = user("Alice");
        LocalDate existingDate = LocalDate.of(2026, 12, 21);
        seedBookings(alice, room, existingDate,
                LocalTime.of(10, 0), LocalTime.of(11, 0), LocalTime.of(12, 0));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", alice.getId());

        LocalDate requestedDate = LocalDate.of(2026, 12, 22);
        MvcResult refusedFourthBooking = postBooking(room, requestedDate, LocalTime.of(13, 0), alice);
        Booking bookingToCancel = bookingRepository.findAll().stream()
                .filter(booking -> booking.getOwner().getId().equals(alice.getId()))
                .findFirst()
                .orElseThrow();

        assertAll(
                () -> assertEquals("You already have 3 upcoming bookings.",
                        refusedFourthBooking.getFlashMap().get("message")),
                () -> assertEquals(3, countBookingsOwnedBy(alice)));

        String confirmationPath = "/bookings/" + bookingToCancel.getId() + "/cancel";
        mockMvc.perform(get(confirmationPath).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Are you sure you want to cancel this booking?")));

        MvcResult cancellation = mockMvc.perform(post(confirmationPath).session(session))
                .andReturn();
        assertAll(
                () -> assertEquals(302, cancellation.getResponse().getStatus()),
                () -> assertEquals("Booking cancelled.", cancellation.getFlashMap().get("message")),
                () -> assertEquals(2, countBookingsOwnedBy(alice)));

        MvcResult replacementBooking = postBooking(room, requestedDate, LocalTime.of(13, 0), alice);
        assertAll(
                () -> assertEquals("Booking confirmed.",
                        replacementBooking.getFlashMap().get("message")),
                () -> assertEquals(3, countBookingsOwnedBy(alice)),
                () -> assertTrue(bookingRepository.findAll().stream()
                        .anyMatch(booking -> booking.getOwner().getId().equals(alice.getId())
                                && booking.getDate().equals(requestedDate)
                                && booking.getTimeSlotStart().equals(LocalTime.of(13, 0)))));
    }

    @Test
    void pastBookingDoesNotCountTowardUpcomingBookingLimit() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = user("Alice");
        bookingRepository.save(new Booking(room, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), alice));
        seedBookings(alice, room, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), LocalTime.of(11, 0));

        MvcResult thirdUpcomingBooking = postBooking(
                room, LocalDate.of(2026, 12, 16), LocalTime.of(12, 0), alice);
        MvcResult fourthUpcomingBooking = postBooking(
                room, LocalDate.of(2026, 12, 16), LocalTime.of(13, 0), alice);

        assertAll(
                () -> assertEquals("Booking confirmed.",
                        thirdUpcomingBooking.getFlashMap().get("message")),
                () -> assertEquals("You already have 3 upcoming bookings.",
                        fourthUpcomingBooking.getFlashMap().get("message")),
                () -> assertEquals(4, countBookingsOwnedBy(alice)));
    }

    @Test
    void upcomingBookingLimitIsCheckedAfterEveryOtherValidationRule() throws Exception {
        Room standardRoom = room("Lecture Hall A101");
        Room restrictedRoom = room("Staff Meeting Room C301");
        User alice = user("Alice");
        User bob = user("Bob");
        seedBookings(alice, standardRoom,
                LocalDate.of(2026, 12, 16), LocalTime.of(13, 0));
        seedBookings(alice, standardRoom,
                LocalDate.of(2026, 12, 17), LocalTime.of(13, 0));
        seedBookings(alice, standardRoom,
                LocalDate.of(2026, 12, 18), LocalTime.of(13, 0));

        LocalDate distantSunday = LocalDate.of(2027, 1, 3);
        seedBookings(bob, restrictedRoom, distantSunday, LocalTime.of(10, 0));
        seedBookings(bob, standardRoom, distantSunday, LocalTime.of(10, 0));
        seedBookings(bob, standardRoom, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0));
        seedBookings(bob, standardRoom, LocalDate.of(2026, 12, 30), LocalTime.of(10, 0));
        seedBookings(bob, standardRoom, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0));

        MvcResult roleFailure = postBooking(restrictedRoom, distantSunday, LocalTime.of(10, 0), alice);
        MvcResult sundayFailure = postBooking(standardRoom, distantSunday, LocalTime.of(10, 0), alice);
        MvcResult pastFailure = postBooking(
                standardRoom, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), alice);
        MvcResult fourteenDayFailure = postBooking(
                standardRoom, LocalDate.of(2026, 12, 30), LocalTime.of(10, 0), alice);
        MvcResult alreadyBookedFailure = postBooking(
                standardRoom, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), alice);

        assertAll(
                () -> assertEquals("This room can only be booked by staff.",
                        roleFailure.getFlashMap().get("message")),
                () -> assertEquals("Rooms cannot be booked on Sunday.",
                        sundayFailure.getFlashMap().get("message")),
                () -> assertEquals("Past time slots cannot be booked.",
                        pastFailure.getFlashMap().get("message")),
                () -> assertEquals("Bookings can be made at most 14 days in advance.",
                        fourteenDayFailure.getFlashMap().get("message")),
                () -> assertEquals("This time slot is already booked.",
                        alreadyBookedFailure.getFlashMap().get("message")));
    }

    private MvcResult postBooking(Room room, LocalDate date, LocalTime timeSlotStart, User selectedUser)
            throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", selectedUser.getId());
        return mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", timeSlotStart.toString())
                        .session(session))
                .andReturn();
    }

    private void seedBookings(User owner, Room room, LocalDate date, LocalTime... timeSlotStarts) {
        bookingRepository.saveAll(List.of(timeSlotStarts).stream()
                .map(timeSlotStart -> new Booking(room, date, timeSlotStart, owner))
                .toList());
    }

    private long countBookingsOwnedBy(User owner) {
        return bookingRepository.findAll().stream()
                .filter(booking -> booking.getOwner().getId().equals(owner.getId()))
                .count();
    }

    private Room room(String name) {
        return roomRepository.findAll().stream()
                .filter(candidate -> candidate.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private User user(String name) {
        return userRepository.findByName(name).orElseThrow();
    }
}
