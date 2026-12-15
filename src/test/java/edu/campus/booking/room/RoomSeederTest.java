package edu.campus.booking.room;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(RoomSeeder.class)
class RoomSeederTest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private RoomSeeder roomSeeder;

    @Test
    void seedsPredefinedRoomsOnlyWhenDatabaseIsEmpty() {
        roomSeeder.seedPredefinedRooms();

        assertThat(roomRepository.findAll())
                .hasSize(3)
                .extracting(Room::getName)
                .containsExactlyInAnyOrder("Lecture Hall A101", "Study Room B202", "Staff Meeting Room C301");

        assertThat(roomRepository.findAll())
                .extracting(Room::getKind)
                .containsExactlyInAnyOrder(RoomKind.STANDARD_ROOM, RoomKind.STANDARD_ROOM, RoomKind.RESTRICTED_ROOM);

        roomSeeder.seedPredefinedRooms();

        assertThat(roomRepository.findAll()).hasSize(3);
    }
}