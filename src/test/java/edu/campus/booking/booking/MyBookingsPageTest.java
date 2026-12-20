package edu.campus.booking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class MyBookingsPageTest {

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
    void myBookingsShowsOnlySelectedUsersUpcomingBookingsSortedByDateAndTimeSlot() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        Room lectureHall = room("Lecture Hall A101");
        Room studyRoom = room("Study Room B202");
        Room staffMeetingRoom = room("Staff Meeting Room C301");
        LocalDate today = LocalDate.of(2026, 12, 15);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayAfterTomorrow = today.plusDays(2);
        bookingRepository.saveAll(List.of(
                new Booking(studyRoom, tomorrow, LocalTime.of(8, 0), alice),
                new Booking(lectureHall, tomorrow, LocalTime.of(10, 0), alice),
                new Booking(staffMeetingRoom, dayAfterTomorrow, LocalTime.of(12, 0), alice),
                new Booking(lectureHall, today, LocalTime.of(9, 0), alice),
                new Booking(studyRoom, today.minusDays(1), LocalTime.of(13, 0), alice),
                new Booking(staffMeetingRoom, tomorrow, LocalTime.of(13, 0), bob)));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", alice.getId());

        MvcResult result = mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("My Bookings")))
                .andExpect(content().string(containsString("Selected User")))
                .andExpect(content().string(containsString("Study Room B202")))
                .andExpect(content().string(containsString("2026-12-16")))
                .andExpect(content().string(containsString("08:00-09:00")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Staff Meeting Room C301")))
                .andExpect(content().string(containsString("2026-12-17")))
                .andExpect(content().string(containsString("12:00-13:00")))
                .andExpect(content().string(containsString("Cancel")))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        int firstUpcomingSlot = html.indexOf("08:00-09:00");
        int secondUpcomingSlot = html.indexOf("10:00-11:00");
        int nextDaySlot = html.indexOf("12:00-13:00");
        assertThat(firstUpcomingSlot).isLessThan(secondUpcomingSlot);
        assertThat(secondUpcomingSlot).isLessThan(nextDaySlot);
        assertThat(html).doesNotContain("2026-12-14", "09:00-10:00", "13:00-14:00");
    }

    @Test
    void myBookingsShowsEmptyStateWhenSelectedUserHasNoUpcomingBookings() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", alice.getId());

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You have no upcoming bookings.")));
    }

    @Test
    void switchingSelectedUserReloadsMyBookingsForThatUser() throws Exception {
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        bookingRepository.saveAll(List.of(
                new Booking(room("Study Room B202"), LocalDate.of(2026, 12, 16), LocalTime.of(8, 0), bob),
                new Booking(room("Lecture Hall A101"), LocalDate.of(2026, 12, 16), LocalTime.of(10, 0), alice)));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", alice.getId());

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lecture Hall A101")))
                .andExpect(content().string(not(containsString("Study Room B202"))));

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bob.getId().toString())
                        .header("Referer", "http://localhost/my-bookings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-bookings"));

        mockMvc.perform(get("/my-bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bob (STAFF)")))
                .andExpect(content().string(containsString("Study Room B202")))
                .andExpect(content().string(not(containsString("Lecture Hall A101"))));
    }

    private Room room(String name) {
        return roomRepository.findAll().stream()
                .filter(room -> room.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
