package com.caresync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the CareSync backend.
 *
 * UserDetailsServiceAutoConfiguration is excluded so Spring Boot does not create
 * a default in-memory user with a random password. CareSync users live in the
 * MySQL "users" table (added in Phase 3).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class CareSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(CareSyncApplication.class, args);
    }
}
