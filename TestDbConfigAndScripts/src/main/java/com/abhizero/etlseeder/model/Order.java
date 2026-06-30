package com.abhizero.etlseeder.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * customerId and status are nullable on purpose — corrupt mode produces
 * Order copies with these set to null to simulate broken-FK and
 * dropped-column ETL bugs.
 */
public record Order(
        UUID orderId,
        UUID customerId,
        BigDecimal orderAmount,
        String currency,
        String status,
        LocalDate loadDate,
        LocalDateTime updatedAt
) {

    public Order withCustomerId(UUID newCustomerId) {
        return new Order(orderId, newCustomerId, orderAmount, currency, status, loadDate, updatedAt);
    }

    public Order withOrderAmount(BigDecimal newAmount) {
        return new Order(orderId, customerId, newAmount, currency, status, loadDate, updatedAt);
    }

    public Order withStatus(String newStatus) {
        return new Order(orderId, customerId, orderAmount, currency, newStatus, loadDate, updatedAt);
    }

    public Order withUpdatedAt(LocalDateTime newUpdatedAt) {
        return new Order(orderId, customerId, orderAmount, currency, status, loadDate, newUpdatedAt);
    }
}
