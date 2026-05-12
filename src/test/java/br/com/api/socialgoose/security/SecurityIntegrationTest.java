package br.com.api.socialgoose.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.api.socialgoose.modules.auth.api.dto.LoginRequest;
import br.com.api.socialgoose.modules.auth.api.dto.RegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import br.com.api.socialgoose.BaseIntegrationTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void registerUser() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
            .username("securityuser")
            .email("security@example.com")
            .password("Password123!")
            .fullName("Security User")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isOk());
    }

    @Test
    void shouldProtectEndpointsWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/users/by-email").param("email", "test@test.com"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer invalid-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRateLimitLogin() throws Exception {
        LoginRequest loginRequest = LoginRequest.builder()
            .email("security@example.com")
            .password("WrongPassword123!")
            .build();

        // Attempt multiple failed logins
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(loginRequest)));
        }

        // After many failures, account should be locked
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isLocked());
    }

    @Test
    void shouldValidatePasswordComplexity() throws Exception {
        RegisterRequest weakPassword = RegisterRequest.builder()
            .username("weakuser")
            .email("weak@example.com")
            .password("12345678")
            .fullName("Weak User")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(weakPassword)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldValidateInputLengths() throws Exception {
        RegisterRequest invalid = RegisterRequest.builder()
            .username("ab")
            .email("invalid-email")
            .password("short")
            .fullName("")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldNotLeakStacktraceInError() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }
}
