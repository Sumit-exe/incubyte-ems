import { useSyncExternalStore } from 'react'

/** Matches everything below Tailwind's md. */
const query = () => window.matchMedia?.('(max-width: 767px)')

function subscribe(onChange: () => void) {
  const media = query()
  media?.addEventListener('change', onChange)
  return () => media?.removeEventListener('change', onChange)
}

/** For layouts that differ in structure. Use CSS where only the styling differs. */
export const useIsPhone = () => useSyncExternalStore(subscribe, () => query()?.matches ?? false)
