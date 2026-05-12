package br.com.api.socialgoose.modules.user.api;

import br.com.api.socialgoose.modules.user.api.dto.UpdateUserRequest;
import br.com.api.socialgoose.modules.user.api.dto.UserResponse;
import br.com.api.socialgoose.modules.user.application.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class UserMutationResolver {

    private final UserService userService;

    @MutationMapping
    public UserResponse updateUserProfile(@Argument UUID id, @Argument UpdateUserRequest input) {
        return userService.updateUser(id, input);
    }
}
