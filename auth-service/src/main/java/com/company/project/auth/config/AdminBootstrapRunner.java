package com.company.project.auth.config;

import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.Role;
import com.company.project.auth.user.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * FILE ROLE: Optional startup runner that seeds an ADMIN account when configured via env vars.
 * WHY IT EXISTS: Closes the missing ADMIN provisioning path without exposing an insecure
 * role field on public /api/auth/signup and without hardcoding any admin password.
 *
 * ACTIVATION: Runs only when both ADMIN_EMAIL (`app.bootstrap-admin.email`) and
 * ADMIN_PASSWORD (`app.bootstrap-admin.password`) are non-blank.
 *
 * CRUD DATA FLOW:
 * - PREVIOUS FILE: application.yml / env vars (ADMIN_EMAIL, ADMIN_PASSWORD, ADMIN_NAME)
 * - NEXT FILE:     user/UserRepository.java -> auth_db.app_user (idempotent INSERT)
 */
@Component
@ConditionalOnExpression("!'${app.bootstrap-admin.email:}'.isBlank() && !'${app.bootstrap-admin.password:}'.isBlank()")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminBootstrapRunner(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.bootstrap-admin.email}") String email,
                                @Value("${app.bootstrap-admin.password}") String password,
                                @Value("${app.bootstrap-admin.full-name:Administrator}") String fullName) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
        this.fullName = fullName.trim();
    }

    // Creates the configured ADMIN account once; skips cleanly if the email already exists.
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        AppUser admin = new AppUser(email, fullName, passwordEncoder.encode(password), Role.ADMIN);
        userRepository.saveAndFlush(admin);
        log.info("Bootstrapped ADMIN user {}", admin.getId());
    }
}
