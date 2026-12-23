import { useQuery } from '@tanstack/react-query'
import { CircleUser, Menu as MenuIcon } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, NavLink, Outlet, useLocation } from 'react-router'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { Footer } from '@/components/Footer'
import { PageErrorBoundary } from '@/components/PageErrorBoundary'
import { ThemeToggle } from '@/components/ThemeToggle'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Menu, MenuContent, MenuItem, MenuLink, MenuSeparator, MenuTrigger } from '@/components/ui/menu'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { useIsPhone } from '@/lib/useIsPhone'

type Destination = { to: string; label: string; waiting?: number }

/** Everything behind the login. */
export function AppLayout() {
  const { user, signOut } = useAuth()
  const location = useLocation()
  const isPhone = useIsPhone()
  const [signingOut, setSigningOut] = useState(false)
  const isAdmin = user?.role === 'ADMIN'
  const users = useQuery({ queryKey: ['users'], queryFn: api.users, enabled: isAdmin })
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />

  const destinations: Destination[] = [
    { to: '/dashboard', label: 'Dashboard' },
    { to: '/employees', label: 'Employees' },
    { to: '/insights', label: 'Insights' },
  ]
  if (isAdmin) {
    const waiting = users.data?.filter((other) => other.status === 'PENDING').length
    destinations.push({ to: '/access', label: 'Access', waiting })
  }
  const askToSignOut = () => setSigningOut(true)

  return (
    <div className="flex min-h-dvh flex-col bg-muted/40">
      <header className="sticky top-0 z-30 border-b bg-background">
        <div className="mx-auto flex h-14 max-w-6xl items-center gap-6 px-4">
          <Link to="/dashboard" className="font-semibold">
            ACME Salaries
          </Link>
          {isPhone ? (
            <PhoneMenu name={user.fullName} destinations={destinations} onSignOut={askToSignOut} />
          ) : (
            <>
              <nav aria-label="Main" className="flex gap-1">
                {destinations.map((destination) => (
                  <Tab key={destination.to} {...destination} />
                ))}
              </nav>
              <div className="ml-auto flex min-w-0 items-center gap-3 text-sm">
                <NavLink
                  to="/profile"
                  title="Your profile"
                  className={({ isActive }) =>
                    `flex min-w-0 items-center gap-1.5 rounded-lg px-2 py-1.5 font-medium ${
                      isActive ? 'bg-primary/10 text-primary' : 'text-muted-foreground hover:bg-muted hover:text-foreground'
                    }`
                  }
                >
                  <CircleUser aria-hidden className="size-4 shrink-0" />
                  <span className="truncate">{user.fullName}</span>
                </NavLink>
                <ThemeToggle />
                <Button variant="outline" size="sm" onClick={askToSignOut}>
                  Sign out
                </Button>
              </div>
            </>
          )}
        </div>
      </header>
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 md:py-8">
        <PageErrorBoundary path={location.pathname}>
          <Outlet />
        </PageErrorBoundary>
      </main>
      <Footer />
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

function Waiting({ count = 0 }: { count?: number }) {
  return count > 0 && <Badge aria-label={`${count} waiting`}>{count}</Badge>
}

function Tab({ to, label, waiting }: Destination) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        `flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium ${
          isActive ? 'bg-primary/10 text-primary' : 'text-muted-foreground hover:bg-muted hover:text-foreground'
        }`
      }
    >
      {label}
      <Waiting count={waiting} />
    </NavLink>
  )
}

function PhoneMenu({
  name,
  destinations,
  onSignOut,
}: {
  name: string
  destinations: Destination[]
  onSignOut: () => void
}) {
  const waiting = destinations.reduce((sum, destination) => sum + (destination.waiting ?? 0), 0)
  return (
    <div className="ml-auto flex items-center gap-2">
      <Waiting count={waiting} />
      <ThemeToggle />
      <Menu>
        <MenuTrigger render={<Button variant="outline" size="icon" aria-label="Menu" />}>
          <MenuIcon aria-hidden />
        </MenuTrigger>
        <MenuContent className="min-w-60">
          {destinations.map(({ to, label, waiting }) => (
            <MenuLink
              key={to}
              className="font-medium aria-[current=page]:bg-primary/10 aria-[current=page]:text-primary"
              render={<NavLink to={to} />}
            >
              {label}
              <Waiting count={waiting} />
            </MenuLink>
          ))}
          <MenuSeparator />
          <MenuLink
            className="aria-[current=page]:bg-primary/10 aria-[current=page]:text-primary"
            render={<NavLink to="/profile" />}
          >
            <CircleUser aria-hidden />
            <span className="truncate">{name}</span>
          </MenuLink>
          <MenuItem onClick={onSignOut}>Sign out</MenuItem>
        </MenuContent>
      </Menu>
    </div>
  )
}
