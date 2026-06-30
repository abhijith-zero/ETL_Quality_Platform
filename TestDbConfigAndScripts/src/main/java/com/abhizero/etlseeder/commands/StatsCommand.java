package com.abhizero.etlseeder.commands;

import com.abhizero.etlseeder.db.WarehouseConnections;
import com.abhizero.etlseeder.db.WarehouseRepository;
import picocli.CommandLine.Command;

import java.sql.Connection;
import java.util.concurrent.Callable;

@Command(
        name = "stats",
        description = "Print row counts and known discrepancy indicators for both warehouses."
)
public class StatsCommand implements Callable<Integer> {

    @Override
    public Integer call() throws Exception {
        WarehouseRepository repo = new WarehouseRepository();

        long sourceCustomers, sourceOrders;
        try (Connection conn = WarehouseConnections.connectSource()) {
            sourceCustomers = repo.countCustomers(conn);
            sourceOrders = repo.countOrders(conn);
        }

        long targetCustomers, targetOrders, targetNullFk, targetNullStatus;
        try (Connection conn = WarehouseConnections.connectTarget()) {
            targetCustomers = repo.countCustomers(conn);
            targetOrders = repo.countOrders(conn);
            targetNullFk = repo.countNullCustomerIdOrders(conn);
            targetNullStatus = repo.countNullStatusOrders(conn);
        }

        System.out.println("Source warehouse:");
        System.out.printf("  customers: %d%n", sourceCustomers);
        System.out.printf("  orders:    %d%n", sourceOrders);

        System.out.println("\nTarget warehouse:");
        System.out.printf("  customers: %d%n", targetCustomers);
        System.out.printf("  orders:    %d%n", targetOrders);
        System.out.printf("  orders with null customer_id: %d%n", targetNullFk);
        System.out.printf("  orders with null status:      %d%n", targetNullStatus);

        System.out.println("\nRow count delta (source - target): " + (sourceOrders - targetOrders));
        if (sourceOrders == targetOrders && targetNullFk == 0 && targetNullStatus == 0) {
            System.out.println("Looks like a CLEAN scenario (no missing rows or nulls detected).");
        } else {
            System.out.println("Looks like a CORRUPT scenario (discrepancies present).");
        }

        return 0;
    }
}
