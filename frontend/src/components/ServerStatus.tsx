import { Button } from '@/components/ui/button'
import { useApiStatus } from '@/lib/useApiStatus'

/** Wakes the server as soon as someone arrives, and explains the wait if there is one. */
export function ServerStatus() {
  const { status, retry } = useApiStatus()
  if (status === 'up') return null

  return (
    <div role="status" className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
      {status === 'connecting' ? (
        'Connecting to the server. If it has been idle, this can take a few minutes.'
      ) : (
        <>
          The server is not responding.
          <Button variant="outline" size="sm" onClick={retry}>
            Try again
          </Button>
        </>
      )}
    </div>
  )
}
