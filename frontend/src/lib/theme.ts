import { useSyncExternalStore } from 'react'

const STORAGE_KEY = 'ems:theme'

/** index.html sets this class before the first paint; the styles for it are in index.css. */
const root = document.documentElement
const listeners = new Set<() => void>()

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export const useIsDark = () => useSyncExternalStore(subscribe, () => root.classList.contains('dark'))

export function setDark(dark: boolean) {
  root.classList.toggle('dark', dark)
  try {
    localStorage.setItem(STORAGE_KEY, dark ? 'dark' : 'light')
  } catch {
    // Storage can be blocked; the choice then lasts until the page is closed.
  }
  listeners.forEach((listener) => listener())
}
