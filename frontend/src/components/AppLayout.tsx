import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Navigate, NavLink, Outlet, useLocation } from 'react-router'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'

/** Everything behind the login. */
export function AppLayout() {
  const { user, signOut } = useAuth()
  const location = useLocation()
  const [signingOut, setSigningOut] = useState(false)
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />

  return (
    <div className="min-h-screen bg-muted/40">
      <header className="border-b bg-background">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
          <span className="font-semibold">ACME Salaries</span>
          <nav className="flex gap-1">
            <Tab to="/dashboard">Dashboard</Tab>
            <Tab to="/employees">Employees</Tab>
            {user.role === 'ADMIN' && <AccessTab />}
          </nav>
          <div className="ml-auto flex items-center gap-3 text-sm">
            <span className="text-muted-foreground">{user.fullName}</span>
            <Button variant="outline" size="sm" onClick={() => setSigningOut(true)}>
              Sign out
            </Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-8">
        <Outlet />
      </main>
      <ConfirmDialog
        open={signingOut}
        title="Sign out?"
        text="You will need your password to sign in again."
        action="Sign out"
        onConfirm={signOut}
        onClose={() => setSigningOut(false)}
      />
    </div>
  )
}

function AccessTab() {
  const users = useQuery({ queryKey: ['users'], queryFn: api.users })
  const waiting = users.data?.filter((user) => user.status === 'PENDING').length ?? 0
  return (
    <Tab to="/access">
      Access
      {waiting > 0 && <Badge aria-label={`${waiting} waiting`}>{waiting}</Badge>}
    </Tab>
  )
}

function Tab({ to, children }: { to: string; children: React.ReactNode }) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        `flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium ${
          isActive ? 'bg-primary/10 text-primary' : 'text-muted-foreground hover:bg-muted hover:text-foreground'
        }`
      }
    >
      {children}
    </NavLink>
  )
}
