package com.abhizero.etlseeder.db;

import com.abhizero.etlseeder.model.Customer;
import com.abhizero.etlseeder.model.Order;
import com.github.javafaker.Faker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates fake customers/orders and produces either an identical
 * ("clean") or deliberately broken ("corrupt") target-side copy.
 *
 * Mirrors the discrepancy rates from the original Python seeder so results
 * are comparable across both implementations:
 *   - 3% dropped rows
 *   - 2% null customer_id (broken FK)
 *   - 4% order_amount drift (currency/rounding bug)
 *   - 5% stale updated_at (timestamp not bumped on the actual touch)
 *   - 1% null status
 */
public class DataGenerator {

    private static final String[] STATUSES = {"completed", "pending", "refunded", "cancelled"};
    private static final double[] STATUS_WEIGHTS = {0.70, 0.15, 0.10, 0.05};

    private static final String[] CURRENCIES = {"USD", "EUR", "GBP"};
    private static final double[] CURRENCY_WEIGHTS = {0.70, 0.20, 0.10};

    private final Faker faker;
    private final Random random;
    private final LocalDate loadDate;

    public DataGenerator(long seed) {
        this.random = new Random(seed);
        this.faker = new Faker(random);
        this.loadDate = LocalDate.now();
    }

    public List<Customer> generateCustomers(int count) {
        List<Customer> customers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            customers.add(new Customer(
                    UUID.randomUUID(),
                    faker.name().fullName(),
                    faker.internet().emailAddress(),
                    faker.address().country(),
                    LocalDateTime.now().minusDays(random.nextInt(700) + 30)
            ));
        }
        return customers;
    }

    public List<Order> generateOrders(int count, List<UUID> customerIds) {
        List<Order> orders = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID customerId = customerIds.get(random.nextInt(customerIds.size()));
            BigDecimal amount = randomAmount(5, 2500);
            String currency = weightedChoice(CURRENCIES, CURRENCY_WEIGHTS);
            String status = weightedChoice(STATUSES, STATUS_WEIGHTS);
            LocalDateTime updatedAt = LocalDateTime.of(loadDate, LocalTime.MIDNIGHT)
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60));

            orders.add(new Order(
                    UUID.randomUUID(),
                    customerId,
                    amount,
                    currency,
                    status,
                    loadDate,
                    updatedAt
            ));
        }
        return orders;
    }

    /** Positive scenario: target gets an exact copy of source orders. */
    public List<Order> cleanCopy(List<Order> sourceOrders) {
        return new ArrayList<>(sourceOrders);
    }

    /** Negative scenario: target gets a deliberately corrupted copy. Returns
     * the corrupted list plus a count of how many of each issue was seeded. */
    public CorruptionResult corruptCopy(List<Order> sourceOrders) {
        List<Order> result = new ArrayList<>();
        int dropped = 0, nullFk = 0, amountDrift = 0, staleUpdatedAt = 0, nullStatus = 0;

        for (Order order : sourceOrders) {
            if (random.nextDouble() < 0.03) {
                dropped++;
                continue;
            }

            Order working = order;

            if (random.nextDouble() < 0.02) {
                working = working.withCustomerId(null);
                nullFk++;
            }

            if (random.nextDouble() < 0.04) {
                double factor = 0.85 + random.nextDouble() * 0.30; // 0.85x - 1.15x
                BigDecimal drifted = working.orderAmount()
                        .multiply(BigDecimal.valueOf(factor))
                        .setScale(2, RoundingMode.HALF_UP);
                working = working.withOrderAmount(drifted);
                amountDrift++;
            }

            if (random.nextDouble() < 0.05) {
                int daysBack = 2 + random.nextInt(9); // 2-10 days
                working = working.withUpdatedAt(working.updatedAt().minusDays(daysBack));
                staleUpdatedAt++;
            }

            if (random.nextDouble() < 0.01) {
                working = working.withStatus(null);
                nullStatus++;
            }

            result.add(working);
        }

        Map<String, Integer> log = Map.of(
                "dropped", dropped,
                "null_fk", nullFk,
                "amount_drift", amountDrift,
                "stale_updated_at", staleUpdatedAt,
                "null_status", nullStatus
        );
        return new CorruptionResult(result, log);
    }

    private BigDecimal randomAmount(double min, double max) {
        double value = min + ThreadLocalRandom.current().nextDouble() * (max - min);
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String weightedChoice(String[] options, double[] weights) {
        double r = random.nextDouble();
        double cumulative = 0.0;
        for (int i = 0; i < options.length; i++) {
            cumulative += weights[i];
            if (r <= cumulative) {
                return options[i];
            }
        }
        return options[options.length - 1];
    }

    public record CorruptionResult(List<Order> orders, Map<String, Integer> log) {
    }
}
