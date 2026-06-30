package com.abhizero.etlseeder;

import com.abhizero.etlseeder.commands.ResetCommand;
import com.abhizero.etlseeder.commands.SeedCommand;
import com.abhizero.etlseeder.commands.StatsCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
        name = "etl-seeder",
        mixinStandardHelpOptions = true,
        version = "etl-seeder 1.0.0",
        description = "CLI for seeding fake source/target warehouse data to test the ETL Validation Platform.",
        subcommands = {
                SeedCommand.class,
                ResetCommand.class,
                StatsCommand.class
        }
)
public class SeederCli implements Runnable {

    @Override
    public void run() {
        System.out.println("Use a subcommand: seed, reset, or stats. Run with --help for details.");
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new SeederCli()).execute(args);
        System.exit(exitCode);
    }
}
