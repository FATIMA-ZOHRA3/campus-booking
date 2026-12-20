package edu.campus.booking.booking;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import edu.campus.booking.TimeConfig;
import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomKind;
import edu.campus.booking.room.RoomRepository;
import edu.campus.booking.user.Role;
import edu.campus.booking.user.SelectedUserService;
import edu.campus.booking.user.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingController {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final SelectedUserService selectedUserService;
    private final Clock clock;

    public BookingController(BookingRepository bookingRepository,
                             RoomRepository roomRepository,
                             SelectedUserService selectedUserService,
                             Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.selectedUserService = selectedUserService;
        this.clock = clock;
    }

    @GetMapping("/my-bookings")
    public String myBookings(HttpSession session, Model model) {
        User selectedUser = selectedUserService.getSelectedUser(session);
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        List<Booking> upcomingBookings = bookingRepository.findUpcomingBookingsByOwner(
                selectedUser, now.toLocalDate(), now.toLocalTime());
        model.addAttribute("upcomingBookings", upcomingBookings);
        return "booking/my-bookings";
    }

    @GetMapping("/bookings/{id}/cancel")
    public String confirmCancellation(@PathVariable Long id,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        Optional<Booking> booking = bookingRepository.findById(id);
        if (booking.isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "This booking no longer exists.");
            return "redirect:/my-bookings";
        }
        model.addAttribute("booking", booking.get());
        return "booking/cancel-confirmation";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        Optional<Booking> bookingResult = bookingRepository.findById(id);
        if (bookingResult.isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "This booking no longer exists.");
            return "redirect:/my-bookings";
        }
        Booking booking = bookingResult.get();
        User selectedUser = selectedUserService.getSelectedUser(session);
        if (!booking.getOwner().getId().equals(selectedUser.getId())) {
            redirectAttributes.addFlashAttribute("message", "You can only cancel your own bookings.");
            return "redirect:/my-bookings";
        }
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        if (!booking.getDate().atTime(booking.getTimeSlotStart()).isAfter(now)) {
            redirectAttributes.addFlashAttribute("message", "This booking can no longer be cancelled.");
            return "redirect:/my-bookings";
        }
        bookingRepository.delete(booking);
        redirectAttributes.addFlashAttribute("message", "Booking cancelled.");
        return "redirect:/my-bookings";
    }

    @PostMapping("/bookings")
    public String createBooking(@RequestParam Long roomId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                @RequestParam(name = "start")
                                @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime timeSlotStart,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        Optional<Room> roomResult = roomRepository.findById(roomId);
        if (roomResult.isEmpty()) {
            return "redirect:/";
        }
        Room room = roomResult.get();
        if (timeSlotStart.isBefore(LocalTime.of(8, 0))
                || !timeSlotStart.isBefore(LocalTime.of(18, 0))
                || timeSlotStart.getMinute() != 0
                || timeSlotStart.getSecond() != 0
                || timeSlotStart.getNano() != 0) {
            redirectAttributes.addFlashAttribute("message", "Invalid time slot.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        User selectedUser = selectedUserService.getSelectedUser(session);
        if (room.getKind() == RoomKind.RESTRICTED_ROOM && selectedUser.getRole() == Role.STUDENT) {
            redirectAttributes.addFlashAttribute("message", "This room can only be booked by staff.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            redirectAttributes.addFlashAttribute("message", "Rooms cannot be booked on Sunday.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        if (!date.atTime(timeSlotStart).isAfter(now)) {
            redirectAttributes.addFlashAttribute("message", "Past time slots cannot be booked.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        if (date.isAfter(now.toLocalDate().plusDays(14))) {
            redirectAttributes.addFlashAttribute("message", "Bookings can be made at most 14 days in advance.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        boolean alreadyBooked = bookingRepository.findByRoomAndDate(room, date).stream()
                .anyMatch(booking -> booking.getTimeSlotStart().equals(timeSlotStart));
        if (alreadyBooked) {
            redirectAttributes.addFlashAttribute("message", "This time slot is already booked.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        if (bookingRepository.countUpcomingBookingsByOwner(selectedUser, now.toLocalDate(), now.toLocalTime()) >= 3) {
            redirectAttributes.addFlashAttribute("message", "You already have 3 upcoming bookings.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        Booking booking = new Booking(room, date, timeSlotStart, selectedUser);
        try {
            bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute("message", "This time slot is already booked.");
            return "redirect:/rooms/" + roomId + "?date=" + date;
        }
        redirectAttributes.addFlashAttribute("message", "Booking confirmed.");
        return "redirect:/rooms/" + roomId + "?date=" + date;
    }
}
