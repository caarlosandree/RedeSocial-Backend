package br.com.api.socialgoose.modules.auth.api.dto;

import java.util.Set;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MeResponse {

    private UUID uuid;
    private String username;
    private String email;
    private String fullName;
    private boolean active;
    private boolean verified;
    private Set<String> roles;
    private Set<String> permissions;
}
