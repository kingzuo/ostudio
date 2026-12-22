package io.ostudio.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    public record CreateUserRequest(
        @NotBlank @Size(max=80) @Pattern(regexp="[A-Za-z0-9._-]{3,80}") String username,
        @NotBlank @Size(min=12, max=128) String password,
        @NotBlank String role) {}
    public record UpdateUserRequest(@NotBlank String role, boolean enabled) {}
    public record ResetPasswordRequest(@NotBlank @Size(min=12, max=128) String password) {}
    public record UserView(String username, String role, boolean enabled) {}

    private final AdminUserService service;
    public AdminUserController(AdminUserService service) { this.service = service; }

    @GetMapping public List<UserView> list() { return service.list(); }
    @PostMapping public UserView create(@Valid @RequestBody CreateUserRequest request) {
        return service.create(request.username(), request.password(), request.role());
    }
    @PutMapping("/{username}") public UserView update(@PathVariable String username,
        @Valid @RequestBody UpdateUserRequest request, Authentication authentication) {
        return service.update(username, request.role(), request.enabled(), authentication.getName());
    }
    @PostMapping("/{username}/password") public UserView resetPassword(@PathVariable String username,
        @Valid @RequestBody ResetPasswordRequest request) {
        return service.resetPassword(username, request.password());
    }
}