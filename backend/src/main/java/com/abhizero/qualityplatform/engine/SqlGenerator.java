package com.abhizero.qualityplatform.engine;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Generates SQL from declarative rule config so users never write SQL in the UI.
 * Identifiers are validated against a strict pattern before interpolation —
 * user input can never reach the query as free text.
 */
@Component
public class SqlGenerator {

    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final Set<String> AGGREGATES = Set.of("COUNT", "SUM", "AVG", "MIN", "MAX");

    public String aggregateQuery(String aggregate, String table, String column) {
        String fn = validateAggregate(aggregate);
        String tbl = validateIdentifier(table, "table");

        if ("COUNT".equals(fn) && (column == null || column.isBlank())) {
            return "SELECT COUNT(*) FROM " + tbl;
        }
        String col = validateIdentifier(column, "column");
        return "SELECT %s(%s) FROM %s".formatted(fn, col, tbl);
    }

    // Row-level diff query for Track 2 — always emits ORDER BY on the primary key,
    // so deterministic streaming is guaranteed by construction rather than policed in the UI.
    public String diffQuery(String table, List<String> primaryKeyColumns, List<String> compareColumns) {
        String tbl = validateIdentifier(table, "table");
        List<String> pks = primaryKeyColumns.stream()
                .map(c -> validateIdentifier(c, "primary key column"))
                .toList();
        if (pks.isEmpty()) {
            throw new IllegalArgumentException("At least one primary key column is required");
        }

        String selectList;
        if (compareColumns == null || compareColumns.isEmpty()) {
            selectList = "*";
        } else {
            selectList = java.util.stream.Stream.concat(pks.stream(), compareColumns.stream()
                            .map(c -> validateIdentifier(c, "compare column")))
                    .distinct()
                    .collect(Collectors.joining(", "));
        }
        return "SELECT %s FROM %s ORDER BY %s".formatted(selectList, tbl, String.join(", ", pks));
    }

    private String validateAggregate(String aggregate) {
        if (aggregate == null || !AGGREGATES.contains(aggregate.toUpperCase())) {
            throw new IllegalArgumentException("Unsupported aggregate function: " + aggregate);
        }
        return aggregate.toUpperCase();
    }

    private String validateIdentifier(String identifier, String kind) {
        if (identifier == null || !IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException("Invalid " + kind + " name: " + identifier);
        }
        return identifier;
    }
}
