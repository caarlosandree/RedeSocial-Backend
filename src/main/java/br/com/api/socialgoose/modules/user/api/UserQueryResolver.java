package br.com.api.socialgoose.modules.user.api;

import br.com.api.socialgoose.modules.user.api.dto.UserResponse;
import br.com.api.socialgoose.modules.user.application.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class UserQueryResolver {

    private final UserService userService;

    @QueryMapping
    public UserResponse userById(@Argument UUID id) {
        return userService.getUserById(id);
    }

    @QueryMapping
    public UserResponse userByEmail(@Argument String email) {
        return userService.getUserByEmail(email);
    }
}
