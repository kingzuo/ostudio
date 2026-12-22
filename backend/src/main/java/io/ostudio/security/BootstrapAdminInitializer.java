package io.ostudio.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BootstrapAdminInitializer implements ApplicationRunner {
    private final OStudioUserRepository users;
    private final PasswordEncoder encoder;
    @Value("${ostudio.bootstrap-admin.username:}") private String username;
    @Value("${ostudio.bootstrap-admin.password:}") private String password;
    public BootstrapAdminInitializer(OStudioUserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }
    @Override public void run(ApplicationArguments args) {
        if (username == null || username.isBlank() || password == null || password.length() < 12) return;
        if (!users.existsByUsername(username)) users.save(new OStudioUserEntity(username, encoder.encode(password), "ADMIN"));
    }
}