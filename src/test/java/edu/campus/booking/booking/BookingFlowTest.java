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
