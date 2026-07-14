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
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Exercises DiffEngine against real H2 in-memory databases with a real
 * embedded DuckDB doing the staging and diffing. Only the Postgres-connection
 * plumbing is mocked.
 */
@ExtendWith(MockitoExtension.class)
class DiffEngineTest {

    @Mock
    private DataSourceFactory dataSourceFactory;

    @Mock
    private RuleDataSourceRepository ruleDataSourceRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @TempDir
    Path reportsDir;

    private HikariDataSource sourceDs;
    private HikariDataSource targetDs;
    private UUID ruleId;
    private DiffEngine engine;

    @BeforeEach
    void setUp() throws Exception {
        sourceDs = h2DataSource("diff_source");
        targetDs = h2DataSource("diff_target");
        seed(sourceDs);
        seed(targetDs);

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

        engine = new DiffEngine(dataSourceFactory, ruleDataSourceRepository, objectMapper, new SqlGenerator());
        ReflectionTestUtils.setField(engine, "reportsDir", reportsDir.toString());
    }

    @AfterEach
    void tearDown() {
        sourceDs.close();
        targetDs.close();
    }

    @Test
    void passesWhenSourceAndTargetMatch() {
        TestResult result = engine.execute(rule(), new TestExecution());

        assertThat(result.getErrorMessage()).isNull();
        assertThat(result.getStatus()).isEqualTo(ResultStatus.PASS);
        assertThat(result.getSummaryMetrics()).contains("\"mismatched\":0");
        assertThat(result.getDiffReportPath()).isNull();
    }

    @Test
    void failsOnMismatchedRowAndWritesReport() throws Exception {
        execute(targetDs, "UPDATE orders SET amount = 999.99 WHERE id = 3");

        TestResult result = engine.execute(rule(), new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.FAIL);
        assertThat(result.getSummaryMetrics()).contains("\"mismatched\":1");
        assertThat(result.getDiffReportPath()).isNotNull();
        String csv = Files.readString(Path.of(result.getDiffReportPath()));
        assertThat(csv).contains("MISMATCH").contains("999.99");
    }

    @Test
    void failsOnMissingTargetRow() throws Exception {
        execute(targetDs, "DELETE FROM orders WHERE id = 5");

        TestResult result = engine.execute(rule(), new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.FAIL);
        assertThat(result.getSummaryMetrics()).contains("\"source_only\":1");
    }

    @Test
    void comparesOnlySelectedColumnsWhenConfigured() throws Exception {
        // status differs but only amount is compared, so the rule passes
        execute(targetDs, "UPDATE orders SET status = 'SHIPPED' WHERE id = 2");

        TestRule rule = rule();
        rule.setConfiguration("""
                { "table": "orders", "primaryKeyColumns": ["id"], "compareColumns": ["amount"] }
                """);
        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.PASS);
    }

    @Test
    void marksResultAsErrorOnInvalidTable() {
        TestRule rule = rule();
        rule.setConfiguration("""
                { "table": "orders; DROP TABLE orders--", "primaryKeyColumns": ["id"], "compareColumns": [] }
                """);

        TestResult result = engine.execute(rule, new TestExecution());

        assertThat(result.getStatus()).isEqualTo(ResultStatus.ERROR);
        assertThat(result.getErrorMessage()).contains("Invalid table name");
    }

    private TestRule rule() {
        TestRule rule = new TestRule();
        rule.setId(ruleId);
        rule.setRuleType(RuleType.MULTI_SOURCE_DIFF);
        rule.setConfiguration("""
                { "table": "orders", "primaryKeyColumns": ["id"], "compareColumns": [] }
                """);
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

    private void seed(HikariDataSource ds) throws Exception {
        try (Connection conn = ds.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS orders");
            stmt.execute("CREATE TABLE orders (id INT PRIMARY KEY, amount DECIMAL(12,2), status VARCHAR(20))");
            for (int i = 0; i < 10; i++) {
                stmt.execute("INSERT INTO orders VALUES (%d, 100.50, 'NEW')".formatted(i));
            }
        }
    }

    private void execute(HikariDataSource ds, String sql) throws Exception {
        try (Connection conn = ds.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }
}
