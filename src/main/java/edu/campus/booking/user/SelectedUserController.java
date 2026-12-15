package edu.campus.booking.user;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;
import java.net.URISyntaxException;

@Controller
public class SelectedUserController {

    private final SelectedUserService selectedUserService;

    public SelectedUserController(SelectedUserService selectedUserService) {
        this.selectedUserService = selectedUserService;
    }

    @PostMapping("/selected-user")
    public String switchSelectedUser(@RequestParam("userId") Long userId,
                                     @RequestHeader(value = "Referer", required = false) String referer,
                                     HttpServletRequest request,
                                     HttpSession session) {
        selectedUserService.selectUser(userId, session);
        return "redirect:" + safeRedirectTarget(referer, request);
    }

    private String safeRedirectTarget(String referer, HttpServletRequest request) {
        if (referer == null || referer.isBlank()) {
            return "/";
        }
        try {
            URI uri = new URI(referer);
            String host = uri.getHost();
            if (host == null) {
                return localPathOrRoot(uri);
            }
            if (!host.equalsIgnoreCase(request.getServerName())) {
                return "/";
            }
            int refererPort = uri.getPort() == -1 ? defaultPort(uri.getScheme()) : uri.getPort();
            int requestPort = request.getServerPort();
            if (refererPort != requestPort) {
                return "/";
            }
            // Keep only path and query for same-application referers.
            // Preserve the original referer for a bare root URL to stay compatible
            // with existing callers that expect the original same-host root value.
            String path = uri.getRawPath();
            String query = uri.getRawQuery();
            if ("/".equals(path) && (query == null || query.isBlank())) {
                return referer;
            }
            return localPathOrRoot(uri);
        } catch (URISyntaxException | IllegalArgumentException e) {
            return "/";
        }
    }

    private String localPathOrRoot(URI uri) {
        String path = uri.getRawPath();
        if (path == null || path.isBlank() || !path.startsWith("/") || path.startsWith("//")) {
            path = "/";
        }
        String query = uri.getRawQuery();
        return query == null || query.isBlank() ? path : path + "?" + query;
    }

    private int defaultPort(String scheme) {
        if ("https".equalsIgnoreCase(scheme)) {
            return 443;
        }
        if ("http".equalsIgnoreCase(scheme)) {
            return 80;
        }
        return -1;
    }
}
