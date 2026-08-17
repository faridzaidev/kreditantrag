package de.faridzaid.kreditantrag.security;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets the frontend check credentials and find out what the user may do. */
@RestController
public class MeController {

    public record MeResponse(String username, List<Role> roles) {
    }

    private final CurrentUserProvider currentUser;

    public MeController(CurrentUserProvider currentUser) {
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/me")
    public MeResponse me() {
        var user = currentUser.get();
        return new MeResponse(user.username(), user.roles().stream().sorted().toList());
    }
}
