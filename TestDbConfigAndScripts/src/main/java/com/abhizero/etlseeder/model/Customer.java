package com.abhizero.etlseeder.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record Customer(
        UUID customerId,
        String fullName,
        String email,
        String country,
        LocalDateTime createdAt
) {
}
