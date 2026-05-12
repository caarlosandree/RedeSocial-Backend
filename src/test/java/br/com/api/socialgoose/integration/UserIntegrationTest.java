package br.com.api.socialgoose.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.api.socialgoose.modules.auth.api.dto.RegisterRequest;
import br.com.api.socialgoose.modules.auth.api.dto.TokenResponse;
import br.com.api.socialgoose.modules.user.api.dto.UpdateUserRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import br.com.api.socialgoose.BaseIntegrationTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@ActiveProfiles("test")
@Transactional
class UserIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
            .username("regularuser")
            .email("regular@example.com")
            .password("Password123!")
            .fullName("Regular User")
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isOk())
            .andReturn();

        String response = result.getResponse().getContentAsString();
        userToken = objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void shouldGetUserByEmail() throws Exception {
        mockMvc.perform(get("/api/v1/users/by-email")
                .param("email", "regular@example.com")
                .header("Authorization", "Bearer " + userToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("regular@example.com"));
    }

    @Test
    void shouldUpdateUser() throws Exception {
        // First get the user UUID by email
        MvcResult getResult = mockMvc.perform(get("/api/v1/users/by-email")
                .param("email", "regular@example.com")
                .header("Authorization", "Bearer " + userToken))
            .andExpect(status().isOk())
            .andReturn();

        String uuid = objectMapper.readTree(getResult.getResponse().getContentAsString()).get("uuid").asText();

        UpdateUserRequest request = UpdateUserRequest.builder()
            .fullName("Updated Name")
            .build();

        mockMvc.perform(patch("/api/v1/users/" + uuid)
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }
}
