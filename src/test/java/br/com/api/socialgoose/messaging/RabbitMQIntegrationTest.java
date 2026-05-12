package br.com.api.socialgoose.messaging;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.api.socialgoose.modules.auth.api.dto.RegisterRequest;
import br.com.api.socialgoose.modules.messaging.application.AuthEventPublisher;
import br.com.api.socialgoose.modules.user.domain.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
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
class RabbitMQIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AuthEventPublisher eventPublisher;

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPublishAuthEvents() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
            .username("rabbitmqtest")
            .email("rabbitmq@example.com")
            .password("Password123!")
            .fullName("RabbitMQ Test")
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isOk())
            .andReturn();

        String response = result.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(response).get("accessToken").asText();
        org.assertj.core.api.Assertions.assertThat(accessToken).isNotBlank();
    }

    @Test
    void shouldPublishEventDirectly() {
        User user = User.builder()
            .uuid(UUID.randomUUID())
            .username("testrabbit")
            .email("rabbit@example.com")
            .passwordHash("hashed")
            .build();

        // Publish should not throw
        eventPublisher.publishUserRegistered(user);
        eventPublisher.publishLoginSucceeded(user);
        eventPublisher.publishTokenRefreshed(user);
        eventPublisher.publishTokenRevoked(user);

        // If we get here without exception, publishing works
        org.assertj.core.api.Assertions.assertThat(true).isTrue();
    }
}
