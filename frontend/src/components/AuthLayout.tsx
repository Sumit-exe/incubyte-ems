import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Footer } from './Footer'
import { ServerStatus } from './ServerStatus'
import { ThemeToggle } from './ThemeToggle'

export function AuthLayout({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return (
    <div className="flex min-h-dvh flex-col">
      <main className="grid flex-1 place-items-center bg-muted/40 px-4 py-8 sm:p-6">
        <div className="w-full max-w-sm">
          <div className="flex items-center justify-between">
            <Link to="/" className="font-semibold">
              ACME Salaries
            </Link>
            <ThemeToggle />
          </div>
          <div className="mt-4 rounded-2xl border bg-card p-6">
            <h1 className="text-xl font-semibold">{title}</h1>
            <p className="mt-1 mb-6 text-sm text-muted-foreground">{intro}</p>
            {children}
          </div>
          <div className="mt-4">
            <ServerStatus />
          </div>
        </div>
      </main>
      <Footer />
    </div>
  )
}
