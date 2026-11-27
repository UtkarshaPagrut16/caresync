package com.caresync;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Fails if any bean, configuration class or property binding is broken. */
@SpringBootTest
@ActiveProfiles("test")
class CareSyncApplicationTests {

    @Test
    void contextLoads() {
    }
}
