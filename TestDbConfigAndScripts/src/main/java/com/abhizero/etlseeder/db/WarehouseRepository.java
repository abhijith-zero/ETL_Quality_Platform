package com.abhizero.etlseeder.db;

import com.abhizero.etlseeder.model.Customer;
import com.abhizero.etlseeder.model.Order;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

/**
 * Handles all JDBC writes/reads against a warehouse connection. Batches
 * inserts for reasonable performance at a few thousand rows.
 */
public class WarehouseRepository {

    private static final int BATCH_SIZE = 500;

    public void insertCustomers(Connection conn, List<Customer> customers) throws SQLException {
        String sql = """
                INSERT INTO customers (customer_id, full_name, email, country, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int count = 0;
            for (Customer c : customers) {
                ps.setObject(1, c.customerId());
                ps.setString(2, c.fullName());
                ps.setString(3, c.email());
                ps.setString(4, c.country());
                ps.setTimestamp(5, Timestamp.valueOf(c.createdAt()));
                ps.addBatch();
                if (++count % BATCH_SIZE == 0) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
        }
        conn.commit();
    }

    public void insertOrders(Connection conn, List<Order> orders) throws SQLException {
        String sql = """
                INSERT INTO orders (order_id, customer_id, order_amount, currency, status, load_date, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int count = 0;
            for (Order o : orders) {
                ps.setObject(1, o.orderId());
                if (o.customerId() != null) {
                    ps.setObject(2, o.customerId());
                } else {
                    ps.setNull(2, java.sql.Types.OTHER);
                }
                ps.setBigDecimal(3, o.orderAmount());
                ps.setString(4, o.currency());
                ps.setString(5, o.status());
                ps.setObject(6, o.loadDate());
                ps.setTimestamp(7, Timestamp.valueOf(o.updatedAt()));
                ps.addBatch();
                if (++count % BATCH_SIZE == 0) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
        }
        conn.commit();
    }

    public void truncateAll(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE orders, customers CASCADE");
        }
        conn.commit();
    }

    public long countOrders(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT count(*) FROM orders")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    public long countCustomers(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT count(*) FROM customers")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    public long countNullCustomerIdOrders(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT count(*) FROM orders WHERE customer_id IS NULL")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    public long countNullStatusOrders(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT count(*) FROM orders WHERE status IS NULL")) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
