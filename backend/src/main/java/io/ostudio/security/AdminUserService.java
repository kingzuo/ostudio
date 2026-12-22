package io.ostudio.security;

import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {
    private static final List<String> ROLES = List.of("ADMIN", "MODELER", "REVIEWER", "VIEWER");
    private final OStudioUserRepository users;
    private final PasswordEncoder encoder;

    public AdminUserService(OStudioUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<AdminUserController.UserView> list() {
        return users.findAll().stream()
            .map(user -> new AdminUserController.UserView(user.getUsername(), user.getRole(), user.isEnabled()))
            .toList();
    }

    @Transactional
    public AdminUserController.UserView create(String username, String password, String requestedRole) {
        String normalizedUsername = username == null ? "" : username.trim();
        if (normalizedUsername.length() < 3 || normalizedUsername.length() > 80
            || !normalizedUsername.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("Username must be 3-80 characters using letters, digits, dot, underscore or hyphen");
        }
        String role = normalizeRole(requestedRole);
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("Password must contain 12-128 characters");
        }
        if (users.existsByUsername(normalizedUsername)) throw new IllegalArgumentException("Username already exists");
        var saved = users.save(new OStudioUserEntity(normalizedUsername, encoder.encode(password), role));
        return view(saved);
    }

    @Transactional
    public AdminUserController.UserView update(String username, String requestedRole, boolean enabled, String actor) {
        var user = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("User not found"));
        String role = normalizeRole(requestedRole);
        if (username.equals(actor) && (!enabled || !role.equals(user.getRole()))) {
            throw new IllegalArgumentException("You cannot change your own role or disable your own account");
        }
        if (user.isEnabled() && "ADMIN".equals(user.getRole())
            && (!enabled || !"ADMIN".equals(role))
            && users.countByRoleAndEnabledTrue("ADMIN") <= 1) {
            throw new IllegalArgumentException("At least one enabled administrator must remain");
        }
        user.updateAccess(role, enabled);
        return view(users.save(user));
    }

    @Transactional
    public AdminUserController.UserView resetPassword(String username, String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("Password must contain 12-128 characters");
        }
        var user = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.changePassword(encoder.encode(password));
        return view(users.save(user));
    }

    private String normalizeRole(String requestedRole) {
        String role = requestedRole == null ? "" : requestedRole.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(role)) throw new IllegalArgumentException("Unsupported role");
        return role;
    }

    private AdminUserController.UserView view(OStudioUserEntity user) {
        return new AdminUserController.UserView(user.getUsername(), user.getRole(), user.isEnabled());
    }
}
