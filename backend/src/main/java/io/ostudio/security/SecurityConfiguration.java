package io.ostudio.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health").permitAll()
                .requestMatchers("/api/auth/me").authenticated()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/ontologies/**").hasAnyRole("ADMIN", "MODELER", "REVIEWER", "VIEWER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/workflow/review").hasAnyRole("ADMIN", "REVIEWER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/workflow/submit").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/versions/*/restore").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/versions").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/dependencies").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.PUT, "/api/ontologies/*/dependencies/*").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.DELETE, "/api/ontologies/*/dependencies/*").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.PUT, "/api/ontologies/*/model").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/import").hasAnyRole("ADMIN", "MODELER")
                .requestMatchers(HttpMethod.POST, "/api/ontologies/*/validate").hasAnyRole("ADMIN", "MODELER", "REVIEWER")
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults()).build();
    }
}
