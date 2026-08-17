package de.faridzaid.kreditantrag.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** HTTP Basic with three fixed users, for local runs and the frontend. */
@Configuration
@Profile("demo")
public class DemoSecurityConfig {

    // BCrypt hash of the demo password "demo", so no plain-text password is stored.
    private static final String DEMO_PASSWORD_HASH = "$2a$10$wqaPWQMxROIrt9khKEuXOuwFFYhVE48z4UUZHVCeOWFVdb75e7pTC";

    @Bean
    SecurityFilterChain demoSecurityFilterChain(HttpSecurity http, SecurityRules rules) throws Exception {
        rules.applyTo(http, "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                .httpBasic(basic -> basic.authenticationEntryPoint(rules.authenticationEntryPoint()));
        return http.build();
    }

    @Bean
    UserDetailsService demoUsers() {
        return new InMemoryUserDetailsManager(
                User.withUsername("clerk").password(DEMO_PASSWORD_HASH).roles("CLERK").build(),
                User.withUsername("approver").password(DEMO_PASSWORD_HASH).roles("APPROVER").build(),
                User.withUsername("manager").password(DEMO_PASSWORD_HASH).roles("CLERK", "APPROVER").build());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
