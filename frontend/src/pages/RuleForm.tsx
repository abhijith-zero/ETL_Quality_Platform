import { useEffect, useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { dataSourcesApi } from '../api/dataSources'
import { rulesApi } from '../api/rules'
import type { CreateRulePayload } from '../api/rules'
import type {
  AggregateFunction,
  DiffConfig,
  ReconCheck,
  ReconConfig,
  RuleType,
  TableSchema,
  TestRule,
} from '../api/types'

const AGGREGATES: AggregateFunction[] = ['COUNT', 'SUM', 'AVG', 'MIN', 'MAX']

const emptyCheck: ReconCheck = { name: '', aggregate: 'COUNT', table: '', column: null, tolerance: 0, scale: 2 }

function parseReconConfig(raw?: string): ReconCheck[] {
  if (!raw) return [{ ...emptyCheck }]
  try {
    const parsed = JSON.parse(raw) as ReconConfig
    if (!parsed.checks?.length) return [{ ...emptyCheck }]
    // Legacy raw-SQL checks won't have declarative fields — fall back to defaults
    return parsed.checks.map((c) => ({ ...emptyCheck, ...c, aggregate: c.aggregate ?? 'COUNT' }))
  } catch {
    return [{ ...emptyCheck }]
  }
}

function parseDiffConfig(raw?: string): DiffConfig {
  const empty: DiffConfig = { table: '', primaryKeyColumns: [], compareColumns: [] }
  if (!raw) return empty
  try {
    return { ...empty, ...JSON.parse(raw) }
  } catch {
    return empty
  }
}

const inputCls =
  'rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none'

function TableColumnPicker({
  label,
  schema,
  table,
  column,
  numericOnly,
  showColumn,
  allowSameAsSource,
  onTableChange,
  onColumnChange,
}: {
  label: string
  schema?: TableSchema[]
  table: string | null | undefined
  column: string | null | undefined
  numericOnly: boolean
  showColumn: boolean
  allowSameAsSource?: boolean
  onTableChange: (t: string) => void
  onColumnChange: (c: string) => void
}) {
  const tableSchema = schema?.find((t) => t.name === table)
  const columns = tableSchema?.columns.filter((c) => !numericOnly || c.numeric) ?? []
  return (
    <div className="grid grid-cols-2 gap-2">
      <label className="flex flex-col gap-1 text-xs">
        <span className="text-slate-500">{label} table</span>
        <select className={inputCls} value={table ?? ''} onChange={(e) => onTableChange(e.target.value)}>
          <option value="">{allowSameAsSource ? '(same as source)' : 'Select table…'}</option>
          {schema?.map((t) => (
            <option key={t.name} value={t.name}>
              {t.name}
            </option>
          ))}
        </select>
      </label>
      {showColumn && (
        <label className="flex flex-col gap-1 text-xs">
          <span className="text-slate-500">{label} column</span>
          <select className={inputCls} value={column ?? ''} onChange={(e) => onColumnChange(e.target.value)}>
            <option value="">{allowSameAsSource ? '(same as source)' : 'Select column…'}</option>
            {columns.map((c) => (
              <option key={c.name} value={c.name}>
                {c.name} ({c.type})
              </option>
            ))}
          </select>
        </label>
      )}
    </div>
  )
}

function ColumnCheckboxes({
  label,
  columns,
  selected,
  onChange,
}: {
  label: string
  columns: string[]
  selected: string[]
  onChange: (next: string[]) => void
}) {
  return (
    <div className="flex flex-col gap-1 text-sm">
      <span className="font-medium text-slate-700">{label}</span>
      <div className="flex flex-wrap gap-2 rounded-md border border-slate-200 p-2">
        {columns.length === 0 && <span className="text-xs text-slate-400">Pick a table first.</span>}
        {columns.map((c) => (
          <label key={c} className="flex items-center gap-1 text-xs text-slate-600">
            <input
              type="checkbox"
              checked={selected.includes(c)}
              onChange={(e) =>
                onChange(e.target.checked ? [...selected, c] : selected.filter((s) => s !== c))
              }
            />
            {c}
          </label>
        ))}
      </div>
    </div>
  )
}

export interface RuleDataSourceSelection {
  sourceId: string
  targetId: string
}

function RuleForm({
  initial,
  onSubmit,
  onCancel,
  submitting,
}: {
  initial?: TestRule
  onSubmit: (payload: CreateRulePayload, dataSources: RuleDataSourceSelection) => void
  onCancel: () => void
  submitting: boolean
}) {
  const [name, setName] = useState(initial?.name ?? '')
  const [ruleType, setRuleType] = useState<RuleType>(initial?.ruleType ?? 'HIGH_LEVEL_RECON')
  const [sourceDsId, setSourceDsId] = useState('')
  const [targetDsId, setTargetDsId] = useState('')
  const [checks, setChecks] = useState<ReconCheck[]>(
    initial?.ruleType === 'MULTI_SOURCE_DIFF' ? [{ ...emptyCheck }] : parseReconConfig(initial?.configuration),
  )
  const [diffConfig, setDiffConfig] = useState<DiffConfig>(
    initial?.ruleType === 'MULTI_SOURCE_DIFF'
      ? parseDiffConfig(initial?.configuration)
      : { table: '', primaryKeyColumns: [], compareColumns: [] },
  )
  const [error, setError] = useState<string | null>(null)

  const { data: dataSources } = useQuery({ queryKey: ['datasources'], queryFn: dataSourcesApi.list })

  // When editing, prefill the pickers from the rule's existing assignments
  const { data: assignments } = useQuery({
    queryKey: ['rule-datasources', initial?.id],
    queryFn: () => rulesApi.listDataSources(initial!.id),
    enabled: !!initial,
  })
  useEffect(() => {
    if (!assignments) return
    const src = assignments.find((a) => a.role === 'SOURCE')
    const tgt = assignments.find((a) => a.role === 'TARGET')
    if (src) setSourceDsId((prev) => prev || src.dataSource.id)
    if (tgt) setTargetDsId((prev) => prev || tgt.dataSource.id)
  }, [assignments])

  const { data: sourceSchema } = useQuery({
    queryKey: ['datasource-schema', sourceDsId],
    queryFn: () => dataSourcesApi.schema(sourceDsId),
    enabled: !!sourceDsId,
  })
  const { data: targetSchema } = useQuery({
    queryKey: ['datasource-schema', targetDsId],
    queryFn: () => dataSourcesApi.schema(targetDsId),
    enabled: !!targetDsId,
  })

  function updateCheck(index: number, patch: Partial<ReconCheck>) {
    setChecks((prev) => prev.map((c, i) => (i === index ? { ...c, ...patch } : c)))
  }

  const diffTableColumns =
    sourceSchema?.find((t) => t.name === diffConfig.table)?.columns.map((c) => c.name) ?? []

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) {
      setError('Name is required.')
      return
    }
    if (!sourceDsId || !targetDsId) {
      setError('Pick a source and a target data source.')
      return
    }

    if (ruleType === 'HIGH_LEVEL_RECON') {
      for (const c of checks) {
        if (!c.name.trim() || !c.table) {
          setError('Every check needs a name and a table.')
          return
        }
        if (c.aggregate !== 'COUNT' && !c.column) {
          setError(`Check "${c.name}": ${c.aggregate} needs a column.`)
          return
        }
      }
      setError(null)
      onSubmit(
        {
          name: name.trim(),
          ruleType,
          active: initial?.active ?? true,
          configuration: JSON.stringify({ checks } satisfies ReconConfig),
        },
        { sourceId: sourceDsId, targetId: targetDsId },
      )
      return
    }

    // MULTI_SOURCE_DIFF
    if (!diffConfig.table) {
      setError('Pick the table to diff.')
      return
    }
    if (diffConfig.primaryKeyColumns.length === 0) {
      setError('Select at least one primary key column.')
      return
    }
    setError(null)
    onSubmit(
      {
        name: name.trim(),
        ruleType,
        active: initial?.active ?? true,
        configuration: JSON.stringify(diffConfig satisfies DiffConfig),
      },
      { sourceId: sourceDsId, targetId: targetDsId },
    )
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      {error && <p className="rounded-md bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</p>}

      <label className="flex flex-col gap-1 text-sm">
        <span className="font-medium text-slate-700">Name</span>
        <input className={inputCls} value={name} onChange={(e) => setName(e.target.value)} />
      </label>

      <label className="flex flex-col gap-1 text-sm">
        <span className="font-medium text-slate-700">Rule Type</span>
        <select
          className={inputCls}
          value={ruleType}
          onChange={(e) => setRuleType(e.target.value as RuleType)}
          disabled={!!initial}
        >
          <option value="HIGH_LEVEL_RECON">High-Level Reconciliation (aggregate)</option>
          <option value="MULTI_SOURCE_DIFF">Multi-Source Diff (row-by-row)</option>
        </select>
      </label>

      <div className="grid grid-cols-2 gap-3">
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Source data source</span>
          <select className={inputCls} value={sourceDsId} onChange={(e) => setSourceDsId(e.target.value)}>
            <option value="">Select…</option>
            {dataSources?.map((ds) => (
              <option key={ds.id} value={ds.id}>
                {ds.name}
              </option>
            ))}
          </select>
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span className="font-medium text-slate-700">Target data source</span>
          <select className={inputCls} value={targetDsId} onChange={(e) => setTargetDsId(e.target.value)}>
            <option value="">Select…</option>
            {dataSources?.map((ds) => (
              <option key={ds.id} value={ds.id}>
                {ds.name}
              </option>
            ))}
          </select>
        </label>
      </div>

      {ruleType === 'HIGH_LEVEL_RECON' && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-slate-700">Aggregate Checks</span>
            <button
              type="button"
              className="text-xs font-medium text-indigo-600 hover:text-indigo-500"
              onClick={() => setChecks((prev) => [...prev, { ...emptyCheck }])}
            >
              + Add check
            </button>
          </div>
          {checks.map((check, i) => (
            <div key={i} className="rounded-md border border-slate-200 p-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-400">Check {i + 1}</span>
                {checks.length > 1 && (
                  <button
                    type="button"
                    className="text-xs text-rose-600 hover:text-rose-500"
                    onClick={() => setChecks((prev) => prev.filter((_, idx) => idx !== i))}
                  >
                    Remove
                  </button>
                )}
              </div>
              <div className="mt-2 flex flex-col gap-2">
                <div className="grid grid-cols-2 gap-2">
                  <input
                    placeholder="Check name (e.g. row_count)"
                    className={inputCls}
                    value={check.name}
                    onChange={(e) => updateCheck(i, { name: e.target.value })}
                  />
                  <select
                    className={inputCls}
                    value={check.aggregate}
                    onChange={(e) =>
                      updateCheck(i, {
                        aggregate: e.target.value as AggregateFunction,
                        // COUNT needs no column; clear a stale one
                        column: e.target.value === 'COUNT' ? null : check.column,
                      })
                    }
                  >
                    {AGGREGATES.map((a) => (
                      <option key={a} value={a}>
                        {a}
                      </option>
                    ))}
                  </select>
                </div>
                <TableColumnPicker
                  label="Source"
                  schema={sourceSchema}
                  table={check.table}
                  column={check.column}
                  numericOnly={check.aggregate === 'SUM' || check.aggregate === 'AVG'}
                  showColumn={check.aggregate !== 'COUNT'}
                  onTableChange={(t) => updateCheck(i, { table: t, column: null })}
                  onColumnChange={(c) => updateCheck(i, { column: c })}
                />
                <TableColumnPicker
                  label="Target"
                  schema={targetSchema}
                  table={check.targetTable}
                  column={check.targetColumn}
                  numericOnly={check.aggregate === 'SUM' || check.aggregate === 'AVG'}
                  showColumn={check.aggregate !== 'COUNT'}
                  allowSameAsSource
                  onTableChange={(t) => updateCheck(i, { targetTable: t || null, targetColumn: null })}
                  onColumnChange={(c) => updateCheck(i, { targetColumn: c || null })}
                />
                <div className="grid grid-cols-2 gap-2">
                  <label className="flex flex-col gap-1 text-xs">
                    <span className="text-slate-500">Tolerance</span>
                    <input
                      type="number"
                      step="any"
                      className={inputCls}
                      value={check.tolerance}
                      onChange={(e) => updateCheck(i, { tolerance: Number(e.target.value) })}
                    />
                  </label>
                  <label className="flex flex-col gap-1 text-xs">
                    <span className="text-slate-500">Decimal scale</span>
                    <input
                      type="number"
                      className={inputCls}
                      value={check.scale}
                      onChange={(e) => updateCheck(i, { scale: Number(e.target.value) })}
                    />
                  </label>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {ruleType === 'MULTI_SOURCE_DIFF' && (
        <div className="flex flex-col gap-3">
          <TableColumnPicker
            label="Source"
            schema={sourceSchema}
            table={diffConfig.table}
            column={null}
            numericOnly={false}
            showColumn={false}
            onTableChange={(t) =>
              setDiffConfig({ ...diffConfig, table: t, primaryKeyColumns: [], compareColumns: [] })
            }
            onColumnChange={() => {}}
          />
          <TableColumnPicker
            label="Target"
            schema={targetSchema}
            table={diffConfig.targetTable}
            column={null}
            numericOnly={false}
            showColumn={false}
            allowSameAsSource
            onTableChange={(t) => setDiffConfig({ ...diffConfig, targetTable: t || null })}
            onColumnChange={() => {}}
          />
          <ColumnCheckboxes
            label="Primary key columns"
            columns={diffTableColumns}
            selected={diffConfig.primaryKeyColumns}
            onChange={(next) => setDiffConfig({ ...diffConfig, primaryKeyColumns: next })}
          />
          <ColumnCheckboxes
            label="Columns to compare (empty = all)"
            columns={diffTableColumns.filter((c) => !diffConfig.primaryKeyColumns.includes(c))}
            selected={diffConfig.compareColumns}
            onChange={(next) => setDiffConfig({ ...diffConfig, compareColumns: next })}
          />
        </div>
      )}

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

export default RuleForm
