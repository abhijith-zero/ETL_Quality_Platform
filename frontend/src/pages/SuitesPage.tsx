import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { suitesApi } from '../api/suites'
import Modal from '../components/Modal'

function SuiteForm({ onSubmit, onCancel, submitting }: {
  onSubmit: (payload: { name: string; description: string }) => void
  onCancel: () => void
  submitting: boolean
}) {
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) {
      setError('Name is required.')
      return
    }
    setError(null)
    onSubmit({ name: name.trim(), description: description.trim() })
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
        <span className="font-medium text-slate-700">Description</span>
        <textarea
          rows={3}
          className="rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-indigo-500 focus:outline-none"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
        />
      </label>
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

function SuitesPage() {
  const queryClient = useQueryClient()
  const { data: suites, isLoading } = useQuery({ queryKey: ['suites'], queryFn: suitesApi.list })
  const [modalOpen, setModalOpen] = useState(false)

  const createMutation = useMutation({
    mutationFn: suitesApi.create,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['suites'] })
      setModalOpen(false)
    },
  })

  const deleteMutation = useMutation({
    mutationFn: suitesApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['suites'] }),
  })

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Test Suites</h1>
          <p className="text-sm text-slate-500">Logical groupings of validation rules.</p>
        </div>
        <button
          type="button"
          onClick={() => setModalOpen(true)}
          className="rounded-md bg-indigo-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-indigo-500"
        >
          + New Suite
        </button>
      </div>

      <div className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-2">
        {isLoading && <p className="text-sm text-slate-400">Loading…</p>}
        {!isLoading && suites?.length === 0 && (
          <p className="text-sm text-slate-400">No test suites yet. Create one to get started.</p>
        )}
        {suites?.map((suite) => (
          <div key={suite.id} className="rounded-lg border border-slate-200 bg-white p-4">
            <div className="flex items-start justify-between">
              <div>
                <Link to={`/suites/${suite.id}`} className="font-medium text-indigo-700 hover:underline">
                  {suite.name}
                </Link>
                <p className="mt-1 text-sm text-slate-500">{suite.description || 'No description'}</p>
              </div>
              <button
                type="button"
                className="text-sm text-rose-600 hover:text-rose-500"
                onClick={() => {
                  if (confirm(`Delete suite "${suite.name}"?`)) deleteMutation.mutate(suite.id)
                }}
              >
                Delete
              </button>
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <Modal title="New Test Suite" onClose={() => setModalOpen(false)}>
          <SuiteForm
            submitting={createMutation.isPending}
            onCancel={() => setModalOpen(false)}
            onSubmit={(payload) => createMutation.mutate(payload)}
          />
        </Modal>
      )}
    </div>
  )
}

export default SuitesPage
