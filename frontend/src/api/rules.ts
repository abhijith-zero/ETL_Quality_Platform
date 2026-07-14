import { apiClient } from './client'
import type { DataSourceRole, RuleDataSource, RuleType, TestRule } from './types'

export interface CreateRulePayload {
  name: string
  ruleType: RuleType
  configuration: string
  active: boolean
}

export interface AssignDataSourcePayload {
  sourceAlias: string
  dataSourceId: string
  role: DataSourceRole
}

export const rulesApi = {
  listBySuite: (suiteId: string) =>
    apiClient.get<TestRule[]>(`/suites/${suiteId}/rules`).then((r) => r.data),

  create: (suiteId: string, payload: CreateRulePayload) =>
    apiClient.post<TestRule>(`/suites/${suiteId}/rules`, payload).then((r) => r.data),

  update: (id: string, payload: CreateRulePayload) =>
    apiClient.put<TestRule>(`/rules/${id}`, payload).then((r) => r.data),

  remove: (id: string) => apiClient.delete<void>(`/rules/${id}`).then((r) => r.data),

  listDataSources: (ruleId: string) =>
    apiClient.get<RuleDataSource[]>(`/rules/${ruleId}/datasources`).then((r) => r.data),

  assignDataSource: (ruleId: string, payload: AssignDataSourcePayload) =>
    apiClient.post<RuleDataSource>(`/rules/${ruleId}/datasources`, payload).then((r) => r.data),

  removeDataSource: (ruleId: string, sourceAlias: string) =>
    apiClient.delete<void>(`/rules/${ruleId}/datasources/${sourceAlias}`).then((r) => r.data),
}
