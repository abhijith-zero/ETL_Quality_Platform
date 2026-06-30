# etl-seeder (Java CLI)

Java/picocli/JDBC equivalent of the Python Faker seeder — seeds the same
source/target warehouse setup from `docker-compose.yml`, with subcommands
for seeding (clean or corrupt), resetting, and checking stats.

**Note**: this was written and reviewed in a sandboxed environment without
access to Maven Central, so it has not been compiled end-to-end against the
real picocli / JavaFaker / Postgres JDBC jars. The dependency-free model
classes (`Customer`, `Order`) were verified to compile standalone. Run
`mvn package` on your machine first — if anything doesn't compile, it's
most likely a minor API signature mismatch in `DataGenerator.java` (JavaFaker
calls) or the picocli annotations, both of which are simple to fix.

## Build

```
mvn package
```

Produces a runnable fat jar at `target/etl-seeder.jar` (via the shade
plugin — all dependencies bundled in).

## Prerequisites

The two Postgres containers from the `docker-compose.yml` setup must be
running first (source on `localhost:5433`, target on `localhost:5434`,
both with schema already applied via the init SQL scripts).

## Usage

```
java -jar target/etl-seeder.jar seed --mode clean
java -jar target/etl-seeder.jar seed --mode corrupt --truncate
java -jar target/etl-seeder.jar reset
java -jar target/etl-seeder.jar stats
```

### seed

| Flag | Default | Description |
|---|---|---|
| `--mode` | `corrupt` | `clean` = target identical to source. `corrupt` = seeded discrepancies. |
| `--truncate` | off | Wipe both tables before inserting. |
| `--customers` | 200 | Number of fake customers to generate. |
| `--orders` | 2000 | Number of fake orders to generate. |
| `--seed` | 42 | Random seed, for reproducible runs. |

Corrupt mode seeds the same discrepancy rates as the Python version: ~3%
dropped rows, ~2% null `customer_id`, ~4% order amount drift, ~5% stale
`updated_at`, ~1% null `status`.

### reset

Truncates both warehouses without reseeding.

| Flag | Description |
|---|---|
| `--source-only` | Only reset the source warehouse. |
| `--target-only` | Only reset the target warehouse. |

### stats

Prints row counts for both warehouses, plus null-FK and null-status counts
on the target, and a best-guess verdict on whether the current data looks
like a clean or corrupt scenario.

## Typical workflow

```
# positive scenario first
java -jar target/etl-seeder.jar seed --mode clean
java -jar target/etl-seeder.jar stats
# ...run your validation rules, confirm everything passes...

# then negative scenario
java -jar target/etl-seeder.jar seed --mode corrupt --truncate
java -jar target/etl-seeder.jar stats
# ...run your validation rules, confirm the seeded issues are caught...

# reset whenever you want a clean slate
java -jar target/etl-seeder.jar reset
```

## Project layout

```
src/main/java/com/abhizero/etlseeder/
  SeederCli.java              entry point, wires subcommands together
  commands/
    SeedCommand.java          seed subcommand
    ResetCommand.java         reset subcommand
    StatsCommand.java         stats subcommand
  db/
    WarehouseConnections.java JDBC connection details for source/target
    DataGenerator.java        Faker-based generation + corruption logic
    WarehouseRepository.java  batched inserts, truncate, count queries
  model/
    Customer.java             record
    Order.java                record, with withX() copy helpers for corruption
```
