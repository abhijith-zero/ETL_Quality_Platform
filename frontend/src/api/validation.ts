import { apiClient } from './client'
import type { ExecutionStatusResponse, ExecutionTriggerResponse, TestResult } from './types'

export const validationApi = {
  run: (suiteId: string, triggeredBy = 'UI') =>
    apiClient
      .post<ExecutionTriggerResponse>(`/validation/run/${suiteId}`, null, { params: { triggeredBy } })
      .then((r) => r.data),

  status: (executionId: string) =>
    apiClient.get<ExecutionStatusResponse>(`/validation/status/${executionId}`).then((r) => r.data),

  results: (executionId: string) =>
    apiClient.get<TestResult[]>(`/validation/results/${executionId}`).then((r) => r.data),
}
