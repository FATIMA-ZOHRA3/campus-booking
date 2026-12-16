package edu.campus.booking.room;

import java.time.LocalTime;

public class TimeSlotView {

    private final LocalTime start;
    private final LocalTime end;
    private final String label;

    public TimeSlotView(LocalTime start, LocalTime end, String label) {
        this.start = start;
        this.end = end;
        this.label = label;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public String getLabel() {
        return label;
    }

    public String getDisplay() {
        return String.format("%02d:00-%02d:00", start.getHour(), end.getHour());
    }

    public boolean isBookable() {
        return "Free".equals(label);
    }
}
