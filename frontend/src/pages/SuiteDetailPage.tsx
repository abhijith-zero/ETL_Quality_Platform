import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { suitesApi } from '../api/suites'
import { rulesApi, type CreateRulePayload } from '../api/rules'
import { validationApi } from '../api/validation'
import type { TestRule } from '../api/types'
import Modal from '../components/Modal'
import RuleForm, { type RuleDataSourceSelection } from './RuleForm'
import RuleDataSourcesPanel from './RuleDataSourcesPanel'

// Aliases are fixed: every rule has exactly one 'src' (SOURCE) and one 'tgt'
// (TARGET) assignment. Assignment upserts server-side, so re-saving is safe.
async function assignRuleDataSources(ruleId: string, selection: RuleDataSourceSelection) {
  await rulesApi.assignDataSource(ruleId, {
    sourceAlias: 'src',
    dataSourceId: selection.sourceId,
    role: 'SOURCE',
  })
  await rulesApi.assignDataSource(ruleId, {
    sourceAlias: 'tgt',
    dataSourceId: selection.targetId,
    role: 'TARGET',
  })
}

function SuiteDetailPage() {
  const { suiteId } = useParams<{ suiteId: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const { data: suite } = useQuery({
    queryKey: ['suites', suiteId],
    queryFn: () => suitesApi.get(suiteId!),
    enabled: !!suiteId,
  })
  const { data: rules, isLoading } = useQuery({
    queryKey: ['rules', suiteId],
    queryFn: () => rulesApi.listBySuite(suiteId!),
    enabled: !!suiteId,
  })

  const [ruleModal, setRuleModal] = useState<'create' | TestRule | null>(null)
  const [expandedRuleId, setExpandedRuleId] = useState<string | null>(null)
  const [runError, setRunError] = useState<string | null>(null)

  const createRuleMutation = useMutation({
    mutationFn: async (vars: { payload: CreateRulePayload; dataSources: RuleDataSourceSelection }) => {
      const rule = await rulesApi.create(suiteId!, vars.payload)
      await assignRuleDataSources(rule.id, vars.dataSources)
      return rule
    },
    onSuccess: (rule) => {
      queryClient.invalidateQueries({ queryKey: ['rules', suiteId] })
      queryClient.invalidateQueries({ queryKey: ['rule-datasources', rule.id] })
      setRuleModal(null)
    },
  })

  const updateRuleMutation = useMutation({
    mutationFn: async (vars: { id: string; payload: CreateRulePayload; dataSources: RuleDataSourceSelection }) => {
      const rule = await rulesApi.update(vars.id, vars.payload)
      await assignRuleDataSources(vars.id, vars.dataSources)
      return rule
    },
    onSuccess: (_rule, vars) => {
      queryClient.invalidateQueries({ queryKey: ['rules', suiteId] })
      queryClient.invalidateQueries({ queryKey: ['rule-datasources', vars.id] })
      setRuleModal(null)
    },
  })

  const deleteRuleMutation = useMutation({
    mutationFn: rulesApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['rules', suiteId] }),
  })

  const runMutation = useMutation({
    mutationFn: () => validationApi.run(suiteId!),
    onSuccess: (res) => navigate(`/suites/${suiteId}/executions/${res.execution_id}`),
    onError: () => setRunError('Failed to trigger the suite run.'),
  })

  if (!suite) {
    return <p className="text-sm text-slate-400">Loading…</p>
  }

  return (
    <div>
      <Link to="/suites" className="text-sm text-indigo-600 hover:underline">
        ← Back to suites
      </Link>

      <div className="mt-2 flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">{suite.name}</h1>
          <p className="text-sm text-slate-500">{suite.description || 'No description'}</p>
        </div>
        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => setRuleModal('create')}
            className="rounded-md border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            + New Rule
          </button>
          <button
            type="button"
            disabled={!rules?.length || runMutation.isPending}
            onClick={() => runMutation.mutate()}
            className="rounded-md bg-indigo-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
          >
            {runMutation.isPending ? 'Starting…' : 'Run Suite'}
          </button>
        </div>
      </div>

      {runError && <p className="mt-3 rounded-md bg-rose-50 px-3 py-2 text-sm text-rose-700">{runError}</p>}

      <div className="mt-6 flex flex-col gap-3">
        {isLoading && <p className="text-sm text-slate-400">Loading rules…</p>}
        {!isLoading && rules?.length === 0 && (
          <p className="text-sm text-slate-400">No rules yet. Add one to define what gets validated.</p>
        )}
        {rules?.map((rule) => (
          <div key={rule.id} className="rounded-lg border border-slate-200 bg-white">
            <div className="flex items-center justify-between px-4 py-3">
              <button
                type="button"
                className="flex flex-1 items-center gap-2 text-left"
                onClick={() => setExpandedRuleId(expandedRuleId === rule.id ? null : rule.id)}
              >
                <span className="font-medium text-slate-900">{rule.name}</span>
                <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs text-slate-500">{rule.ruleType}</span>
                {!rule.active && <span className="rounded-full bg-amber-50 px-2 py-0.5 text-xs text-amber-700">inactive</span>}
              </button>
              <div className="flex items-center gap-3 text-sm">
                <button type="button" className="text-indigo-600 hover:text-indigo-500" onClick={() => setRuleModal(rule)}>
                  Edit
                </button>
                <button
                  type="button"
                  className="text-rose-600 hover:text-rose-500"
                  onClick={() => {
                    if (confirm(`Delete rule "${rule.name}"?`)) deleteRuleMutation.mutate(rule.id)
                  }}
                >
                  Delete
                </button>
              </div>
            </div>
            {expandedRuleId === rule.id && (
              <div className="border-t border-slate-100 px-4 py-3">
                <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-400">Data Sources</p>
                <RuleDataSourcesPanel rule={rule} />
              </div>
            )}
          </div>
        ))}
      </div>

      {ruleModal && (
        <Modal title={ruleModal === 'create' ? 'New Rule' : 'Edit Rule'} onClose={() => setRuleModal(null)}>
          <RuleForm
            initial={ruleModal === 'create' ? undefined : ruleModal}
            submitting={createRuleMutation.isPending || updateRuleMutation.isPending}
            onCancel={() => setRuleModal(null)}
            onSubmit={(payload, dataSources) => {
              if (ruleModal === 'create') createRuleMutation.mutate({ payload, dataSources })
              else updateRuleMutation.mutate({ id: ruleModal.id, payload, dataSources })
            }}
          />
        </Modal>
      )}
    </div>
  )
}

export default SuiteDetailPage
