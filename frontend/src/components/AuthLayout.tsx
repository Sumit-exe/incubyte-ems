import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { ServerStatus } from './ServerStatus'

export function AuthLayout({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return (
    <main className="grid min-h-screen place-items-center bg-muted/40 p-6">
      <div className="w-full max-w-sm">
        <Link to="/" className="text-sm font-semibold">
          ACME Salaries
        </Link>
        <div className="mt-4 rounded-2xl border bg-background p-6">
          <h1 className="text-xl font-semibold">{title}</h1>
          <p className="mt-1 mb-6 text-sm text-muted-foreground">{intro}</p>
          {children}
        </div>
        <div className="mt-4">
          <ServerStatus />
        </div>
      </div>
    </main>
  )
}
