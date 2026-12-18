package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.User;
import edu.campus.booking.user.UserRepository;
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
class BookingRaceTest {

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

    @Test
    void concurrentUsersBookingSameTimeSlotCreatesOneBookingAndReturnsConflictMessage() throws Exception {
        Room room = roomRepository.findAll().stream()
                .filter(candidate -> candidate.getName().equals("Lecture Hall A101"))
                .findFirst()
                .orElseThrow();
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        LocalDate date = LocalDate.of(2026, 12, 16);
        LocalTime timeSlotStart = LocalTime.of(10, 0);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<MvcResult> aliceRequest = submitBooking(executor, ready, start, room, date,
                    timeSlotStart, alice);
            Future<MvcResult> bobRequest = submitBooking(executor, ready, start, room, date,
                    timeSlotStart, bob);
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();

            List<MvcResult> results = List.of(
                    aliceRequest.get(20, TimeUnit.SECONDS),
                    bobRequest.get(20, TimeUnit.SECONDS));

            for (MvcResult result : results) {
                assertEquals(302, result.getResponse().getStatus());
                assertEquals("/rooms/" + room.getId() + "?date=" + date,
                        result.getResponse().getRedirectedUrl());
            }
            List<Object> messages = results.stream()
                    .map(result -> result.getFlashMap().get("message"))
                    .toList();
            assertEquals(1, messages.stream().filter("Booking confirmed."::equals).count());
            assertEquals(1, messages.stream()
                    .filter("This time slot is already booked."::equals)
                    .count());
            assertEquals(1, bookingRepository.findByRoomAndDate(room, date).size());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Future<MvcResult> submitBooking(ExecutorService executor,
                                            CountDownLatch ready,
                                            CountDownLatch start,
                                            Room room,
                                            LocalDate date,
                                            LocalTime timeSlotStart,
                                            User selectedUser) {
        return executor.submit(() -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent booking start timed out.");
            }
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("selectedUserId", selectedUser.getId());
            return mockMvc.perform(post("/bookings")
                            .param("roomId", room.getId().toString())
                            .param("date", date.toString())
                            .param("start", timeSlotStart.toString())
                            .session(session))
                    .andReturn();
        });
    }
}
