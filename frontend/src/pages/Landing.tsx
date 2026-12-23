import { Banknote, ChartNoAxesColumn, Download, History, Moon, Search, ShieldCheck } from 'lucide-react'
import type { ReactNode } from 'react'
import { Navigate } from 'react-router'
import { Footer } from '@/components/Footer'
import { LinkButton } from '@/components/LinkButton'
import { PersonName } from '@/components/PersonName'
import { ServerStatus } from '@/components/ServerStatus'
import { ThemeToggle } from '@/components/ThemeToggle'
import { Badge } from '@/components/ui/badge'
import { useAuth } from '@/lib/auth'

const FACTS = [
  { value: '10,000', label: 'employees in the demo' },
  { value: '7', label: 'countries and currencies' },
  { value: '8', label: 'departments' },
  { value: '100%', label: 'of salary changes kept' },
]

const FEATURES = [
  {
    icon: Search,
    title: 'Find anyone in seconds',
    text: 'Search by name, email or code. Filter by country, department, level or status, and sort any way you need.',
  },
  {
    icon: Banknote,
    title: 'Raises without a calculator',
    text: 'Type a percentage or an amount and see the new salary before you save. Date it ahead to schedule it.',
  },
  {
    icon: ChartNoAxesColumn,
    title: 'Payroll in one currency',
    text: 'Total cost, median pay and the trend over any period, broken down by country, department and level.',
  },
  {
    icon: ShieldCheck,
    title: 'Access by approval',
    text: 'Anyone can ask, but nobody sees a salary until the HR Manager says yes. Access can be removed at once.',
  },
  {
    icon: Download,
    title: 'Straight to a spreadsheet',
    text: 'Export everyone who matches your filters to an Excel file, with dates and amounts ready to sort and add up.',
  },
  {
    icon: Moon,
    title: 'Works where you do',
    text: 'The same tools on a phone, a tablet or a large screen, in light or dark mode.',
  },
]

const STEPS = [
  { title: 'Request access', text: 'Register with your name and work email. It takes less than a minute.' },
  { title: 'Get approved', text: 'The HR Manager sees your request and approves it on the Access page.' },
  { title: 'Get to work', text: 'Hire people, give raises and answer pay questions from one place.' },
]

const EXAMPLE_HISTORY = [
  { reason: 'Promotion', date: '1 Apr 2026', amount: '$112,000', change: '+13.7%' },
  { reason: 'Merit raise', date: '1 Apr 2025', amount: '$98,500', change: '+4.8%' },
  { reason: 'Hired', date: '15 Jan 2024', amount: '$94,000' },
]

