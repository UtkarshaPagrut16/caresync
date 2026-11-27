package com.caresync.service;

import com.caresync.dto.HealthStatusResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Checks whether the backend can open a real connection to the database.
 * Used by the frontend's "System Status" screen and handy during the demo
 * to prove the MySQL connection is live.
 */
@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);
    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public HealthStatusResponse checkHealth() {
        String databaseStatus;
        String databaseProduct = null;

        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(VALIDATION_TIMEOUT_SECONDS)) {
                DatabaseMetaData metaData = connection.getMetaData();
                databaseStatus = "UP";
                databaseProduct = metaData.getDatabaseProductName() + " " + metaData.getDatabaseProductVersion();
            } else {
                databaseStatus = "DOWN";
            }
        } catch (SQLException ex) {
            log.warn("Database health check failed: {}", ex.getMessage());
            databaseStatus = "DOWN";
        }

        return new HealthStatusResponse("CareSync", "UP", databaseStatus, databaseProduct, LocalDateTime.now());
    }
}
