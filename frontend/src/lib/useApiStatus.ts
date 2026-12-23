import { useEffect, useState } from 'react'

export type ApiStatus = 'connecting' | 'up' | 'unreachable'

const RETRY_MS = 5_000
const GIVE_UP_AFTER_MS = 5 * 60_000

/** Waits for the API, which can take a while to wake on free hosting. */
export function useApiStatus() {
  const [status, setStatus] = useState<ApiStatus>('connecting')
  const [round, setRound] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    const giveUpAt = Date.now() + GIVE_UP_AFTER_MS
    let timer: ReturnType<typeof setTimeout> | undefined

    async function check() {
      const up = await isApiUp(controller.signal)
      if (controller.signal.aborted) return
      if (up) setStatus('up')
      else if (Date.now() >= giveUpAt) setStatus('unreachable')
      else timer = setTimeout(check, RETRY_MS)
    }
    void check()

    return () => {
      controller.abort()
      clearTimeout(timer)
    }
  }, [round])

  function retry() {
    setStatus('connecting')
    setRound((current) => current + 1)
  }

  return { status, retry }
}

async function isApiUp(signal: AbortSignal) {
  try {
    const response = await fetch(`${import.meta.env.VITE_API_BASE_URL}/health`, { signal })
    return response.ok
  } catch {
    return false // offline, still waking, or cancelled
  }
}
