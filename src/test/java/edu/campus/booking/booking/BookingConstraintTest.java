package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.User;
import edu.campus.booking.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class BookingConstraintTest {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void databaseRejectsDuplicateBookingForSameRoomDateAndTimeSlot() {
        Room room = roomRepository.findAll().stream()
                .filter(candidate -> candidate.getName().equals("Lecture Hall A101"))
                .findFirst()
                .orElseThrow();
        User alice = userRepository.findByName("Alice").orElseThrow();
        User bob = userRepository.findByName("Bob").orElseThrow();
        LocalDate date = LocalDate.of(2035, 2, 5);
        LocalTime timeSlotStart = LocalTime.of(14, 0);

        bookingRepository.saveAndFlush(new Booking(room, date, timeSlotStart, alice));

        assertThrows(DataIntegrityViolationException.class,
                () -> bookingRepository.saveAndFlush(new Booking(room, date, timeSlotStart, bob)));
    }
}
