package br.com.api.socialgoose.modules.user.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private UUID uuid;
    private String username;
    private String email;
    private String fullName;
    private String avatarUrl;
    private String bio;
    private boolean active;
    private boolean verified;
    private boolean requirePasswordChange;
    private Set<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
