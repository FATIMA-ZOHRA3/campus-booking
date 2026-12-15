package edu.campus.booking.user;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;

@Controller
public class SelectedUserController {

    private final SelectedUserService selectedUserService;

    public SelectedUserController(SelectedUserService selectedUserService) {
        this.selectedUserService = selectedUserService;
    }

    @PostMapping("/selected-user")
    public String switchSelectedUser(@RequestParam("userId") Long userId,
                                     @RequestHeader(value = "Referer", required = false) String referer,
                                     HttpSession session) {
        selectedUserService.selectUser(userId, session);
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        return "redirect:/";
    }
}
