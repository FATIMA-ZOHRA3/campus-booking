package edu.campus.booking.user;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class SelectedUserSwitcherTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homePageShowsSelectedUserSwitcherWithDefaultAlice() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Selected User")))
                .andExpect(content().string(containsString("Alice")))
                .andExpect(content().string(containsString("Bob")))
                .andExpect(content().string(containsString("Carol")))
                .andExpect(content().string(containsString("Switch")));
    }

    @Test
    void switchingSelectedUserReloadsCurrentPageAndPersistsInSession() throws Exception {
        MockHttpSession session = new MockHttpSession();

        MvcResult home = mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String body = home.getResponse().getContentAsString();
        String bobId = extractOptionValue(body, "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "http://localhost/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/"));

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bob (STAFF)")))
                .andExpect(content().string(containsString("selected")));

        // survives page change
        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bob (STAFF)")));
    }

    @Test
    void differentSessionsDoNotShareSelectedUser() throws Exception {
        MockHttpSession sessionA = new MockHttpSession();
        MockHttpSession sessionB = new MockHttpSession();

        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(sessionA)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user").session(sessionA).param("userId", bobId).header("Referer", "/"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bob (STAFF)")));

        mockMvc.perform(get("/").session(sessionB))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alice (STUDENT)")));
    }

    @Test
    void switchingSelectedUserWithExternalRefererRedirectsToHome() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "https://evil.example/x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void switchingSelectedUserWithSameHostRefererRedirectsToPathAndQuery() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "http://localhost/rooms/1?date=2026-12-16"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/1?date=2026-12-16"));
    }

    @Test
    void sameHostProtocolRelativeRefererRedirectsToRoot() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "http://localhost//evil.example/x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void sameHostTripleSlashRefererRedirectsToRoot() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "http://localhost///evil.example"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void javascriptRefererRedirectsToRoot() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "javascript:alert(1)"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void malformedRefererRedirectsToRoot() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String bobId = extractOptionValue(
                mockMvc.perform(get("/").session(session)).andReturn().getResponse().getContentAsString(), "Bob");

        mockMvc.perform(post("/selected-user")
                        .session(session)
                        .param("userId", bobId)
                        .header("Referer", "http://%"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    private String extractOptionValue(String html, String name) {
        String marker = ">" + name + " (";
        int nameIndex = html.indexOf(marker);
        if (nameIndex < 0) {
            throw new AssertionError("Could not find user option for " + name + " in html: " + html);
        }
        int optionStart = html.lastIndexOf("<option", nameIndex);
        String valueMarker = "value=\"";
        int valueStart = html.indexOf(valueMarker, optionStart) + valueMarker.length();
        int valueEnd = html.indexOf('"', valueStart);
        return html.substring(valueStart, valueEnd);
    }
}
