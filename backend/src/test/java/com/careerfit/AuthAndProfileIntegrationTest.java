package com.careerfit;

import com.careerfit.dto.auth.LoginRequest;
import com.careerfit.dto.auth.RegisterRequest;
import com.careerfit.dto.user.ChangePasswordRequest;
import com.careerfit.dto.user.UpdateProfileRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthAndProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registersLogsInUpdatesProfileAndChangesPassword() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
            "Priya Nair",
            "priya@example.com",
            "Password123!",
            "Backend Developer"
        );

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value("priya@example.com"))
            .andExpect(jsonPath("$.user.role").value("USER"))
            .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("accessToken").asText();

        // Duplicate registration must fail with 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isConflict());

        // Unauthenticated profile request must fail with 401
        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized());

        // Authenticated profile update
        UpdateProfileRequest updateRequest = new UpdateProfileRequest(
            "Priya Nair",
            "Java & Spring Boot Engineer",
            "Senior Backend Engineer",
            4,
            "Pune, India",
            "+91-9876543210"
        );

        mockMvc.perform(put("/api/users/me")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.headline").value("Java & Spring Boot Engineer"))
            .andExpect(jsonPath("$.yearsOfExperience").value(4));

        // Change password and log in with new password
        ChangePasswordRequest pwdRequest = new ChangePasswordRequest("Password123!", "NewPass456!");
        mockMvc.perform(put("/api/users/me/password")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pwdRequest)))
            .andExpect(status().isNoContent());

        LoginRequest loginRequest = new LoginRequest("priya@example.com", "NewPass456!");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
