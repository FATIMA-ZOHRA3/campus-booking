package edu.campus.booking.booking;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.campus.booking.room.Room;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByRoomAndDate(Room room, LocalDate date);
}
