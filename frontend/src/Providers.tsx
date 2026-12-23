import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useState } from 'react'
import type { ReactNode } from 'react'
import { Toaster } from '@/components/ui/sonner'
import { ApiError } from '@/lib/api'
import { AuthProvider } from '@/lib/auth'
import { notify } from '@/lib/notify'

const MAX_RETRIES = 2

/** Retrying helps when the server is unreachable or failing, not when it said no. */
function shouldRetry(failures: number, error: Error) {
  const answered = error instanceof ApiError && error.status >= 400 && error.status < 500
  return !answered && failures < MAX_RETRIES
}

function createClient() {
  return new QueryClient({
    defaultOptions: { queries: { retry: shouldRetry } },
    // Every failed save is announced here, so no screen can forget to.
    mutationCache: new MutationCache({ onError: notify.error }),
    queryCache: new QueryCache({
      // A first load that fails is explained on the page itself.
      onError: (error, query) => {
        if (query.state.data !== undefined) notify.error(error)
      },
    }),
  })
}

export function Providers({ children }: { children: ReactNode }) {
  const [client] = useState(createClient)
  return (
    <QueryClientProvider client={client}>
      <AuthProvider>{children}</AuthProvider>
      <Toaster richColors closeButton />
    </QueryClientProvider>
  )
}
