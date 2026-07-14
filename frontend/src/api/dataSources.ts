import { apiClient } from './client'
import type { DataSourceProfile, TableSchema } from './types'

export const dataSourcesApi = {
  list: () => apiClient.get<DataSourceProfile[]>('/datasources').then((r) => r.data),

  get: (id: string) => apiClient.get<DataSourceProfile>(`/datasources/${id}`).then((r) => r.data),

  schema: (id: string) => apiClient.get<TableSchema[]>(`/datasources/${id}/schema`).then((r) => r.data),

  create: (payload: Pick<DataSourceProfile, 'name' | 'type' | 'connectionConfig'>) =>
    apiClient.post<DataSourceProfile>('/datasources', payload).then((r) => r.data),

  update: (id: string, payload: Pick<DataSourceProfile, 'name' | 'type' | 'connectionConfig'>) =>
    apiClient.put<DataSourceProfile>(`/datasources/${id}`, payload).then((r) => r.data),

  remove: (id: string) => apiClient.delete<void>(`/datasources/${id}`).then((r) => r.data),
}
