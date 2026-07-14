package com.abhizero.qualityplatform.engine;

import com.abhizero.qualityplatform.config.DataSourceFactory;
import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.enums.DataSourceRole;
import com.abhizero.qualityplatform.enums.DataSourceType;
import com.abhizero.qualityplatform.enums.ResultStatus;
import com.abhizero.qualityplatform.enums.RuleType;
import com.abhizero.qualityplatform.repository.RuleDataSourceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Exercises ReconEngine against real H2 in-memory databases. DataSourceFactory
 * and RuleDataSourceRepository are mocked since they are Postgres-connection
 * plumbing, not part of the comparison logic under test.
 */
@ExtendWith(MockitoExtension.class)
class ReconEngineTest {

    @Mock
    private DataSourceFactory dataSourceFactory;

    @Mock
    private RuleDataSourceRepository ruleDataSourceRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private HikariDataSource sourceDs;
    private HikariDataSource targetDs;
    private UUID ruleId;
    private ReconEngine engine;

    @BeforeEach
    void setUp() throws Exception {
        sourceDs = h2DataSource("recon_source");
        targetDs = h2DataSource("recon_target");
        seed(sourceDs, 100);
        seed(targetDs, 100);

        DataSourceProfile sourceProfile = profile();
        DataSourceProfile targetProfile = profile();
        when(dataSourceFactory.getOrCreate(sourceProfile)).thenReturn(sourceDs);
        when(dataSourceFactory.getOrCreate(targetProfile)).thenReturn(targetDs);

        RuleDataSource sourceLink = new RuleDataSource();
        sourceLink.setRole(DataSourceRole.SOURCE);
        sourceLink.setDataSource(sourceProfile);

        RuleDataSource targetLink = new RuleDataSource();
        targetLink.setRole(DataSourceRole.TARGET);
        targetLink.setDataSource(targetProfile);

        ruleId = UUID.randomUUID();
        when(ruleDataSourceRepository.findByIdRuleId(ruleId)).thenReturn(List.of(sourceLink, targetLink));

        // Synchronous executor keeps assertions deterministic in tests
        engine = new ReconEngine(dataSourceFactory, ruleDataSourceRepository, objectMapper,
                Runnable::run, new SqlGenerator());
    }

    @AfterEach
    void tearDown() {
        sourceDs.close();
        targetDs.close();
    }

    @Test
    void passesWhenAggregatesMatchWithinTolerance() {
        TestRule rule = rule("""
                { "checks": [
                    { "name": "row_count", "sourceQuery": "SELECT COUNT(*) FROM orders",
                      "targetQuery": "SELECT COUNT(*) FROM orders", "tolerance": 0, "scale": 0 },
                    { "name": "sum_amount", "sourceQuery": "SELECT SUM(amount) FROM orders",
                      "targetQuery": "SELECT SUM(amount) FROM orders", "tolerance": 0.01, "scale": 2 }
                ] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.PASS);
        assertThat(result.getSummaryMetrics()).doesNotContain("\"passed\":false");
    }

    @Test
    void failsWhenAggregatesDivergeBeyondTolerance() throws Exception {
        seed(targetDs, 90); // target now has 10 fewer rows than source

        TestRule rule = rule("""
                { "checks": [
                    { "name": "row_count", "sourceQuery": "SELECT COUNT(*) FROM orders",
                      "targetQuery": "SELECT COUNT(*) FROM orders", "tolerance": 0, "scale": 0 }
                ] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.FAIL);
        assertThat(result.getSummaryMetrics()).contains("\"passed\":false");
    }

    @Test
    void passesWithDeclarativeConfigGeneratingSqlServerSide() {
        TestRule rule = rule("""
                { "checks": [
                    { "name": "row_count", "aggregate": "COUNT", "table": "orders",
                      "tolerance": 0, "scale": 0 },
                    { "name": "sum_amount", "aggregate": "SUM", "table": "orders",
                      "column": "amount", "tolerance": 0.01, "scale": 2 }
                ] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.PASS);
        assertThat(result.getSummaryMetrics()).doesNotContain("\"passed\":false");
    }

    @Test
    void marksResultAsErrorOnInjectionAttemptInDeclarativeConfig() {
        TestRule rule = rule("""
                { "checks": [
                    { "name": "sneaky", "aggregate": "COUNT",
                      "table": "orders; DROP TABLE orders--", "tolerance": 0, "scale": 0 }
                ] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.ERROR);
        assertThat(result.getErrorMessage()).contains("Invalid table name");
    }

    @Test
    void marksResultAsErrorOnBadQuery() {
        TestRule rule = rule("""
                { "checks": [
                    { "name": "broken", "sourceQuery": "SELECT COUNT(*) FROM does_not_exist",
                      "targetQuery": "SELECT COUNT(*) FROM orders", "tolerance": 0, "scale": 0 }
                ] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.ERROR);
        assertThat(result.getErrorMessage()).isNotBlank();
    }

    private TestRule rule(String configuration) {
        TestRule rule = new TestRule();
        rule.setId(ruleId);
        rule.setRuleType(RuleType.HIGH_LEVEL_RECON);
        rule.setConfiguration(configuration);
        return rule;
    }

    private DataSourceProfile profile() {
        DataSourceProfile profile = new DataSourceProfile();
        profile.setId(UUID.randomUUID());
        profile.setType(DataSourceType.POSTGRES);
        return profile;
    }

    private HikariDataSource h2DataSource(String dbName) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:" + dbName + ";DB_CLOSE_DELAY=-1");
        config.setUsername("sa");
        config.setPassword("");
        return new HikariDataSource(config);
    }

    private void seed(HikariDataSource ds, int rowCount) throws Exception {
        try (Connection conn = ds.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS orders");
            stmt.execute("CREATE TABLE orders (id INT PRIMARY KEY, amount DECIMAL(12,2))");
            for (int i = 0; i < rowCount; i++) {
                stmt.execute("INSERT INTO orders VALUES (" + i + ", 1000.00)");
            }
        }
    }
}
