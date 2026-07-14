package com.abhizero.qualityplatform.engine;

import com.abhizero.qualityplatform.config.DataSourceFactory;
import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.enums.DataSourceRole;
import com.abhizero.qualityplatform.enums.ResultStatus;
import com.abhizero.qualityplatform.repository.RuleDataSourceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
@RequiredArgsConstructor
public class ReconEngine {

    private final DataSourceFactory dataSourceFactory;
    private final RuleDataSourceRepository ruleDataSourceRepository;
    private final ObjectMapper objectMapper;
    private final Executor validationExecutor;
    private final SqlGenerator sqlGenerator;

    /**
     * Track 1 — High-Level Reconciliation.
     *
     * Steps:
     * 1. Parse rule.getConfiguration() for source SQL, target SQL, and threshold
     * 2. Run aggregate queries on each data source concurrently
     * 3. Compare scalar results (counts, sums, nulls) within the configured tolerance
     * 4. Return a TestResult with summary_metrics JSON
     */
    public TestResult execute(TestRule rule, TestExecution execution) {
        long startTime = System.currentTimeMillis();

        TestResult result = new TestResult();
        result.setExecution(execution);
        result.setRule(rule);

        try {
            // 1. Parse configuration JSON
            ReconConfig config = objectMapper.readValue(rule.getConfiguration(), ReconConfig.class);

            // Acquire source + target connections via dataSourceFactory
            List<RuleDataSource> ruleDataSources = ruleDataSourceRepository.findByIdRuleId(rule.getId());
            HikariDataSource sourceDs = dataSourceFactory.getOrCreate(
                    resolveProfile(ruleDataSources, DataSourceRole.SOURCE, rule.getId()));
            HikariDataSource targetDs = dataSourceFactory.getOrCreate(
                    resolveProfile(ruleDataSources, DataSourceRole.TARGET, rule.getId()));

            Map<String, Object> metrics = new LinkedHashMap<>();
            boolean allPassed = true;

            for (AggregationCheck check : config.checks()) {
                // 2. Resolve SQL (generated from declarative fields, or legacy raw
                // queries) and execute on both sides concurrently
                String sourceSql = resolveSourceSql(check);
                String targetSql = resolveTargetSql(check);
                CompletableFuture<BigDecimal> sourceFuture = CompletableFuture.supplyAsync(
                        () -> runScalarQuery(sourceDs, sourceSql), validationExecutor);
                CompletableFuture<BigDecimal> targetFuture = CompletableFuture.supplyAsync(
                        () -> runScalarQuery(targetDs, targetSql), validationExecutor);

                // 3. Compare results within threshold — scale/tolerance are per-check,
                // not a hardcoded scale(2), so precision is configurable per column
                int scale = check.scale() != null ? check.scale() : 2;
                BigDecimal tolerance = check.tolerance() != null ? check.tolerance() : BigDecimal.ZERO;

                BigDecimal sourceValue = sourceFuture.join().setScale(scale, RoundingMode.HALF_UP);
                BigDecimal targetValue = targetFuture.join().setScale(scale, RoundingMode.HALF_UP);
                BigDecimal diff = sourceValue.subtract(targetValue).abs();
                boolean passed = diff.compareTo(tolerance) <= 0;
                allPassed &= passed;

                Map<String, Object> checkMetrics = new LinkedHashMap<>();
                checkMetrics.put("source", sourceValue);
                checkMetrics.put("target", targetValue);
                checkMetrics.put("diff", diff);
                checkMetrics.put("tolerance", tolerance);
                checkMetrics.put("passed", passed);
                metrics.put(check.name(), checkMetrics);
            }

            // 4. Populate result.setSummaryMetrics(...)
            result.setSummaryMetrics(objectMapper.writeValueAsString(metrics));
            result.setStatus(allPassed ? ResultStatus.PASS : ResultStatus.FAIL);
        } catch (Exception e) {
            result.setStatus(ResultStatus.ERROR);
            result.setErrorMessage(e.getMessage());
        } finally {
            result.setExecutionTimeMs(System.currentTimeMillis() - startTime);
        }

        return result;
    }

    private DataSourceProfile resolveProfile(List<RuleDataSource> ruleDataSources, DataSourceRole role, UUID ruleId) {
        return ruleDataSources.stream()
                .filter(rds -> rds.getRole() == role)
                .map(RuleDataSource::getDataSource)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Rule " + ruleId + " has no data source with role " + role));
    }

    private BigDecimal runScalarQuery(HikariDataSource dataSource, String sql) {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (!rs.next()) {
                throw new SQLException("Query returned no rows: " + sql);
            }
            BigDecimal value = rs.getBigDecimal(1);
            return value != null ? value : BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new RuntimeException("Aggregate query failed: " + sql, e);
        }
    }

    private String resolveSourceSql(AggregationCheck check) {
        if (check.sourceQuery() != null && !check.sourceQuery().isBlank()) {
            return check.sourceQuery(); // legacy raw-SQL config
        }
        return sqlGenerator.aggregateQuery(check.aggregate(), check.table(), check.column());
    }

    private String resolveTargetSql(AggregationCheck check) {
        if (check.targetQuery() != null && !check.targetQuery().isBlank()) {
            return check.targetQuery(); // legacy raw-SQL config
        }
        // Target table/column default to the source ones when not overridden
        String table = check.targetTable() != null && !check.targetTable().isBlank()
                ? check.targetTable() : check.table();
        String column = check.targetColumn() != null && !check.targetColumn().isBlank()
                ? check.targetColumn() : check.column();
        return sqlGenerator.aggregateQuery(check.aggregate(), table, column);
    }

    // Declarative rule configuration JSON shape (SQL is generated server-side):
    // { "checks": [ { "name": "sum_order_amount", "aggregate": "SUM", "table": "orders",
    //                 "column": "order_amount", "targetTable": null, "targetColumn": null,
    //                 "tolerance": 0.01, "scale": 2 }, ... ] }
    // Legacy shape with raw "sourceQuery"/"targetQuery" strings is still accepted.
    private record ReconConfig(List<AggregationCheck> checks) {}

    private record AggregationCheck(String name, String aggregate, String table, String column,
                                     String targetTable, String targetColumn,
                                     String sourceQuery, String targetQuery,
                                     BigDecimal tolerance, Integer scale) {}
}
