import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { validationApi } from '../api/validation'
import StatusBadge from '../components/StatusBadge'

const TERMINAL_STATUSES = new Set(['PASSED', 'FAILED', 'ERROR'])

function ExecutionPage() {
  const { suiteId, executionId } = useParams<{ suiteId: string; executionId: string }>()

  const { data: status } = useQuery({
    queryKey: ['execution-status', executionId],
    queryFn: () => validationApi.status(executionId!),
    enabled: !!executionId,
    refetchInterval: (query) => (query.state.data && TERMINAL_STATUSES.has(query.state.data.status) ? false : 2000),
  })

  const isTerminal = !!status && TERMINAL_STATUSES.has(status.status)

  const { data: results } = useQuery({
    queryKey: ['execution-results', executionId],
    queryFn: () => validationApi.results(executionId!),
    enabled: !!executionId && isTerminal,
  })

  return (
    <div>
      <Link to={`/suites/${suiteId}`} className="text-sm text-indigo-600 hover:underline">
        ← Back to suite
      </Link>

      <div className="mt-2 flex items-center gap-3">
        <h1 className="text-xl font-semibold text-slate-900">Execution</h1>
        {status && <StatusBadge status={status.status} />}
      </div>
      <p className="mt-1 font-mono text-xs text-slate-400">{executionId}</p>

      {!isTerminal && status && (
        <p className="mt-4 text-sm text-slate-500">Waiting for the run to finish… this page updates automatically.</p>
      )}

      {isTerminal && (
        <div className="mt-6 overflow-hidden rounded-lg border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-2">Rule</th>
                <th className="px-4 py-2">Status</th>
                <th className="px-4 py-2">Time (ms)</th>
                <th className="px-4 py-2">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {results?.length === 0 && (
                <tr>
                  <td className="px-4 py-3 text-slate-400" colSpan={4}>
                    No results recorded for this execution.
                  </td>
                </tr>
              )}
              {results?.map((result) => (
                <tr key={result.id}>
                  <td className="px-4 py-2 font-medium text-slate-900">{result.rule.name}</td>
                  <td className="px-4 py-2">
                    <StatusBadge status={result.status} />
                  </td>
                  <td className="px-4 py-2 text-slate-600">{result.executionTimeMs}</td>
                  <td className="px-4 py-2 text-slate-600">
                    {result.errorMessage && <p className="text-rose-600">{result.errorMessage}</p>}
                    {result.summaryMetrics && (
                      <pre className="max-w-md overflow-x-auto whitespace-pre-wrap font-mono text-xs text-slate-500">
                        {JSON.stringify(JSON.parse(result.summaryMetrics), null, 2)}
                      </pre>
                    )}
                    {result.diffReportPath && (
                      <p className="font-mono text-xs text-slate-400">{result.diffReportPath}</p>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}

export default ExecutionPage
