package edu.campus.booking.room;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class RoomSchedulePageTest {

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

    @Test
    void roomScheduleShowsRoomNameKindDatePickerAndTenSlots() throws Exception {
        Room room = room("Lecture Hall A101");

        mockMvc.perform(get("/rooms/" + room.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lecture Hall A101")))
                .andExpect(content().string(containsString("Standard Room")))
                .andExpect(content().string(containsString("Selected User")))
                .andExpect(content().string(containsString("type=\"date\"")))
                .andExpect(content().string(containsString("value=\"2026-12-15\"")))
                .andExpect(content().string(containsString("min=\"2026-12-15\"")))
                .andExpect(content().string(containsString("max=\"2026-12-29\"")))
                .andExpect(content().string(containsString("08:00-09:00")))
                .andExpect(content().string(containsString("09:00-10:00")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("11:00-12:00")))
                .andExpect(content().string(containsString("12:00-13:00")))
                .andExpect(content().string(containsString("13:00-14:00")))
                .andExpect(content().string(containsString("14:00-15:00")))
                .andExpect(content().string(containsString("15:00-16:00")))
                .andExpect(content().string(containsString("16:00-17:00")))
                .andExpect(content().string(containsString("17:00-18:00")));
    }

    @Test
    void pastAndFreeSlotsAreLabelledUsingInjectableClock() throws Exception {
        Room room = room("Lecture Hall A101");

        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("09:00-10:00")))
                .andExpect(content().string(containsString("Past")))
                .andExpect(content().string(containsString("10:00-11:00")))
                .andExpect(content().string(containsString("Free")))
                .andExpect(content().string(not(containsString("Booked by"))))
                .andExpect(content().string(not(containsString("Staff only"))));
    }

    @Test
    void sundayShowsMessageAndNoBookableSlots() throws Exception {
        Room room = room("Lecture Hall A101");
        // 2026-12-20 is a Sunday
        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rooms cannot be booked on Sunday.")))
                .andExpect(content().string(not(containsString(">Free<"))));
    }

    @Test
    void dateBoundariesAreEnforcedAndRefusedDateShowsTodaySchedule() throws Exception {
        Room room = room("Lecture Hall A101");

        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-29"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-29\"")))
                .andExpect(content().string(containsString("08:00-09:00")));

        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bookings can be made at most 14 days in advance.")))
                .andExpect(content().string(containsString("value=\"2026-12-15\"")));

        mockMvc.perform(get("/rooms/" + room.getId()).param("date", "2026-12-14"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Past time slots cannot be booked.")))
                .andExpect(content().string(containsString("value=\"2026-12-15\"")));
    }

    @Test
    void unknownRoomShowsRoomNotFoundPage() throws Exception {
        mockMvc.perform(get("/rooms/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Room not found")))
                .andExpect(content().string(containsString("Selected User")));
    }

    private Room room(String name) {
        return roomRepository.findAll().stream().filter(r -> r.getName().equals(name)).findFirst().orElseThrow();
    }
}
