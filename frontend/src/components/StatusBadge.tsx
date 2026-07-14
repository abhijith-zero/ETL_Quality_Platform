const STATUS_STYLES: Record<string, string> = {
  PASS: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PASSED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  FAIL: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  FAILED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  ERROR: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  RUNNING: 'bg-sky-50 text-sky-700 ring-sky-600/20',
}

function StatusBadge({ status }: { status: string }) {
  const style = STATUS_STYLES[status] ?? 'bg-slate-100 text-slate-700 ring-slate-600/20'
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${style}`}>
      {status}
    </span>
  )
}

export default StatusBadge
