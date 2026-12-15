package edu.campus.booking.room;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RoomSeeder implements ApplicationRunner {

    private final RoomRepository roomRepository;

    public RoomSeeder(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedPredefinedRooms();
    }

    @Transactional
    public void seedPredefinedRooms() {
        if (roomRepository.count() > 0) {
            return;
        }
        roomRepository.saveAll(List.of(
                new Room("Lecture Hall A101", RoomKind.STANDARD_ROOM),
                new Room("Study Room B202", RoomKind.STANDARD_ROOM),
                new Room("Staff Meeting Room C301", RoomKind.RESTRICTED_ROOM)
        ));
    }
}