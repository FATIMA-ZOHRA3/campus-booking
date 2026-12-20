package edu.campus.booking.booking;

import static org.assertj.core.api.Assertions.assertThat;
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

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class BookingCancellationFlowTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            return Clock.fixed(
                    LocalDateTime.of(2026, 12, 15, 9, 0)
                            .atZone(ZoneId.of("Africa/Casablanca")).toInstant(),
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
    void selectedUserMustConfirmCancellationBeforeBookingIsDeleted() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        Room room = room("Lecture Hall A101");
        Booking booking = bookingRepository.save(new Booking(
                room, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), alice));
        MockHttpSession session = selectedUserSession(alice);
        String confirmationPath = "/bookings/" + booking.getId() + "/cancel";

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + confirmationPath + "\"")))
                .andExpect(content().string(containsString("Cancel")));

        mockMvc.perform(get(confirmationPath).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Are you sure you want to cancel this booking?")))
                .andExpect(content().string(containsString("action=\"" + confirmationPath + "\"")))
                .andExpect(content().string(containsString("method=\"post\"")));

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lecture Hall A101")))
                .andExpect(content().string(containsString("10:00-11:00")));
    }

    @Test
    void ownerConfirmationDeletesBookingShowsSuccessOnceAndFreesTimeSlot() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        Room room = room("Lecture Hall A101");
        Booking booking = bookingRepository.save(new Booking(
                room, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), alice));
        MockHttpSession session = selectedUserSession(alice);
        String confirmationPath = "/bookings/" + booking.getId() + "/cancel";

        MvcResult cancellation = mockMvc.perform(post(confirmationPath).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("message", "Booking cancelled."))
                .andReturn();

        mockMvc.perform(get(cancellation.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booking cancelled.")))
                .andExpect(content().string(containsString("You have no upcoming bookings.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Lecture Hall A101"))));

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Booking cancelled."))));

        String schedule = mockMvc.perform(get("/rooms/" + room.getId())
                        .param("date", "2026-12-16")
                        .session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        int slotStart = schedule.indexOf("<td>10:00-11:00</td>");
        assertThat(slotStart).isGreaterThanOrEqualTo(0);
        int rowEnd = schedule.indexOf("</tr>", slotStart);
        assertThat(schedule.substring(slotStart, rowEnd)).contains("Free");
    }

    @Test
    void cancellationRefusalsUseRequiredOrderAndLeaveBookingsUnchanged() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        Room room = room("Lecture Hall A101");
        Booking upcomingBooking = bookingRepository.save(new Booking(
                room, LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), alice));
        Booking startedBooking = bookingRepository.save(new Booking(
                room, LocalDate.of(2026, 12, 15), LocalTime.of(9, 0), alice));
        MockHttpSession bobSession = selectedUserSession(bob);

        assertCancellationRefusal(bobSession, 999999L, "This booking no longer exists.", alice.getId());
        assertCancellationRefusal(
                bobSession, upcomingBooking.getId(), "You can only cancel your own bookings.", alice.getId());
        assertCancellationRefusal(
                bobSession, startedBooking.getId(), "You can only cancel your own bookings.", alice.getId());

        MockHttpSession aliceSession = selectedUserSession(alice);
        assertCancellationRefusal(
                aliceSession, startedBooking.getId(), "This booking can no longer be cancelled.", bob.getId());
        assertCancellationRefusal(
                aliceSession, startedBooking.getId(), "This booking can no longer be cancelled.", bob.getId());

        mockMvc.perform(get("/my-bookings").session(selectedUserSession(alice)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10:00-11:00")));

        mockMvc.perform(get("/rooms/" + room.getId())
                        .param("date", "2026-12-16")
                        .session(bobSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Booked by Alice")));
    }

    private void assertCancellationRefusal(MockHttpSession session,
                                           Long bookingId,
                                           String message,
                                           Long spoofedSelectedUserId) throws Exception {
        MvcResult refusal = mockMvc.perform(post("/bookings/" + bookingId + "/cancel")
                        .session(session)
                        .param("userId", spoofedSelectedUserId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("message", message))
                .andReturn();

        mockMvc.perform(get(refusal.getResponse().getRedirectedUrl()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(message)));

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(message))));
    }

    private MockHttpSession selectedUserSession(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", user.getId());
        return session;
    }

    private Room room(String name) {
        return roomRepository.findAll().stream()
                .filter(room -> room.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
