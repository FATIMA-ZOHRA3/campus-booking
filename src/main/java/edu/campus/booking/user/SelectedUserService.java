package edu.campus.booking.user;

import java.util.List;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

@Service
public class SelectedUserService {

    private static final String SELECTED_USER_ID = "selectedUserId";
    private static final String DEFAULT_USER_NAME = "Alice";

    private final UserRepository userRepository;

    public SelectedUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getSelectedUser(HttpSession session) {
        Object id = session.getAttribute(SELECTED_USER_ID);
        if (id instanceof Long userId) {
            return userRepository.findById(userId).orElseGet(() -> defaultUser(session));
        }
        return defaultUser(session);
    }

    public void selectUser(Long userId, HttpSession session) {
        User user = userRepository.findById(userId).orElseGet(() -> defaultUser(session));
        session.setAttribute(SELECTED_USER_ID, user.getId());
    }

    public List<User> allUsers() {
        return userRepository.findAll();
    }

    private User defaultUser(HttpSession session) {
        User user = userRepository.findByName(DEFAULT_USER_NAME)
                .orElseGet(() -> userRepository.findAll().stream().findFirst().orElseThrow());
        session.setAttribute(SELECTED_USER_ID, user.getId());
        return user;
    }
}
