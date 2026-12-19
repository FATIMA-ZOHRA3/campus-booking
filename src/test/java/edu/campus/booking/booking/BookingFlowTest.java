package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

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

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.User;
import edu.campus.booking.user.UserRepository;

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class BookingFlowTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            return Clock.fixed(
                    LocalDateTime.of(2026, 12, 15, 9, 0).atZone(ZoneId.of("Africa/Casablanca")).toInstant(),
                    ZoneId.of("Africa/Casablanca"));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @BeforeEach
    void clearBookings() {
        bookingRepository.deleteAll();
    }

    @Test
    void selectedUserBooksFreeTimeSlotOnStandardRoomAndReturnsToSameSchedule() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", alice.getId());

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-16")
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=2026-12-16"))
                .andExpect(flash().attribute("message", "Booking confirmed."))
                .andReturn();

        mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-16\"")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Booked by you")))
                .andExpect(content().string(containsString("Booking confirmed.")));
    }

    @Test
    void bookingRequestForUnknownRoomRedirectsHomeWithoutCreatingBooking() throws Exception {
        long bookingsBefore = bookingRepository.count();

        mockMvc.perform(post("/bookings")
                        .param("roomId", "9999")
                        .param("date", "2026-12-16")
                        .param("start", "10:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        assertEquals(bookingsBefore, bookingRepository.count());
    }

    @Test
    void invalidTimeSlotStartsAreRefusedWithoutCreatingBookings() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 26);
        MockHttpSession session = selectedUserSession(alice);
        long bookingsBefore = bookingRepository.count();

        for (String start : List.of("07:00", "12:30", "18:00")) {
            mockMvc.perform(post("/bookings")
                            .param("roomId", room.getId().toString())
                            .param("date", date.toString())
                            .param("start", start)
                            .session(session))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                    .andExpect(flash().attribute("message", "Invalid time slot."));
        }

        assertEquals(bookingsBefore, bookingRepository.count());
    }

    @Test
    void requestUserOrOwnerParameterCannotChangeBookingOwnerFromSelectedUser() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        User carol = userRepository.findByName("Carol").orElseThrow();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult userIdResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-17")
                        .param("start", "10:00")
                        .param("userId", bob.getId().toString())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        mockMvc.perform(get(userIdResult.getResponse().getRedirectedUrl())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booked by you")))
                .andExpect(content().string(not(containsString("Booked by Bob"))));

        MvcResult ownerIdResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-18")
                        .param("start", "10:00")
                        .param("ownerId", carol.getId().toString())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        mockMvc.perform(get(ownerIdResult.getResponse().getRedirectedUrl())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booked by you")))
                .andExpect(content().string(not(containsString("Booked by Carol"))));
    }

    @Test
    void staffSelectedUserCanBookFreeTimeSlotOnRestrictedRoom() throws Exception {
        Room room = room("Staff Meeting Room C301");
        User bob = userRepository.findByName("Bob").orElseThrow();
        MockHttpSession session = selectedUserSession(bob);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-19")
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=2026-12-19"))
                .andReturn();

        mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Booked by you")));
    }

    @Test
    void studentCannotBookRestrictedRoom() throws Exception {
        Room room = room("Staff Meeting Room C301");
        User alice = userRepository.findByName("Alice").orElseThrow();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-16")
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=2026-12-16"))
                .andExpect(flash().attribute("message", "This room can only be booked by staff."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Staff only")))
                .andExpect(content().string(not(containsString("Booked by you"))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "This room can only be booked by staff."));
    }

    @Test
    void studentRestrictedRoomCheckPrecedesAlreadyBookedCheck() throws Exception {
        Room room = room("Staff Meeting Room C301");
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 24);
        LocalTime timeSlotStart = LocalTime.of(13, 0);
        assertEquals(0, bookingRepository.findByRoomAndDate(room, date).size());

        mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", timeSlotStart.toString())
                        .session(selectedUserSession(bob)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "Booking confirmed."));
        assertEquals(1, bookingRepository.findByRoomAndDate(room, date).size());

        MockHttpSession aliceSession = selectedUserSession(alice);
        MvcResult aliceBookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", timeSlotStart.toString())
                        .session(aliceSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "This room can only be booked by staff."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(aliceBookingResult.getResponse().getRedirectedUrl())
                        .session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booked by Bob")))
                .andExpect(content().string(not(containsString("Booked by Alice"))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "This room can only be booked by staff."));
        assertEquals(1, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void bookingOnSundayIsRefused() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 20);
        int bookingsBefore = bookingRepository.findByRoomAndDate(room, date).size();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "Rooms cannot be booked on Sunday."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString("Booked by you"))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "Rooms cannot be booked on Sunday."));
        assertEquals(bookingsBefore, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void bookingTimeSlotAtCurrentTimeIsRefusedAsPast() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 15);
        int bookingsBefore = bookingRepository.findByRoomAndDate(room, date).size();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", "09:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "Past time slots cannot be booked."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Past time slots cannot be booked.")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(rowContaining(redirectedPage, "09:00-10:00").contains("Booked by you"));
        assertEquals(1, countOccurrences(redirectedPage, "Past time slots cannot be booked."));
        assertEquals(bookingsBefore, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void bookingPastDateReturnsToThatDate() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 14);
        int bookingsBefore = bookingRepository.findByRoomAndDate(room, date).size();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "Past time slots cannot be booked."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-14\"")))
                .andExpect(content().string(containsString("Past time slots cannot be booked.")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "Past time slots cannot be booked."));
        assertEquals(bookingsBefore, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void bookingMoreThan14DaysAheadIsRefused() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 30);
        int bookingsBefore = bookingRepository.findByRoomAndDate(room, date).size();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "Bookings can be made at most 14 days in advance."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-30\"")))
                .andExpect(content().string(containsString("Bookings can be made at most 14 days in advance.")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "Bookings can be made at most 14 days in advance."));
        assertEquals(bookingsBefore, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void alreadyBookedTimeSlotIsRefusedWithoutCreatingAnotherBooking() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 22);
        bookingRepository.save(new Booking(room, date, LocalTime.of(13, 0), bob));
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", date.toString())
                        .param("start", "13:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + room.getId() + "?date=" + date))
                .andExpect(flash().attribute("message", "This time slot is already booked."))
                .andReturn();

        String redirectedPage = mockMvc.perform(get(bookingResult.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booked by Bob")))
                .andExpect(content().string(not(containsString("Booked by you"))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "This time slot is already booked."));
        assertEquals(1, bookingRepository.findByRoomAndDate(room, date).size());
    }

    @Test
    void bookingValidationShowsOnlyTheFirstErrorInRequiredOrder() throws Exception {
        Room restrictedRoom = room("Staff Meeting Room C301");
        Room standardRoom = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();

        LocalDate distantSunday = LocalDate.of(2027, 1, 3);
        bookingRepository.save(new Booking(restrictedRoom, distantSunday, LocalTime.of(10, 0), bob));
        mockMvc.perform(post("/bookings")
                        .param("roomId", restrictedRoom.getId().toString())
                        .param("date", distantSunday.toString())
                        .param("start", "10:00")
                        .session(selectedUserSession(alice)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", "This room can only be booked by staff."));

        LocalDate pastSunday = LocalDate.of(2026, 12, 13);
        bookingRepository.save(new Booking(standardRoom, pastSunday, LocalTime.of(10, 0), bob));
        mockMvc.perform(post("/bookings")
                        .param("roomId", standardRoom.getId().toString())
                        .param("date", pastSunday.toString())
                        .param("start", "10:00")
                        .session(selectedUserSession(alice)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", "Rooms cannot be booked on Sunday."));

        LocalDate today = LocalDate.of(2026, 12, 15);
        bookingRepository.save(new Booking(standardRoom, today, LocalTime.of(9, 0), bob));
        mockMvc.perform(post("/bookings")
                        .param("roomId", standardRoom.getId().toString())
                        .param("date", today.toString())
                        .param("start", "09:00")
                        .session(selectedUserSession(alice)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", "Past time slots cannot be booked."));

        LocalDate beyondLimit = LocalDate.of(2026, 12, 30);
        bookingRepository.save(new Booking(standardRoom, beyondLimit, LocalTime.of(10, 0), bob));
        mockMvc.perform(post("/bookings")
                        .param("roomId", standardRoom.getId().toString())
                        .param("date", beyondLimit.toString())
                        .param("start", "10:00")
                        .session(selectedUserSession(alice)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", "Bookings can be made at most 14 days in advance."));
    }

    @Test
    void bookingConfirmationIsShownOnceAfterRedirectAndNotOnNextScheduleRequest() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        MockHttpSession session = selectedUserSession(alice);

        MvcResult bookingResult = mockMvc.perform(post("/bookings")
                        .param("roomId", room.getId().toString())
                        .param("date", "2026-12-21")
                        .param("start", "10:00")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String scheduleUrl = bookingResult.getResponse().getRedirectedUrl();
        String redirectedPage = mockMvc.perform(get(scheduleUrl)
                        .session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(1, countOccurrences(redirectedPage, "Booking confirmed."));

        mockMvc.perform(get(scheduleUrl).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Booking confirmed."))));
    }

    @Test
    void pastBookingStillRendersPastAndHasNoBookAction() throws Exception {
        Room room = room("Lecture Hall A101");
        User alice = userRepository.findByName("Alice").orElseThrow();
        bookingRepository.saveAll(List.of(
                new Booking(room, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), alice),
                new Booking(room, LocalDate.of(2026, 12, 15), LocalTime.of(10, 0), alice)));
        MockHttpSession session = selectedUserSession(alice);

        String html = mockMvc.perform(get("/rooms/" + room.getId())
                        .param("date", "2026-12-15")
                        .session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String pastSlotRow = rowContaining(html, "08:00-09:00");
        assertTrue(pastSlotRow.contains(">Past<"));
        assertFalse(pastSlotRow.contains("Booked by"));
        assertFalse(pastSlotRow.contains(">Book<"));
        assertTrue(rowContaining(html, "10:00-11:00").contains(">Booked by you<"));
    }

    private MockHttpSession selectedUserSession(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", user.getId());
        return session;
    }

    private int countOccurrences(String text, String fragment) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(fragment, index)) >= 0) {
            count++;
            index += fragment.length();
        }
        return count;
    }

    private String rowContaining(String html, String text) {
        int start = html.indexOf(text);
        assertTrue(start >= 0);
        int rowStart = html.lastIndexOf("<tr>", start);
        int rowEnd = html.indexOf("</tr>", start);
        assertTrue(rowStart >= 0 && rowEnd >= 0);
        return html.substring(rowStart, rowEnd);
    }

    private Room room(String name) {
        return roomRepository.findAll().stream().filter(room -> room.getName().equals(name)).findFirst().orElseThrow();
    }
}
