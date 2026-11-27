package com.caresync.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Type-safe access to the custom "app.*" settings in application.yml.
 * Values come from environment variables or backend/env.properties,
 * so no secret is ever hardcoded in source code.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Jwt jwt, Seed seed, Bootstrap bootstrap) {

    /** Frontend origins allowed to call the API from the browser. */
    public record Cors(List<String> allowedOrigins) {
    }

    /** JWT signing secret and token lifetime. */
    public record Jwt(String secret, long expirationMs) {
    }

    /** Demo data for development only. demoPassword is used for every demo account. */
    public record Seed(boolean enabled, String demoPassword) {
    }

    /** Optional first administrator, created only when the database has no admin yet. */
    public record Bootstrap(String adminEmail, String adminPassword, String adminName) {
    }
}
