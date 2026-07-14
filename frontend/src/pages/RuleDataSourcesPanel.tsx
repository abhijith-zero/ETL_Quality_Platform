import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { dataSourcesApi } from '../api/dataSources'
import { rulesApi } from '../api/rules'
import type { DataSourceRole, TestRule } from '../api/types'

function RuleDataSourcesPanel({ rule }: { rule: TestRule }) {
  const queryClient = useQueryClient()
  const { data: assignments } = useQuery({
    queryKey: ['rule-datasources', rule.id],
    queryFn: () => rulesApi.listDataSources(rule.id),
  })
  const { data: dataSources } = useQuery({ queryKey: ['datasources'], queryFn: dataSourcesApi.list })

  const [alias, setAlias] = useState('src')
  const [dataSourceId, setDataSourceId] = useState('')
  const [role, setRole] = useState<DataSourceRole>('SOURCE')
  const [error, setError] = useState<string | null>(null)

  const assignMutation = useMutation({
    mutationFn: () => rulesApi.assignDataSource(rule.id, { sourceAlias: alias, dataSourceId, role }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['rule-datasources', rule.id] })
      setAlias('')
      setDataSourceId('')
      setError(null)
    },
    onError: () => setError('Failed to assign data source. Check the alias is unique for this rule.'),
  })

  const removeMutation = useMutation({
    mutationFn: (sourceAlias: string) => rulesApi.removeDataSource(rule.id, sourceAlias),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['rule-datasources', rule.id] }),
  })

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-col gap-2">
        {assignments?.length === 0 && <p className="text-sm text-slate-400">No data sources assigned yet.</p>}
        {assignments?.map((a) => (
          <div key={a.id.sourceAlias} className="flex items-center justify-between rounded-md border border-slate-200 px-3 py-2 text-sm">
            <span>
              <span className="font-medium text-slate-900">{a.id.sourceAlias}</span>{' '}
              <span className="text-slate-500">({a.role})</span> → {a.dataSource.name}
            </span>
            <button
              type="button"
              className="text-xs text-rose-600 hover:text-rose-500"
              onClick={() => removeMutation.mutate(a.id.sourceAlias)}
            >
              Remove
            </button>
          </div>
        ))}
      </div>

      {error && <p className="rounded-md bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</p>}

      <div className="flex items-end gap-2 rounded-md border border-dashed border-slate-300 p-3">
        <label className="flex flex-col gap-1 text-xs">
          <span className="text-slate-500">Alias</span>
          <input
            className="w-24 rounded-md border border-slate-300 px-2 py-1 text-sm focus:border-indigo-500 focus:outline-none"
            value={alias}
            onChange={(e) => setAlias(e.target.value)}
          />
        </label>
        <label className="flex flex-col gap-1 text-xs">
          <span className="text-slate-500">Role</span>
          <select
            className="rounded-md border border-slate-300 px-2 py-1 text-sm focus:border-indigo-500 focus:outline-none"
            value={role}
            onChange={(e) => setRole(e.target.value as DataSourceRole)}
          >
            <option value="SOURCE">SOURCE</option>
            <option value="TARGET">TARGET</option>
          </select>
        </label>
        <label className="flex flex-1 flex-col gap-1 text-xs">
          <span className="text-slate-500">Data source</span>
          <select
            className="rounded-md border border-slate-300 px-2 py-1 text-sm focus:border-indigo-500 focus:outline-none"
            value={dataSourceId}
            onChange={(e) => setDataSourceId(e.target.value)}
          >
            <option value="">Select…</option>
            {dataSources?.map((ds) => (
              <option key={ds.id} value={ds.id}>
                {ds.name}
              </option>
            ))}
          </select>
        </label>
        <button
          type="button"
          disabled={!alias.trim() || !dataSourceId || assignMutation.isPending}
          onClick={() => assignMutation.mutate()}
          className="rounded-md bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
        >
          Assign
        </button>
      </div>
    </div>
  )
}

export default RuleDataSourcesPanel
