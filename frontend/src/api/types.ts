export type DataSourceType = 'POSTGRES' | 'MYSQL' | 'ORACLE' | 'SNOWFLAKE' | 'BIGQUERY'
export type RuleType = 'HIGH_LEVEL_RECON' | 'MULTI_SOURCE_DIFF'
export type DataSourceRole = 'SOURCE' | 'TARGET'
export type ExecutionStatus = 'PENDING' | 'RUNNING' | 'PASSED' | 'FAILED' | 'ERROR'
export type ResultStatus = 'PASS' | 'FAIL' | 'ERROR'

export interface ConnectionConfig {
  host: string
  port: number
  database: string
  username: string
  password: string
}

export interface DataSourceProfile {
  id: string
  name: string
  type: DataSourceType
  connectionConfig: string
  deleted: boolean
  createdAt: string
  updatedAt: string
}

export interface TestSuite {
  id: string
  name: string
  description: string | null
  deleted: boolean
  createdAt: string
  updatedAt: string
}

export interface TestRule {
  id: string
  suite: TestSuite
  name: string
  ruleType: RuleType
  configuration: string
  active: boolean
  deleted: boolean
  createdAt: string
  updatedAt: string
}

export interface RuleDataSourceId {
  ruleId: string
  sourceAlias: string
}

export interface RuleDataSource {
  id: RuleDataSourceId
  rule: TestRule
  dataSource: DataSourceProfile
  role: DataSourceRole
}

export interface TestExecution {
  id: string
  suite: TestSuite
  status: ExecutionStatus
  triggeredBy: string
  startedAt: string
  completedAt: string | null
}

export interface TestResult {
  id: string
  execution: TestExecution
  rule: TestRule
  status: ResultStatus
  executionTimeMs: number
  summaryMetrics: string | null
  diffReportPath: string | null
  errorMessage: string | null
  createdAt: string
}

// Wire format uses snake_case for these two DTOs specifically (see backend ExecutionTriggerResponse / ExecutionStatusResponse)
export interface ExecutionTriggerResponse {
  execution_id: string
  status: string
}

export interface ExecutionStatusResponse {
  execution_id: string
  status: ExecutionStatus
  started_at: string
  completed_at: string | null
}

// Schema introspection (see backend GET /datasources/{id}/schema)
export interface ColumnSchema {
  name: string
  type: string
  numeric: boolean
}

export interface TableSchema {
  name: string
  columns: ColumnSchema[]
}

// Declarative rule configuration JSON shapes — SQL is generated server-side
// by SqlGenerator, users never write SQL (see backend ReconEngine / DiffEngine)
export type AggregateFunction = 'COUNT' | 'SUM' | 'AVG' | 'MIN' | 'MAX'

export interface ReconCheck {
  name: string
  aggregate: AggregateFunction
  table: string
  column?: string | null
  targetTable?: string | null
  targetColumn?: string | null
  tolerance: number
  scale: number
}

export interface ReconConfig {
  checks: ReconCheck[]
}

export interface DiffConfig {
  table: string
  targetTable?: string | null
  primaryKeyColumns: string[]
  compareColumns: string[]
}
