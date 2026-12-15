package edu.campus.booking.room;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import edu.campus.booking.TimeConfig;

@Controller
public class RoomsController {

    private final RoomRepository roomRepository;
    private final Clock clock;

    public RoomsController(RoomRepository roomRepository, Clock clock) {
        this.roomRepository = roomRepository;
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
                               HttpServletResponse response) {
        return roomRepository.findById(id)
                .map(room -> showRoomSchedule(room, date, model))
                .orElseGet(() -> {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    return "rooms/not-found";
                });
    }

    private String showRoomSchedule(Room room, LocalDate date, Model model) {
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        LocalDate maxDate = today.plusDays(14);
        LocalDate selectedDate = (date == null) ? today : date;

        String message = null;
        if (selectedDate.isAfter(maxDate)) {
            message = "Bookings can be made at most 14 days in advance.";
            selectedDate = today;
        } else if (selectedDate.isBefore(today)) {
            message = "Past time slots cannot be booked.";
            selectedDate = today;
        }

        model.addAttribute("room", room);
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("today", today);
        model.addAttribute("maxDate", maxDate);
        model.addAttribute("sunday", selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY);
        model.addAttribute("message", message);
        model.addAttribute("timeSlots", timeSlotsFor(selectedDate, today));
        return "rooms/schedule";
    }

    private List<TimeSlotView> timeSlotsFor(LocalDate selectedDate, LocalDate today) {
        List<TimeSlotView> slots = new ArrayList<>();
        boolean sunday = selectedDate.getDayOfWeek() == DayOfWeek.SUNDAY;
        LocalTime nowTime = LocalTime.now(clock.withZone(TimeConfig.CAMPUS_ZONE));
        for (int hour = 8; hour < 18; hour++) {
            LocalTime start = LocalTime.of(hour, 0);
            LocalTime end = LocalTime.of(hour + 1, 0);
            String label;
            if (sunday) {
                label = "Unavailable";
            } else if (selectedDate.isBefore(today)) {
                label = "Past";
            } else if (selectedDate.isEqual(today) && !start.isAfter(nowTime)) {
                // At or before current time means past (09:00 is past at 09:00).
                label = "Past";
            } else {
                label = "Free";
            }
            slots.add(new TimeSlotView(start, end, label));
        }
        return slots;
    }
}
