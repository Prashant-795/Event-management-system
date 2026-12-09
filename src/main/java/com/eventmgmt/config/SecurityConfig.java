package com.eventmgmt.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration defining role-based URL authorization, BCrypt password
 * hashing, form login/logout lifecycle, and webhook CSRF exemption.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Configures BCrypt hashing for securely storing user passwords.
     *
     * @return BCrypt {@link PasswordEncoder} bean
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Defines HTTP security rules for public pages, role-restricted routes
     * (ADMIN, ORGANIZER, ATTENDEE), and signed Razorpay webhooks.
     *
     * @param http {@link HttpSecurity} builder
     * @return configured {@link SecurityFilterChain}
     * @throws Exception if security configuration fails
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // External Razorpay webhooks carry an HMAC header instead of a browser CSRF token.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/webhooks/razorpay"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/events/**", "/login", "/register", "/css/**", "/js/**", "/error", "/webhooks/razorpay").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/organizer/**").hasRole("ORGANIZER")
                .requestMatchers("/attendee/**").hasRole("ATTENDEE")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll());
        return http.build();
    }
}
