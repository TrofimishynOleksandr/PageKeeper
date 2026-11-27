package com.bookreader.server.user;

import com.bookreader.server.common.ApiException;
import com.bookreader.server.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    /** Profile of the current user; the app calls it on start to check that the saved token still works. */
    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthUser authUser) {
        return users.findById(authUser.id())
                .map(UserDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
    }
}
