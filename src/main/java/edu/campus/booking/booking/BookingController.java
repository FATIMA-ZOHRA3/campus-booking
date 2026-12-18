package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.SelectedUserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingController {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final SelectedUserService selectedUserService;

    public BookingController(BookingRepository bookingRepository,
                             RoomRepository roomRepository,
                             SelectedUserService selectedUserService) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.selectedUserService = selectedUserService;
    }

    @PostMapping("/bookings")
    public String createBooking(@RequestParam Long roomId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                @RequestParam(name = "start")
                                @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime timeSlotStart,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room not found: " + roomId));
        Booking booking = new Booking(room, date, timeSlotStart, selectedUserService.getSelectedUser(session));
        bookingRepository.save(booking);
        redirectAttributes.addFlashAttribute("message", "Booking confirmed.");
        return "redirect:/rooms/" + roomId + "?date=" + date;
    }
}
