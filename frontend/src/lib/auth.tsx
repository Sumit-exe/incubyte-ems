import { useQueryClient } from '@tanstack/react-query'
import { createContext, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { SESSION_ENDED } from './api'
import { loadSession, saveSession } from './session'
import type { Session } from './session'
import type { User } from './types'

type Auth = {
  user: User | null
  signIn: (session: Session) => void
  signOut: () => void
}

const AuthContext = createContext<Auth | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState(() => loadSession()?.user ?? null)

  function signIn(session: Session) {
    saveSession(session)
    setUser(session.user)
  }

  function signOut() {
    saveSession(null)
    setUser(null)
    queryClient.clear() // the next person must not see this one's data
  }

  useEffect(() => {
    window.addEventListener(SESSION_ENDED, signOut)
    return () => window.removeEventListener(SESSION_ENDED, signOut)
  })

  return <AuthContext value={{ user, signIn, signOut }}>{children}</AuthContext>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth needs an AuthProvider')
  return auth
}
