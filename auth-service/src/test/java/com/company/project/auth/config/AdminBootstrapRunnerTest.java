package com.company.project.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.Role;
import com.company.project.auth.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * FILE ROLE: Unit tests for AdminBootstrapRunner idempotent ADMIN seeding.
 */
@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAdminAccountWhenMissing() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("strong-pass")).thenReturn("{bcrypt}hashed");

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                userRepository, passwordEncoder, " ADMIN@example.com ", "strong-pass", " Super Admin ");
        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(captor.getValue().getFullName()).isEqualTo("Super Admin");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("{bcrypt}hashed");
    }

    @Test
    void skipsCreationWhenAdminAlreadyExists() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                userRepository, passwordEncoder, "admin@example.com", "strong-pass", "Admin");
        runner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).saveAndFlush(any());
    }
}
