package com.company.project.auth.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.project.auth.auth.dto.AuthResponse;
import com.company.project.auth.config.SecurityConfig;
import com.company.project.auth.user.Role;
import com.company.project.auth.user.UserResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * FILE ROLE: Web-layer slice tests (@WebMvcTest) for AuthController.
 * WHY IT EXISTS: Verifies signup/login validation (including BCrypt 72-byte UTF-8 check),
 * 409 conflicts, and uniform 401 login failures without starting PostgreSQL.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UserResponse USER = new UserResponse(USER_ID, "ada@example.com", "Ada Lovelace", Role.USER, Instant.now());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private UserDetailsService userDetailsService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void signupReturns201WithToken() throws Exception {
        when(authService.signup(any())).thenReturn(new AuthResponse("jwt.token.here", "Bearer", 3600, USER));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Ada Lovelace", "email": "ada@example.com", "password": "password123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt.token.here"))
                .andExpect(jsonPath("$.user.email").value("ada@example.com"));
    }

    @Test
    void signupRejectsPasswordExceeding72Utf8Bytes() throws Exception {
        // 20 four-byte emojis = 40 UTF-16 chars (< 72) but 80 UTF-8 bytes (> 72).
        String multibytePassword = "\uD83D\uDE00".repeat(20);

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ada\",\"email\":\"ada@example.com\",\"password\":\"" + multibytePassword + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void signupReturns409WhenEmailAlreadyExists() throws Exception {
        when(authService.signup(any())).thenThrow(new EmailAlreadyRegisteredException("ada@example.com"));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Ada", "email": "ada@example.com", "password": "password123"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Email already registered"));
    }

    @Test
    void loginReturns401OnBadCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("bad password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ada@example.com", "password": "wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }
}
