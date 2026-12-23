import type { User } from './types'

export type Session = { token: string; user: User }

const KEY = 'ems.session'

/** Kept in sessionStorage: survives a refresh, and is gone when the tab closes. */
export function loadSession(): Session | null {
  const saved = sessionStorage.getItem(KEY)
  return saved ? (JSON.parse(saved) as Session) : null
}

export function saveSession(session: Session | null) {
  if (session) sessionStorage.setItem(KEY, JSON.stringify(session))
  else sessionStorage.removeItem(KEY)
}
