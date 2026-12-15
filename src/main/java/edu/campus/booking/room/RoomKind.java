package edu.campus.booking.room;

public enum RoomKind {
    STANDARD_ROOM("Standard Room"),
    RESTRICTED_ROOM("Restricted Room");

    private final String label;

    RoomKind(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}