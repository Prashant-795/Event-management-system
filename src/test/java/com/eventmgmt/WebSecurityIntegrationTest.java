package com.eventmgmt;

import com.eventmgmt.model.Role;
import com.eventmgmt.model.User;
import com.eventmgmt.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web-layer MockMvc tests verifying public routes, Spring Security RBAC guards,
 * self-signup admin escalation prevention, and Razorpay webhook status codes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository users;

    @Test
    void publicHomeAndAuthPagesRender() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    @Test
    void unauthenticatedDashboardRoutesRedirectToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/organizer/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/attendee/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "attendee@eventhub.com", roles = "ATTENDEE")
    void attendeeCanAccessAttendeeRoutesButNotAdminOrOrganizer() throws Exception {
        mockMvc.perform(get("/attendee/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/organizer/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "organizer@eventhub.com", roles = "ORGANIZER")
    void organizerCanAccessOrganizerRoutesButNotAdmin() throws Exception {
        mockMvc.perform(get("/organizer/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@eventhub.com", roles = "ADMIN")
    void adminCanAccessAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
    }

    @Test
    void selfRegistrationCannotEscalateToAdminRole() throws Exception {
        String email = "signup-" + System.nanoTime() + "@test.local";
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Test User")
                        .param("email", email)
                        .param("password", "secret123")
                        .param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User created = users.findByEmail(email).orElseThrow();
        assertEquals(Role.ATTENDEE, created.getRole());
    }

    @Test
    void webhookReturnsServiceUnavailableWhenSecretNotConfigured() throws Exception {
        mockMvc.perform(post("/webhooks/razorpay").content("{}"))
                .andExpect(status().isServiceUnavailable());
    }
}
