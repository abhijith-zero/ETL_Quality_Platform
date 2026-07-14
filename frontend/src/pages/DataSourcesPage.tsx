import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { dataSourcesApi } from '../api/dataSources'
import type { ConnectionConfig, DataSourceProfile, DataSourceType } from '../api/types'
import Modal from '../components/Modal'

const DATA_SOURCE_TYPES: DataSourceType[] = ['POSTGRES', 'MYSQL', 'ORACLE', 'SNOWFLAKE', 'BIGQUERY']

const emptyConnection: ConnectionConfig = { host: '', port: 5432, database: '', username: '', password: '' }

function parseConnectionConfig(raw: string): ConnectionConfig {
  try {
    return { ...emptyConnection, ...JSON.parse(raw) }
  } catch {
    return emptyConnection
  }
}

function DataSourceForm({
  initial,
  onSubmit,
  onCancel,
  submitting,
}: {
  initial?: DataSourceProfile
  onSubmit: (payload: { name: string; type: DataSourceType; connectionConfig: string }) => void
  onCancel: () => void
  submitting: boolean
}) {
  const [name, setName] = useState(initial?.name ?? '')
  const [type, setType] = useState<DataSourceType>(initial?.type ?? 'POSTGRES')
  const [conn, setConn] = useState<ConnectionConfig>(
    initial ? parseConnectionConfig(initial.connectionConfig) : emptyConnection,
  )
  const [error, setError] = useState<string | null>(null)

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) {
      setError('Name is required.')
      return
    }
    if (!conn.host.trim() || !conn.database.trim() || !conn.username.trim()) {
      setError('Host, database, and username are required.')
      return
    }
    setError(null)
    onSubmit({ name: name.trim(), type, connectionConfig: JSON.stringify(conn) })
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      {error && <p className="rounded-md bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</p>}
      <label className="flex flex-col gap-1 text-sm">
        <span className="font-medium text-slate-700">Name</span>
        <input
          className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
          value={name}
          onChange={(e) => setName(e.target.value)}
        />
      </label>
      <label className="flex flex-col gap-1 text-sm">
        <span className="font-medium text-slate-700">Type</span>
        <select
          className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
          value={type}
          onChange={(e) => setType(e.target.value as DataSourceType)}
        >
          {DATA_SOURCE_TYPES.map((t) => (
            <option key={t} value={t}>
              {t}
            </option>
          ))}
        </select>
      </label>
      <div className="grid grid-cols-2 gap-3">
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Host</span>
          <input
            className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
            value={conn.host}
            onChange={(e) => setConn({ ...conn, host: e.target.value })}
          />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Port</span>
          <input
            type="number"
            className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
            value={conn.port}
            onChange={(e) => setConn({ ...conn, port: Number(e.target.value) })}
          />
        </label>
      </div>
      <label className="flex flex-col gap-1 text-sm">
        <span className="font-medium text-slate-700">Database</span>
        <input
          className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
          value={conn.database}
          onChange={(e) => setConn({ ...conn, database: e.target.value })}
        />
      </label>
      <div className="grid grid-cols-2 gap-3">
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Username</span>
          <input
            className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
            value={conn.username}
            onChange={(e) => setConn({ ...conn, username: e.target.value })}
          />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Password</span>
          <input
            type="password"
            className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
            value={conn.password}
            onChange={(e) => setConn({ ...conn, password: e.target.value })}
          />
        </label>
      </div>
      <div className="mt-2 flex justify-end gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="rounded-md px-3 py-1.5 text-sm font-medium text-slate-600 hover:bg-slate-100"
        >
          Cancel
        </button>
        <button
          type="submit"
          disabled={submitting}
          className="rounded-md bg-indigo-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
        >
          {submitting ? 'Saving…' : 'Save'}
        </button>
      </div>
    </form>
  )
}

function DataSourcesPage() {
  const queryClient = useQueryClient()
  const { data: dataSources, isLoading } = useQuery({
    queryKey: ['datasources'],
    queryFn: dataSourcesApi.list,
  })
  const [modalMode, setModalMode] = useState<'create' | DataSourceProfile | null>(null)

  const createMutation = useMutation({
    mutationFn: dataSourcesApi.create,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['datasources'] })
      setModalMode(null)
    },
  })

  const updateMutation = useMutation({
    mutationFn: (vars: { id: string; payload: { name: string; type: DataSourceType; connectionConfig: string } }) =>
      dataSourcesApi.update(vars.id, vars.payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['datasources'] })
      setModalMode(null)
    },
  })

  const deleteMutation = useMutation({
    mutationFn: dataSourcesApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['datasources'] }),
  })

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Data Sources</h1>
          <p className="text-sm text-slate-500">Registered external database connections.</p>
        </div>
        <button
          type="button"
          onClick={() => setModalMode('create')}
          className="rounded-md bg-indigo-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-indigo-500"
        >
          + New Data Source
        </button>
      </div>

      <div className="mt-6 overflow-hidden rounded-lg border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Name</th>
              <th className="px-4 py-2">Type</th>
              <th className="px-4 py-2">Database</th>
              <th className="px-4 py-2"></th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {isLoading && (
              <tr>
                <td className="px-4 py-3 text-slate-400" colSpan={4}>
                  Loading…
                </td>
              </tr>
            )}
            {!isLoading && dataSources?.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-400" colSpan={4}>
                  No data sources registered yet.
                </td>
              </tr>
            )}
            {dataSources?.map((ds) => {
              const conn = parseConnectionConfig(ds.connectionConfig)
              return (
                <tr key={ds.id}>
                  <td className="px-4 py-2 font-medium text-slate-900">{ds.name}</td>
                  <td className="px-4 py-2 text-slate-600">{ds.type}</td>
                  <td className="px-4 py-2 text-slate-600">
                    {conn.host}:{conn.port}/{conn.database}
                  </td>
                  <td className="px-4 py-2 text-right">
                    <button
                      type="button"
                      className="mr-3 text-indigo-600 hover:text-indigo-500"
                      onClick={() => setModalMode(ds)}
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      className="text-rose-600 hover:text-rose-500"
                      onClick={() => {
                        if (confirm(`Delete data source "${ds.name}"?`)) deleteMutation.mutate(ds.id)
                      }}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>

      {modalMode && (
        <Modal title={modalMode === 'create' ? 'New Data Source' : 'Edit Data Source'} onClose={() => setModalMode(null)}>
          <DataSourceForm
            initial={modalMode === 'create' ? undefined : modalMode}
            submitting={createMutation.isPending || updateMutation.isPending}
            onCancel={() => setModalMode(null)}
            onSubmit={(payload) => {
              if (modalMode === 'create') createMutation.mutate(payload)
              else updateMutation.mutate({ id: modalMode.id, payload })
            }}
          />
        </Modal>
      )}
    </div>
  )
}

export default DataSourcesPage
