package com.caresync.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Services read "today" and "now" from this Clock instead of calling LocalDate.now() directly.
 * In unit tests a fixed Clock is used, so date rules (e.g. "no past bookings") are testable.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
