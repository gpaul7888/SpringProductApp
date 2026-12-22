package com.company.project.auth.user;

import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Adapts {@link AppUser} to Spring Security so the standard password check can be reused at login. */
/**
 * FILE ROLE: Bridge between Spring Security and auth-service's UserRepository.
 * WHY IT EXISTS: Lets DaoAuthenticationProvider (configured in SecurityConfig)
 * verify login passwords using our PostgreSQL app_user table.
 *
 * DATA FLOW: AuthService.login() -> AuthenticationManager -> loadUserByUsername(email)
 * -> UserRepository.findByEmail() -> auth_db.app_user -> returns UserDetails with BCrypt hash.
 *
 * CRUD DATA FLOW (login lookup step):
 * - PREVIOUS FILE: auth/AuthService.java (via AuthenticationManager in SecurityConfig.java)
 * - NEXT FILE:     user/UserRepository.java -> auth_db.app_user
 * - RETURN FLOW:   UserDetails (hashed password) -> DaoAuthenticationProvider -> AuthService.java
 */
@Service
class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        // Normalise email to match the lower-cased values stored by AuthService.signup().
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                // Adapt AppUser into Spring Security's UserDetails carrying hash + role.
                .map(user -> User.withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .roles(user.getRole().name())
                        .build())
                // Trigger BadCredentialsException (same generic 401 message as wrong password).
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }
}
