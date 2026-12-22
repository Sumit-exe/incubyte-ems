import { useApiStatus } from './useApiStatus'

export function App() {
  const { status, retry } = useApiStatus()

  return (
    <main className="grid min-h-screen place-items-center bg-slate-50 p-6 text-slate-900">
      <div className="max-w-md text-center">
        <h1 className="text-2xl font-semibold">ACME Salary Management</h1>
        <div role="status" className="mt-4 text-slate-600">
          {status === 'connecting' && (
            <p>Connecting to the server. If it has been idle, this can take a few minutes.</p>
          )}
          {status === 'up' && <p>Connected. Employee and salary screens are on their way.</p>}
          {status === 'unreachable' && <p>The server is not responding.</p>}
        </div>
        {status === 'unreachable' && (
          <button
            type="button"
            onClick={retry}
            className="mt-4 rounded-md bg-slate-900 px-4 py-2 text-white hover:bg-slate-700"
          >
            Try again
          </button>
        )}
      </div>
    </main>
  )
}
