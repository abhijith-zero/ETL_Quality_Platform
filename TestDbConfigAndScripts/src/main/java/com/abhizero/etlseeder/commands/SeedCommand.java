package com.abhizero.etlseeder.commands;

import com.abhizero.etlseeder.db.DataGenerator;
import com.abhizero.etlseeder.db.WarehouseConnections;
import com.abhizero.etlseeder.db.WarehouseRepository;
import com.abhizero.etlseeder.model.Customer;
import com.abhizero.etlseeder.model.Order;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

@Command(
        name = "seed",
        description = "Seed the source and target warehouses with fake data, either clean (positive test) or corrupt (negative test)."
)
public class SeedCommand implements Callable<Integer> {

    @Option(names = {"-m", "--mode"}, description = "clean = target identical to source. corrupt = target has seeded discrepancies. Default: ${DEFAULT-VALUE}", defaultValue = "corrupt")
    private Mode mode;

    @Option(names = {"-t", "--truncate"}, description = "Truncate orders/customers tables in both DBs before inserting.")
    private boolean truncate;

    @Option(names = {"--customers"}, description = "Number of customers to generate. Default: ${DEFAULT-VALUE}", defaultValue = "200")
    private int customerCount;

    @Option(names = {"--orders"}, description = "Number of orders to generate. Default: ${DEFAULT-VALUE}", defaultValue = "2000")
    private int orderCount;

    @Option(names = {"--seed"}, description = "Random seed for reproducible data. Default: ${DEFAULT-VALUE}", defaultValue = "42")
    private long randomSeed;

    public enum Mode { clean, corrupt }

    @Override
    public Integer call() throws Exception {
        System.out.println("Mode: " + mode);
        System.out.println("Generating fake data...");

        DataGenerator generator = new DataGenerator(randomSeed);
        List<Customer> customers = generator.generateCustomers(customerCount);
        List<UUID> customerIds = customers.stream().map(Customer::customerId).toList();
        List<Order> sourceOrders = generator.generateOrders(orderCount, customerIds);

        List<Order> targetOrders;
        if (mode == Mode.clean) {
            targetOrders = generator.cleanCopy(sourceOrders);
            System.out.printf("Generated %d customers, %d source orders, %d target orders (identical copy).%n",
                    customers.size(), sourceOrders.size(), targetOrders.size());
        } else {
            DataGenerator.CorruptionResult result = generator.corruptCopy(sourceOrders);
            targetOrders = result.orders();
            System.out.printf("Generated %d customers, %d source orders, %d target orders after corruption.%n",
                    customers.size(), sourceOrders.size(), targetOrders.size());
            System.out.println("Seeded discrepancies: " + result.log());
        }

        WarehouseRepository repo = new WarehouseRepository();

        System.out.println("\nConnecting to source-warehouse (localhost:5433)...");
        try (Connection sourceConn = WarehouseConnections.connectSource()) {
            sourceConn.setAutoCommit(false);
            if (truncate) {
                repo.truncateAll(sourceConn);
                System.out.println("Source tables truncated.");
            }
            repo.insertCustomers(sourceConn, customers);
            repo.insertOrders(sourceConn, sourceOrders);
            System.out.println("Source warehouse seeded.");
        }

        System.out.println("\nConnecting to target-warehouse (localhost:5434)...");
        try (Connection targetConn = WarehouseConnections.connectTarget()) {
            targetConn.setAutoCommit(false);
            if (truncate) {
                repo.truncateAll(targetConn);
                System.out.println("Target tables truncated.");
            }
            repo.insertCustomers(targetConn, customers); // customers copied identically
            repo.insertOrders(targetConn, targetOrders);
            System.out.println("Target warehouse seeded.");
        }

        if (mode == Mode.clean) {
            System.out.println("\nDone. Source and target match exactly — all validation rules should PASS.");
        } else {
            System.out.println("\nDone. Source = ground truth, target = post-ETL data with bugs to catch.");
        }

        return 0;
    }
}
