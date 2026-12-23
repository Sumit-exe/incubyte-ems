import { Navigate } from 'react-router'
import { ServerStatus } from '@/components/ServerStatus'
import { Footer } from '@/components/Footer'
import { LinkButton } from '@/components/LinkButton'
import { useAuth } from '@/lib/auth'

const FEATURES = [
  {
    title: 'One record per person',
    text: 'Search everyone by name, email or code, and filter by country, department or level.',
  },
  {
    title: 'Every raise, kept',
    text: 'Each change has a date, a reason and the name of whoever made it. Nothing is overwritten.',
  },
  {
    title: 'What it all adds up to',
    text: 'Total payroll and median pay, by country and department, in a single currency.',
  },
]

const EXAMPLE = [
  { date: 'Apr 2026', reason: 'Promotion', amount: '$112,000' },
  { date: 'Apr 2025', reason: 'Merit raise', amount: '$98,500' },
  { date: 'Jan 2024', reason: 'Hired', amount: '$94,000' },
]

export function Landing() {
  const { user } = useAuth()
  if (user) return <Navigate to="/dashboard" replace />

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="mx-auto flex w-full max-w-5xl items-center justify-between px-4 py-4 sm:px-6 sm:py-5">
        <span className="font-semibold">ACME Salaries</span>
        <LinkButton to="/login" variant="outline">
          Sign in
        </LinkButton>
      </header>

      <main className="mx-auto w-full max-w-5xl flex-1 px-4 sm:px-6">
        <section className="grid items-center gap-10 py-10 md:grid-cols-[1.2fr_1fr] md:py-24">
          <div>
            <h1 className="text-3xl leading-tight sm:text-4xl font-semibold tracking-tight text-balance md:text-5xl">
              Know what everyone is paid, and why
            </h1>
            <p className="mt-5 max-w-lg text-lg text-muted-foreground">
              Salary records for the whole organization in one place, instead of a folder of spreadsheets.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <LinkButton to="/register" size="lg" className="px-5">
                Request access
              </LinkButton>
              <LinkButton to="/login" size="lg" variant="outline" className="px-5">
                Sign in
              </LinkButton>
            </div>
            <div className="mt-6">
              <ServerStatus />
            </div>
          </div>

          <figure className="rounded-2xl border bg-muted/40 p-5 sm:p-6">
            <figcaption className="text-sm text-muted-foreground">Example salary history</figcaption>
            <ol className="mt-4 grid gap-4">
              {EXAMPLE.map((entry, index) => (
                <li key={entry.date} className="flex items-baseline justify-between border-l-2 border-primary pl-4">
                  <span>
                    <span className="block font-medium">{entry.reason}</span>
                    <span className="text-sm text-muted-foreground">{entry.date}</span>
                  </span>
                  <span className={index === 0 ? 'text-xl font-semibold tabular-nums' : 'text-muted-foreground tabular-nums'}>
                    {entry.amount}
                  </span>
                </li>
              ))}
            </ol>
          </figure>
        </section>

        <section className="grid gap-8 border-t py-12 md:grid-cols-3">
          {FEATURES.map((feature) => (
            <div key={feature.title}>
              <h2 className="font-semibold">{feature.title}</h2>
              <p className="mt-2 text-muted-foreground">{feature.text}</p>
            </div>
          ))}
        </section>
      </main>
      <Footer />
    </div>
  )
}
