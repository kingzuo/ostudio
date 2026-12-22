package io.ostudio.security;

import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final OStudioUserRepository repository;
    public DatabaseUserDetailsService(OStudioUserRepository repository) { this.repository = repository; }
    @Override public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var user = repository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return User.withUsername(user.getUsername()).password(user.getPasswordHash())
            .roles(user.getRole()).disabled(!user.isEnabled()).build();
    }
}