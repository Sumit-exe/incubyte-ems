import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import type { ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { DataTable } from '@/components/DataTable'
import type { Column } from '@/components/DataTable'
import { CorrectDialog } from '@/components/person/CorrectDialog'
import { PersonMenu } from '@/components/person/PersonMenu'
import { RaiseDialog } from '@/components/person/RaiseDialog'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { date, money, REASONS } from '@/lib/format'
import { employedText, statusOf } from '@/lib/person'
import { changeFromPrevious } from '@/lib/salary'
import type { SalaryEntry } from '@/lib/types'
import { useReference } from '@/lib/useReference'
import { cn } from '@/lib/utils'

const STATES: Record<SalaryEntry['state'], string> = {
  CURRENT: 'Current',
  SCHEDULED: 'Scheduled',
  REPLACED: 'Corrected',
  PAST: '',
}

export function EmployeePage() {
  const { id = '' } = useParams()
  const { countryName } = useReference()
  const [raising, setRaising] = useState(false)
  const [correcting, setCorrecting] = useState<SalaryEntry | null>(null)
  const employee = useQuery({ queryKey: ['employee', id], queryFn: () => api.employee(id) })
  const salaries = useQuery({ queryKey: ['salaries', id], queryFn: () => api.salaries(id) })

  if (employee.error) return <Problem error={employee.error} />
  if (!employee.data) return <Skeleton className="h-96" />
  const person = employee.data
  const status = statusOf(person)
  const history = salaries.data ?? []

  const amount = (entry: SalaryEntry) => (
    <span className={cn('tabular-nums', entry.state === 'REPLACED' && 'text-muted-foreground line-through')}>
      {money(entry.annualAmount, entry.currency)}
    </span>
  )
  const state = (entry: SalaryEntry) =>
    STATES[entry.state] && (
      <Badge variant={entry.state === 'CURRENT' ? 'default' : 'secondary'}>{STATES[entry.state]}</Badge>
    )
  const correct = (entry: SalaryEntry) =>
    entry.state !== 'REPLACED' && (
      <Button
        variant="outline"
        size="sm"
        aria-label={`Correct the salary from ${date(entry.effectiveDate)}`}
        onClick={() => setCorrecting(entry)}
      >
        Correct
      </Button>
    )

  const columns: Column<SalaryEntry>[] = [
    {
      header: 'From',
      cell: (entry) => (
        <span className="flex items-center gap-2">
          {date(entry.effectiveDate)} {state(entry)}
        </span>
      ),
    },
    { header: 'Reason', cell: (entry) => REASONS[entry.reason] },
    { header: 'Changed by', cell: (entry) => entry.createdBy ?? '–', className: 'max-lg:hidden' },
    { header: 'Change', cell: (entry) => <Change history={history} entry={entry} />, className: 'text-right' },
    { header: 'Yearly salary', cell: amount, className: 'text-right font-medium' },
    { header: 'Actions', hideHeader: true, cell: correct, className: 'w-0 text-right' },
  ]

  return (
    <div className="grid grid-cols-1 gap-6">
      <div>
        <Link to="/employees" className="text-sm text-muted-foreground hover:text-foreground hover:underline">
          Employees
        </Link>
        <div className="mt-2 flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0">
            <h1 className="flex flex-wrap items-center gap-x-3 gap-y-1 text-2xl font-semibold">
              {person.fullName}
              {status && <Badge variant="secondary">{status}</Badge>}
            </h1>
            <p className="mt-1 text-muted-foreground">
              {person.jobTitle}, {person.level} · {person.department} · {countryName(person.countryCode)}
            </p>
          </div>
          <div className="flex items-center gap-2 max-md:w-full">
            {person.active && (
              <Button className="max-md:flex-1" onClick={() => setRaising(true)}>
                Give raise
              </Button>
            )}
            <PersonMenu person={person} />
          </div>
        </div>
      </div>

      <dl className="grid grid-cols-2 gap-x-6 gap-y-4 rounded-xl border bg-background p-4 shadow-xs md:p-6 lg:grid-cols-[1fr_1fr_1.7fr_1.4fr]">
        <Detail label="Yearly salary today">
          {person.annualAmount !== null && person.currency
            ? money(person.annualAmount, person.currency)
            : 'Not started yet'}
        </Detail>
        <Detail label="Employee code">{person.employeeCode}</Detail>
        <Detail label="Email" className="max-lg:col-span-2">
          {person.email}
        </Detail>
        <Detail label="Employed" className="max-lg:col-span-2">
          {employedText(person)}
        </Detail>
      </dl>

      <section>
        <h2 className="mb-3 text-lg font-semibold">Salary history</h2>
        <Problem error={salaries.error} />
        {!salaries.data && !salaries.error && <Skeleton className="h-40" />}
        {salaries.data && (
          <DataTable
            label="Salary history"
            columns={columns}
            rows={history}
            rowKey={(entry) => entry.id}
            empty="No salary entries."
            card={(entry) => (
              <div className="grid gap-2">
                <div className="flex items-center justify-between gap-3">
                  <span className="text-base font-semibold">{amount(entry)}</span>
                  {state(entry)}
                </div>
                <p>
                  {REASONS[entry.reason]}, from {date(entry.effectiveDate)}{' '}
                  <Change history={history} entry={entry} />
                </p>
                <div className="flex items-center justify-between gap-3 text-muted-foreground">
                  <span className="truncate">by {entry.createdBy ?? 'unknown'}</span>
                  {correct(entry)}
                </div>
              </div>
            )}
          />
        )}
      </section>

      {raising && <RaiseDialog person={person} onClose={() => setRaising(false)} />}
      {correcting && <CorrectDialog person={person} entry={correcting} onClose={() => setCorrecting(null)} />}
    </div>
  )
}

function Detail({ label, className, children }: { label: string; className?: string; children: ReactNode }) {
  return (
    <div className={cn('min-w-0', className)}>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 font-medium break-words">{children}</dd>
    </div>
  )
}

function Change({ history, entry }: { history: SalaryEntry[]; entry: SalaryEntry }) {
  const change = changeFromPrevious(history, entry)
  if (change === undefined) return null
  return (
    <span className={cn('tabular-nums', change < 0 ? 'text-destructive' : 'text-primary')}>
      {change > 0 ? '+' : ''}
      {change.toFixed(1)}%
    </span>
  )
}
