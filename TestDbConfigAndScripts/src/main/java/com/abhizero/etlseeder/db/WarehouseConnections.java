package com.abhizero.etlseeder.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Holds connection details for the two simulated warehouses and provides
 * simple connect helpers. Matches the docker-compose setup: source on
 * port 5433, target on port 5434.
 */
public final class WarehouseConnections {

    public static final String SOURCE_URL =
            "jdbc:postgresql://localhost:5433/source_warehouse";
    public static final String TARGET_URL =
            "jdbc:postgresql://localhost:5434/target_warehouse";

    public static final String USER = "etl_user";
    public static final String PASSWORD = "etl_pass";

    private WarehouseConnections() {
    }

    public static Connection connectSource() throws SQLException {
        return DriverManager.getConnection(SOURCE_URL, USER, PASSWORD);
    }

    public static Connection connectTarget() throws SQLException {
        return DriverManager.getConnection(TARGET_URL, USER, PASSWORD);
    }
}
