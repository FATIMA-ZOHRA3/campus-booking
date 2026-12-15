package edu.campus.booking.user;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserSeeder implements ApplicationRunner {

    private final UserRepository userRepository;

    public UserSeeder(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedPredefinedUsers();
    }

    @Transactional
    public void seedPredefinedUsers() {
        if (userRepository.count() > 0) {
            return;
        }
        userRepository.saveAll(List.of(
                new User("Alice", Role.STUDENT),
                new User("Bob", Role.STAFF),
                new User("Carol", Role.STUDENT)
        ));
    }
}
