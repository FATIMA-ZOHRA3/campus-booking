package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import edu.campus.booking.room.Room;
import edu.campus.booking.user.User;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByRoomAndDate(Room room, LocalDate date);

    @Query("""
            select booking
            from Booking booking
            where booking.owner = :owner
              and (booking.date > :today
                   or (booking.date = :today and booking.timeSlotStart > :now))
            order by booking.date, booking.timeSlotStart
            """)
    List<Booking> findUpcomingBookingsByOwner(@Param("owner") User owner,
                                             @Param("today") LocalDate today,
                                             @Param("now") LocalTime now);

    @Query("""
            select count(booking)
            from Booking booking
            where booking.owner = :owner
              and (booking.date > :today
                   or (booking.date = :today and booking.timeSlotStart > :now))
            """)
    long countUpcomingBookingsByOwner(@Param("owner") User owner,
                                      @Param("today") LocalDate today,
                                      @Param("now") LocalTime now);
}