export function Landing() {
  const { user } = useAuth()
  if (user) return <Navigate to="/dashboard" replace />

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="sticky top-0 z-30 border-b bg-background">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between px-4">
          <span className="font-semibold">ACME Salaries</span>
          <div className="flex items-center gap-2">
            <ThemeToggle />
            <LinkButton to="/login" variant="outline">
              Sign in
            </LinkButton>
          </div>
        </div>
      </header>

      <main className="flex-1">
        <section className="bg-primary/6">
          <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-4 py-14 md:py-20 lg:grid-cols-[1.1fr_1fr] lg:py-28">
            <div>
              <h1 className="text-4xl leading-[1.1] font-semibold tracking-tight text-balance md:text-6xl">
                Know what everyone is paid, and why
              </h1>
              <p className="mt-6 max-w-lg text-lg text-pretty text-muted-foreground">
                Salary records for the whole organization in one place, with the story behind every number. No more
                folder of spreadsheets.
              </p>
              <div className="mt-8 flex flex-wrap gap-3">
                <LinkButton to="/register" size="lg" className="h-11 px-6">
                  Request access
                </LinkButton>
                <LinkButton to="/login" size="lg" variant="outline" className="h-11 px-6">
                  Sign in
                </LinkButton>
              </div>
              <div className="mt-6 min-h-5">
                <ServerStatus />
              </div>
            </div>
            <ExampleRecord />
          </div>
        </section>

        <section aria-label="In numbers" className="border-y">
          <dl className="mx-auto grid max-w-6xl grid-cols-2 gap-x-4 gap-y-8 px-4 py-10 md:grid-cols-4">
            {FACTS.map((fact) => (
              <div key={fact.label} className="flex flex-col-reverse">
                <dt className="mt-1 text-sm text-muted-foreground">{fact.label}</dt>
                <dd className="text-3xl font-semibold tracking-tight">{fact.value}</dd>
              </div>
            ))}
          </dl>
        </section>

        <Section title="Everything HR needs to answer a pay question">
          <ul className="grid gap-x-10 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
            {FEATURES.map(({ icon: Icon, title, text }) => (
              <li key={title}>
                <Icon aria-hidden className="size-6 text-primary" strokeWidth={1.75} />
                <h3 className="mt-4 font-semibold">{title}</h3>
                <p className="mt-1.5 text-pretty text-muted-foreground">{text}</p>
              </li>
            ))}
          </ul>
        </Section>

        <div className="border-y bg-muted/40">
          <Section title="Up and running in three steps">
            <ol className="grid gap-8 md:grid-cols-3 md:gap-10">
              {STEPS.map((step, index) => (
                <li key={step.title} className="flex gap-4">
                  <span
                    aria-hidden
                    className="grid size-9 shrink-0 place-items-center rounded-full bg-primary font-semibold text-primary-foreground"
                  >
                    {index + 1}
                  </span>
                  <div>
                    <h3 className="pt-1.5 font-semibold">{step.title}</h3>
                    <p className="mt-1.5 text-pretty text-muted-foreground">{step.text}</p>
                  </div>
                </li>
              ))}
            </ol>
          </Section>
        </div>

        <section className="mx-auto flex max-w-6xl flex-col items-start gap-6 px-4 py-14 md:flex-row md:items-center md:justify-between md:py-20">
          <div>
            <h2 className="text-2xl font-semibold tracking-tight md:text-3xl">Ready to put the spreadsheets away?</h2>
            <p className="mt-2 text-muted-foreground">Ask for access, or sign in if you already have it.</p>
          </div>
          <LinkButton to="/register" size="lg" className="h-11 px-6">
            Request access
          </LinkButton>
        </section>
      </main>
      <Footer />
    </div>
  )
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="mx-auto max-w-6xl px-4 py-14 md:py-20">
      <h2 className="mb-10 max-w-xl text-2xl font-semibold tracking-tight text-balance md:text-3xl">{title}</h2>
      {children}
    </section>
  )
}

/** What one person's record looks like, made from the same parts as the real page. */
function ExampleRecord() {
  return (
    <figure className="rounded-2xl border bg-card p-5 shadow-xl shadow-primary/10 dark:shadow-none sm:p-6">
      <div className="flex items-start justify-between gap-4">
        <PersonName name="Maya Chen" detail="Software Engineer, L4 · Engineering" />
        <Badge variant="secondary">Example</Badge>
      </div>
      <p className="mt-6 text-sm text-muted-foreground">Yearly salary today</p>
      <p className="text-4xl font-semibold tracking-tight">$112,000</p>
      <p className="mt-6 flex items-center gap-2 text-sm font-medium">
        <History aria-hidden className="size-4 text-muted-foreground" />
        Salary history
      </p>
      <ol className="mt-2 divide-y text-sm">
        {EXAMPLE_HISTORY.map((entry) => (
          <li key={entry.date} className="flex items-center justify-between gap-4 py-3">
            <span>
              <span className="block font-medium">{entry.reason}</span>
              <span className="text-muted-foreground">{entry.date}</span>
            </span>
            <span className="text-right tabular-nums">
              <span className="block font-medium">{entry.amount}</span>
              <span className="text-primary">{entry.change}</span>
            </span>
          </li>
        ))}
      </ol>
    </figure>
  )
}
