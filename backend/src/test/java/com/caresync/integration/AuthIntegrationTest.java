package com.caresync.integration;

import com.caresync.entity.Role;
import com.caresync.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    private String body(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    @Test
    void loginWithCorrectPasswordReturnsTokenThatWorks() throws Exception {
        User admin = createUser(Role.ADMIN, null, true);

        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", admin.getEmail(), "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(response).path("data").path("token").asText();
        assertThat(token).isNotBlank();

        mockMvc.perform(withToken(get("/api/auth/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(admin.getEmail()));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        User admin = createUser(Role.ADMIN, null, true);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", admin.getEmail(), "password", "Wrong@999"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void registeredAccountMustBeApprovedBeforeLogin() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("fullName", "New Receptionist", "email", "new.rec@test.local",
                                "password", "Welcome@123", "role", "RECEPTIONIST"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.active").value(false));

        User saved = userRepository.findByEmailIgnoreCase("new.rec@test.local").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("Welcome@123").startsWith("$2"); // BCrypt hash

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", "new.rec@test.local", "password", "Welcome@123"))))
                .andExpect(status().isForbidden());

        // admin approves the account
        String adminToken = adminToken();
        mockMvc.perform(json(put("/api/users/" + saved.getId()), adminToken,
                        Map.of("fullName", "New Receptionist", "role", "RECEPTIONIST", "active", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", "new.rec@test.local", "password", "Welcome@123"))))
                .andExpect(status().isOk());
    }

    @Test
    void adminRoleCannotBeSelfRegistered() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("fullName", "Hacker Person", "email", "x@test.local",
                                "password", "Welcome@123", "role", "ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationValidatesFields() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("fullName", "", "email", "not-an-email",
                                "password", "short", "role", "DOCTOR"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mockMvc.perform(withToken(get("/api/patients"), "not.a.valid.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid login token. Please log in again."));
    }

    @Test
    void deactivatedUserTokenStopsWorking() throws Exception {
        User receptionist = createUser(Role.RECEPTIONIST, null, true);
        String token = tokenFor(receptionist);
        receptionist.setActive(false);
        userRepository.saveAndFlush(receptionist);

        mockMvc.perform(withToken(get("/api/patients"), token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userManagementIsAdminOnly() throws Exception {
        mockMvc.perform(withToken(get("/api/users"), receptionistToken()))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/users"), adminToken()))
                .andExpect(status().isOk());
    }

    @Test
    void userCanChangeOwnPassword() throws Exception {
        User receptionist = createUser(Role.RECEPTIONIST, null, true);
        String token = tokenFor(receptionist);

        mockMvc.perform(json(put("/api/users/me/password"), token,
                        Map.of("currentPassword", "Wrong@111", "newPassword", "Brand@New1")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(json(put("/api/users/me/password"), token,
                        Map.of("currentPassword", PASSWORD, "newPassword", "Brand@New1")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", receptionist.getEmail(), "password", "Brand@New1"))))
                .andExpect(status().isOk());
    }
}
