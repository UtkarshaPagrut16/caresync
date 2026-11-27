package com.caresync.config;

import com.caresync.entity.Role;
import com.caresync.entity.User;
import com.caresync.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guarantees someone can log in on a fresh database without demo data:
 * if ADMIN_EMAIL and ADMIN_PASSWORD are set and there is no administrator yet,
 * one administrator account is created. Runs after the demo seeder.
 */
@Component
@Order(2)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(AppProperties appProperties, UserRepository userRepository,
                                PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap bootstrap = appProperties.bootstrap();
        if (bootstrap == null || isBlank(bootstrap.adminEmail()) || isBlank(bootstrap.adminPassword())) {
            return;
        }
        if (userRepository.countByRoleAndActiveTrue(Role.ADMIN) > 0) {
            return;
        }
        String email = bootstrap.adminEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("ADMIN_EMAIL {} already belongs to a non-admin account; no administrator was created.", email);
            return;
        }
        User admin = new User();
        admin.setFullName(isBlank(bootstrap.adminName()) ? "Clinic Administrator" : bootstrap.adminName().trim());
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(bootstrap.adminPassword()));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Created first administrator account {}", email);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
