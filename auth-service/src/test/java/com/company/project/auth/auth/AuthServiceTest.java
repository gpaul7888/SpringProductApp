package com.company.project.auth.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.project.auth.auth.dto.SignupRequest;
import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * FILE ROLE: Unit tests for AuthService signup rules (no database or Spring context).
 * WHY IT EXISTS: Verifies case-insensitive duplicate rejection, email/name trimming,
 * password hashing, and token issuing quickly with Mockito mocks.
 *
 * CONNECTIONS: Tests main class auth/AuthService.java with mocked UserRepository,
 * PasswordEncoder, AuthenticationManager, and TokenService.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void signupRejectsAnAlreadyRegisteredEmailIgnoringCase() {
        // Stub repository to report that normalised email already exists.
        when(userRepository.existsByEmail("ada@example.com")).thenReturn(true);

        // Verify mixed-case/padded email throws EmailAlreadyRegisteredException.
        assertThatThrownBy(() -> authService.signup(new SignupRequest("Ada", "  ADA@example.com ", "password123")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        // Ensure no INSERT is attempted after duplicate detection.
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void signupStoresNormalisedEmailAndHashedPassword() {
        // Stub unique email check, password hashing, and echo-back save.
        when(userRepository.existsByEmail("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("{bcrypt}hash");
        when(userRepository.saveAndFlush(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Call signup with extra whitespace and uppercase letters.
        authService.signup(new SignupRequest(" Ada Lovelace ", "Ada@Example.com", "password123"));

        // Capture the AppUser entity handed to the repository for inspection.
        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).saveAndFlush(saved.capture());
        // Confirm email normalisation, name trimming, password hashing, and token minting.
        assertThat(saved.getValue().getEmail()).isEqualTo("ada@example.com");
        assertThat(saved.getValue().getFullName()).isEqualTo("Ada Lovelace");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("{bcrypt}hash");
        verify(tokenService).issueFor(saved.getValue());
    }
}
