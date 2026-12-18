package edu.campus.booking.room;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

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

import edu.campus.booking.user.User;
import edu.campus.booking.user.UserRepository;

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class RoomScheduleSlotLabelTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            // 2026-12-15 is a Tuesday in Africa/Casablanca; local time is 09:00.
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

    @Test
    void restrictedRoomShowsPastThenStaffOnlyForStudentWithNoBookButton() throws Exception {
        Room room = room("Staff Meeting Room C301");

        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Staff Meeting Room C301")))
                .andExpect(content().string(containsString("Restricted Room")))
                // past slot: Past wins, never Staff only, no Book button
                .andExpect(content().string(containsString("08:00-09:00")))
                .andExpect(content().string(containsString("09:00-10:00")))
                .andExpect(content().string(containsString("Past")))
                // non-past slots are Staff only for a Student on a Restricted Room
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Staff only")))
                // no Free slots and no Book button for Student on Restricted Room
                .andExpect(content().string(not(containsString(">Free<"))))
                .andExpect(content().string(not(containsString(">Book<"))));
    }

    @Test
    void restrictedRoomShowsPastThenFreeForStaffWithBookButtonOnlyOnFreeSlots() throws Exception {
        Room room = room("Staff Meeting Room C301");
        User bob = userRepository.findByName("Bob").orElseThrow();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", bob.getId());

        MvcResult result = mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Restricted Room")))
                .andExpect(content().string(containsString("08:00-09:00")))
                .andExpect(content().string(containsString("Past")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Free")))
                .andExpect(content().string(not(containsString("Staff only"))))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertEquals(8, countOccurrences(html, "<button type=\"submit\">Book</button>"),
                "Book button should appear only on the 8 non-past Free slots");
    }

    @Test
    void standardRoomShowsFreeWithBookButtonForStudentOnNonPastSlots() throws Exception {
        Room room = room("Lecture Hall A101");

        MvcResult result = mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lecture Hall A101")))
                .andExpect(content().string(containsString("Standard Room")))
                .andExpect(content().string(containsString("08:00-09:00")))
                .andExpect(content().string(containsString("Past")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Free")))
                .andExpect(content().string(not(containsString("Staff only"))))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertEquals(8, countOccurrences(html, "<button type=\"submit\">Book</button>"),
                "Book button should appear only on the 8 non-past Free slots for a Student on a Standard Room");
    }

    @Test
    void restrictedRoomPastSlotWinsOverStaffOnlyForStudentAndStaff() throws Exception {
        Room room = room("Staff Meeting Room C301");

        // Alice (Student, default)
        MvcResult aliceResult = mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andReturn();
        String aliceHtml = aliceResult.getResponse().getContentAsString();
        assertEquals(2, countOccurrences(aliceHtml, ">Past<"), "Alice should see exactly 2 past slots");
        assertEquals(8, countOccurrences(aliceHtml, ">Staff only<"), "Alice should see Staff only on 8 non-past slots");
        assertEquals(0, countOccurrences(aliceHtml, ">Free<"), "Alice should see no Free slots on Restricted Room");
        assertEquals(0, countOccurrences(aliceHtml, "<button type=\"submit\">Book</button>"), "Alice should see no Book button");

        // Bob (Staff)
        User bob = userRepository.findByName("Bob").orElseThrow();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("selectedUserId", bob.getId());
        MvcResult bobResult = mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String bobHtml = bobResult.getResponse().getContentAsString();
        assertEquals(2, countOccurrences(bobHtml, ">Past<"), "Bob should see exactly 2 past slots");
        assertEquals(0, countOccurrences(bobHtml, ">Staff only<"), "Bob should never see Staff only");
        assertEquals(8, countOccurrences(bobHtml, ">Free<"), "Bob should see Free on 8 non-past slots");
        assertEquals(8, countOccurrences(bobHtml, "<button type=\"submit\">Book</button>"), "Bob should see Book only on Free slots");
    }

    @Test
    void sundayHasNoBookButtonForBothUsersOnBothRoomKinds() throws Exception {
        Room standardRoom = room("Lecture Hall A101");
        Room restrictedRoom = room("Staff Meeting Room C301");
        User bob = userRepository.findByName("Bob").orElseThrow();
        MockHttpSession bobSession = new MockHttpSession();
        bobSession.setAttribute("selectedUserId", bob.getId());

        // Alice (Student, default) on Standard Room
        mockMvc.perform(get("/rooms/" + standardRoom.getId()).param("date", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString(">Book<"))));

        // Alice (Student, default) on Restricted Room
        mockMvc.perform(get("/rooms/" + restrictedRoom.getId()).param("date", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString(">Book<"))));

        // Bob (Staff) on Standard Room
        mockMvc.perform(get("/rooms/" + standardRoom.getId()).param("date", "2026-12-20").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString(">Book<"))));

        // Bob (Staff) on Restricted Room
        mockMvc.perform(get("/rooms/" + restrictedRoom.getId()).param("date", "2026-12-20").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString(">Book<"))));
    }

    private Room room(String name) {
        return roomRepository.findAll().stream().filter(r -> r.getName().equals(name)).findFirst().orElseThrow();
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
}
