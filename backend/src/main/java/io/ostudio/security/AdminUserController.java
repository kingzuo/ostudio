package io.ostudio.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    public record CreateUserRequest(@NotBlank @Size(max=80) String username,
        @NotBlank @Size(min=12, max=128) String password, @NotBlank String role) {}
    private final OStudioUserRepository users;
    private final PasswordEncoder encoder;
    public AdminUserController(OStudioUserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }
    @GetMapping public List<Map<String, String>> list() {
        return users.findAll().stream().map(u -> Map.of("username", u.getUsername(), "role", u.getRole())).toList();
    }
    @PostMapping public Map<String, String> create(@Valid @RequestBody CreateUserRequest request) {
        String role = request.role().toUpperCase();
        if (!List.of("ADMIN", "MODELER", "REVIEWER", "VIEWER").contains(role))
            throw new IllegalArgumentException("Unsupported role");
        if (users.existsByUsername(request.username())) throw new IllegalArgumentException("Username already exists");
        var saved = users.save(new OStudioUserEntity(request.username().trim(),
            encoder.encode(request.password()), role));
        return Map.of("username", saved.getUsername(), "role", saved.getRole());
    }
}