package edu.campus.booking.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(UserSeeder.class)
class UserSeederTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSeeder userSeeder;

    @Test
    void seedsPredefinedUsersOnlyWhenDatabaseIsEmpty() {
        userSeeder.seedPredefinedUsers();

        assertThat(userRepository.findAll())
                .hasSize(3)
                .extracting(User::getName)
                .containsExactlyInAnyOrder("Alice", "Bob", "Carol");

        assertThat(userRepository.findAll())
                .extracting(user -> user.getRole().name())
                .containsExactlyInAnyOrder("STUDENT", "STAFF", "STUDENT");

        userSeeder.seedPredefinedUsers();

        assertThat(userRepository.findAll()).hasSize(3);
    }
}
