package com.school.management.config;

import com.school.management.entity.Role;
import com.school.management.entity.User;
import com.school.management.enums.RoleName;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Runs once at startup. If you configured app.bootstrap.admin.* and that user
 * does not exist yet, it creates the first ADMIN account so you can log in.
 * Without it there would be no way to call the protected "create user" API.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final BootstrapAdminProperties adminProperties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!adminProperties.isConfigured()) {
            log.info("app.bootstrap.admin.* not set - skipping initial admin creation");
            return;
        }
        if (userRepository.existsByUsername(adminProperties.username())) {
            return;
        }
        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role missing - did Flyway run V8__seed_roles.sql?"));
        User admin = new User();
        admin.setUsername(adminProperties.username());
        admin.setEmail(adminProperties.email() != null ? adminProperties.email() : adminProperties.username() + "@school.local");
        admin.setPasswordHash(passwordEncoder.encode(adminProperties.password()));
        admin.setRoles(new HashSet<>(Set.of(adminRole)));
        userRepository.save(admin);
        log.info("Created initial admin user '{}'", admin.getUsername());
    }
}
