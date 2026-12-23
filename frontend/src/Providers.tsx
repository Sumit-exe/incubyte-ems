import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useState } from 'react'
import type { ReactNode } from 'react'
import { Toaster } from '@/components/ui/sonner'
import { ApiError } from '@/lib/api'
import { AuthProvider } from '@/lib/auth'

const MAX_RETRIES = 2

/** Retrying helps when the server is unreachable or failing, not when it said no. */
function shouldRetry(failures: number, error: Error) {
  const answered = error instanceof ApiError && error.status >= 400 && error.status < 500
  return !answered && failures < MAX_RETRIES
}

export function Providers({ children }: { children: ReactNode }) {
  const [client] = useState(() => new QueryClient({ defaultOptions: { queries: { retry: shouldRetry } } }))
  return (
    <QueryClientProvider client={client}>
      <AuthProvider>{children}</AuthProvider>
      <Toaster />
    </QueryClientProvider>
  )
}
