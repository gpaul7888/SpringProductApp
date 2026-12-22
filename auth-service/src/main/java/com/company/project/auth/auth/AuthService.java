package com.company.project.auth.auth;

import com.company.project.auth.auth.dto.AuthResponse;
import com.company.project.auth.auth.dto.LoginRequest;
import com.company.project.auth.auth.dto.SignupRequest;
import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.Role;
import com.company.project.auth.user.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FILE ROLE: Core signup and login business logic and transaction boundary.
 * WHY IT EXISTS: Normalises input, enforces unique email + default USER role,
 * delegates password checks to Spring Security, and triggers JWT creation.
 *
 * DATA FLOW:
 * - Inbound: called by AuthController with validated SignupRequest / LoginRequest.
 * - DB path (signup): UserRepository.existsByEmail -> BCrypt encode ->
 *   UserRepository.saveAndFlush(AppUser) -> auth_db.app_user.
 * - DB path (login): AuthenticationManager -> user/AppUserDetailsService ->
 *   UserRepository.findByEmail -> BCrypt match -> UserRepository.findByEmail.
 * - Outbound: calls TokenService.issueFor(user) -> returns AuthResponse to AuthController.
 *
 * CONNECTIONS:
 * - Depends on UserRepository, PasswordEncoder & AuthenticationManager (SecurityConfig),
 *   and TokenService.
 * - Throws EmailAlreadyRegisteredException or BadCredentialsException, handled by
 *   common/GlobalExceptionHandler.java.
 * - Tested directly by src/test/.../auth/AuthServiceTest.java.
 *
 * CRUD DATA FLOW (auth step 7):
 * - PREVIOUS FILE: auth/AuthController.java (with dto/SignupRequest.java or dto/LoginRequest.java)
 * - NEXT FILE:     [signup] user/AppUser.java -> user/UserRepository.java (auth_db.app_user)
 *                  [login]  user/AppUserDetailsService.java -> user/UserRepository.java
 * - RETURN FLOW:   auth/TokenService.java -> dto/AuthResponse.java -> auth/AuthController.java
 * - ERROR FLOW:    EmailAlreadyRegisteredException / BadCredentialsException
 *                  -> common/GlobalExceptionHandler.java
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = normalise(request.email());
        // Fast check for common duplicate case before hashing the password (saves CPU).
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
        // Self-registered accounts always start as Role.USER (never trust a role from client).
        AppUser user = new AppUser(email, request.fullName().trim(), passwordEncoder.encode(request.password()), Role.USER);
        try {
            // saveAndFlush forces the INSERT now so unique-index violations are caught here, not at commit.
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Two concurrent signups with the same email: the unique index is the real guard.
            throw new EmailAlreadyRegisteredException(email);
        }
        log.info("Registered user {}", user.getId());
        return tokenService.issueFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalise(request.email());
        // Delegates to AppUserDetailsService + BCrypt comparison.
        // Throws BadCredentialsException on a wrong email or password (same message for both).
        authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokenService.issueFor(user);
    }

    private static String normalise(String email) {
        // Locale.ROOT prevents locale-specific casing bugs (e.g. Turkish dotted/dotless 'I').
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
