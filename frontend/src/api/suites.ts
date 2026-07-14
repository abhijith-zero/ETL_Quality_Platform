import { apiClient } from './client'
import type { TestSuite } from './types'

export const suitesApi = {
  list: () => apiClient.get<TestSuite[]>('/suites').then((r) => r.data),

  get: (id: string) => apiClient.get<TestSuite>(`/suites/${id}`).then((r) => r.data),

  create: (payload: Pick<TestSuite, 'name' | 'description'>) =>
    apiClient.post<TestSuite>('/suites', payload).then((r) => r.data),

  update: (id: string, payload: Pick<TestSuite, 'name' | 'description'>) =>
    apiClient.put<TestSuite>(`/suites/${id}`, payload).then((r) => r.data),

  remove: (id: string) => apiClient.delete<void>(`/suites/${id}`).then((r) => r.data),
}
