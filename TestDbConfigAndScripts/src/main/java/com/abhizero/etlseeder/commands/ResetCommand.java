package com.abhizero.etlseeder.commands;

import com.abhizero.etlseeder.db.WarehouseConnections;
import com.abhizero.etlseeder.db.WarehouseRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.sql.Connection;
import java.util.concurrent.Callable;

@Command(
        name = "reset",
        description = "Truncate both warehouses without reseeding. Use --seed-after to reseed in the same step."
)
public class ResetCommand implements Callable<Integer> {

    @Option(names = {"--source-only"}, description = "Only reset the source warehouse.")
    private boolean sourceOnly;

    @Option(names = {"--target-only"}, description = "Only reset the target warehouse.")
    private boolean targetOnly;

    @Override
    public Integer call() throws Exception {
        WarehouseRepository repo = new WarehouseRepository();

        if (!targetOnly) {
            System.out.println("Resetting source-warehouse (localhost:5433)...");
            try (Connection conn = WarehouseConnections.connectSource()) {
                conn.setAutoCommit(false);
                repo.truncateAll(conn);
            }
            System.out.println("Source warehouse reset.");
        }

        if (!sourceOnly) {
            System.out.println("Resetting target-warehouse (localhost:5434)...");
            try (Connection conn = WarehouseConnections.connectTarget()) {
                conn.setAutoCommit(false);
                repo.truncateAll(conn);
            }
            System.out.println("Target warehouse reset.");
        }

        System.out.println("\nDone. Both tables are now empty. Run 'seed' to repopulate.");
        return 0;
    }
}
