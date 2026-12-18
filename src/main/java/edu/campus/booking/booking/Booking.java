package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import edu.campus.booking.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_booking_room_date_time_slot",
        columnNames = {"room_id", "date", "time_slot_start"}))
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private Room room;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime timeSlotStart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private User owner;

    protected Booking() {
    }

    public Booking(Room room, LocalDate date, LocalTime timeSlotStart, User owner) {
        this.room = room;
        this.date = date;
        this.timeSlotStart = timeSlotStart;
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTimeSlotStart() {
        return timeSlotStart;
    }

    public User getOwner() {
        return owner;
    }
}
