package edu.campus.booking.room;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import edu.campus.booking.TimeConfig;
import edu.campus.booking.booking.Booking;
import edu.campus.booking.booking.BookingRepository;
import edu.campus.booking.user.Role;
import edu.campus.booking.user.SelectedUserService;
import edu.campus.booking.user.User;

@Controller
public class RoomsController {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final SelectedUserService selectedUserService;
    private final Clock clock;

    public RoomsController(RoomRepository roomRepository, BookingRepository bookingRepository,
                           SelectedUserService selectedUserService, Clock clock) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.selectedUserService = selectedUserService;
        this.clock = clock;
    }

    @GetMapping("/")
    public String rooms(Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        return "rooms/list";
    }

    @GetMapping("/rooms/{id}")
    public String roomSchedule(@PathVariable Long id,
                               @RequestParam(name = "date", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               Model model,
                               HttpServletResponse response,
                               HttpSession session) {
        return roomRepository.findById(id)
                .map(room -> showRoomSchedule(room, date, model, session))
                .orElseGet(() -> {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    return "rooms/not-found";
                });
    }

    private String showRoomSchedule(Room room, LocalDate date, Model model, HttpSession session) {
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        LocalDate maxDate = today.plusDays(14);
        LocalDate selectedDate = (date == null) ? today : date;
        boolean hasFlashMessage = model.containsAttribute("message");

        String message = null;
        if (selectedDate.isAfter(maxDate)) {
            message = "Bookings can be made at most 14 days in advance.";
            if (!hasFlashMessage) {
                selectedDate = today;
            }
        } else if (selectedDate.isBefore(today)) {
            message = "Past time slots cannot be booked.";
            if (!hasFlashMessage) {
                selectedDate = today;
            }
        }

        User selectedUser = selectedUserService.getSelectedUser(session);
        model.addAttribute("room", room);
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("today", today);
        model.addAttribute("maxDate", maxDate);
        model.addAttribute("sunday", selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY);
        if (message != null || !model.containsAttribute("message")) {
            model.addAttribute("message", message);
        }
        model.addAttribute("timeSlots", timeSlotsFor(room, selectedDate, today, selectedUser));
        return "rooms/schedule";
    }

    private List<TimeSlotView> timeSlotsFor(Room room, LocalDate selectedDate, LocalDate today, User selectedUser) {
        List<TimeSlotView> slots = new ArrayList<>();
        boolean sunday = selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY;
        LocalTime nowTime = LocalTime.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        Map<LocalTime, Booking> bookingsByStart = new HashMap<>();
        for (Booking booking : bookingRepository.findByRoomAndDate(room, selectedDate)) {
            bookingsByStart.putIfAbsent(booking.getTimeSlotStart(), booking);
        }
        for (int hour = 8; hour < 18; hour++) {
            LocalTime start = LocalTime.of(hour, 0);
            LocalTime end = LocalTime.of(hour + 1, 0);
            slots.add(new TimeSlotView(start, end,
                    labelFor(room, selectedDate, today, nowTime, sunday, start, selectedUser, bookingsByStart.get(start))));
        }
        return slots;
    }

    private String labelFor(Room room, LocalDate selectedDate, LocalDate today, LocalTime nowTime,
                            boolean sunday, LocalTime start, User selectedUser, Booking booking) {
        if (sunday) {
            return "Unavailable";
        }
        if (selectedDate.isBefore(today) || (selectedDate.isEqual(today) && !start.isAfter(nowTime))) {
            // At or before current time means past (09:00 is past at 09:00).
            return "Past";
        }
        if (booking != null) {
            return booking.getOwner().getId().equals(selectedUser.getId())
                    ? "Booked by you"
                    : "Booked by " + booking.getOwner().getName();
        }
        if (room.getKind() == RoomKind.RESTRICTED_ROOM && selectedUser.getRole() == Role.STUDENT) {
            return "Staff only";
        }
        return "Free";
    }
}
