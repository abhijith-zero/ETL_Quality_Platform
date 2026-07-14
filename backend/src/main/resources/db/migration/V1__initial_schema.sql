CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. DATA SOURCES
CREATE TABLE data_sources (
    id                UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    name              VARCHAR(255) NOT NULL UNIQUE,
    type              VARCHAR(50)  NOT NULL,
    connection_config JSONB        NOT NULL,
    is_deleted        BOOLEAN      NOT NULL DEFAULT false,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. TEST SUITES
CREATE TABLE test_suites (
    id          UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    is_deleted  BOOLEAN      NOT NULL DEFAULT false,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. TEST RULES
-- ON DELETE RESTRICT prevents accidental deletion of a suite that still has rules
CREATE TABLE test_rules (
    id            UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    suite_id      UUID         NOT NULL REFERENCES test_suites(id) ON DELETE RESTRICT,
    name          VARCHAR(255) NOT NULL,
    rule_type     VARCHAR(50)  NOT NULL,
    configuration JSONB        NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT true,
    is_deleted    BOOLEAN      NOT NULL DEFAULT false,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. RULE DATA SOURCES (junction table)
-- PRIMARY KEY (rule_id, source_alias) allows the same physical DB to appear
-- more than once in a rule under different aliases (e.g. loopback schema testing)
CREATE TABLE rule_data_sources (
    rule_id        UUID        NOT NULL REFERENCES test_rules(id) ON DELETE CASCADE,
    data_source_id UUID        NOT NULL REFERENCES data_sources(id) ON DELETE RESTRICT,
    source_alias   VARCHAR(50) NOT NULL,
    role           VARCHAR(20) NOT NULL,
    PRIMARY KEY (rule_id, source_alias)
);

-- 5. TEST EXECUTIONS
CREATE TABLE test_executions (
    id           UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    suite_id     UUID         NOT NULL REFERENCES test_suites(id) ON DELETE CASCADE,
    status       VARCHAR(50)  NOT NULL,
    triggered_by VARCHAR(100) NOT NULL,
    started_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ
);

-- 6. TEST RESULTS
CREATE TABLE test_results (
    id                UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    execution_id      UUID         NOT NULL REFERENCES test_executions(id) ON DELETE CASCADE,
    rule_id           UUID         NOT NULL REFERENCES test_rules(id) ON DELETE CASCADE,
    status            VARCHAR(50)  NOT NULL,
    execution_time_ms BIGINT       NOT NULL,
    summary_metrics   JSONB,
    diff_report_path  VARCHAR(512),
    error_message     TEXT,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes
CREATE INDEX idx_test_rules_suite_id        ON test_rules(suite_id);
CREATE INDEX idx_test_rules_deleted         ON test_rules(is_deleted);
CREATE INDEX idx_rule_data_sources_rule_id  ON rule_data_sources(rule_id);
CREATE INDEX idx_test_executions_suite_id   ON test_executions(suite_id);
CREATE INDEX idx_test_executions_status     ON test_executions(status);
CREATE INDEX idx_test_results_execution_id  ON test_results(execution_id);
CREATE INDEX idx_test_results_rule_id       ON test_results(rule_id);
CREATE INDEX idx_test_results_status        ON test_results(status);
