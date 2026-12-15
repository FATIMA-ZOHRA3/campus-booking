package edu.campus.booking.user;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class SelectedUserModelAdvice {

    private final SelectedUserService selectedUserService;

    public SelectedUserModelAdvice(SelectedUserService selectedUserService) {
        this.selectedUserService = selectedUserService;
    }

    @ModelAttribute("selectedUser")
    public User selectedUser(HttpSession session) {
        return selectedUserService.getSelectedUser(session);
    }

    @ModelAttribute("allUsers")
    public List<User> allUsers() {
        return selectedUserService.allUsers();
    }
}
