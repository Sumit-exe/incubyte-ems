import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Problem } from '@/components/Problem'
import { LinkButton } from '@/components/LinkButton'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { date, money, REASONS, wholeDollars } from '@/lib/format'
import type { PayGroup } from '@/lib/types'
import { useReference } from '@/lib/useReference'

export function Dashboard() {
  const summary = useQuery({ queryKey: ['summary'], queryFn: api.summary })
  const { countryName } = useReference()

  if (summary.error) return <Problem error={summary.error} />
  if (!summary.data) return <Skeleton className="h-96" />

  const { totals, byCountry, byDepartment, recentChanges, ratesAsOf } = summary.data
  if (totals.employees === 0 && recentChanges.length === 0) return <Empty />

  return (
    <div className="grid grid-cols-1 gap-6">
      <div>
        <h1 className="text-2xl font-semibold">Dashboard</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Active employees and their pay today, in US dollars at fixed rates from {date(ratesAsOf)}.
        </p>
      </div>

      <dl className="grid grid-cols-2 gap-3 *:first:col-span-2 sm:grid-cols-3 sm:gap-4 sm:*:first:col-span-1">
        <Figure label="Yearly payroll">{wholeDollars(totals.payrollUsd)}</Figure>
        <Figure label="Median salary">{totals.medianUsd === null ? '–' : wholeDollars(totals.medianUsd)}</Figure>
        <Figure label="Employees">{totals.employees.toLocaleString('en-US')}</Figure>
      </dl>

      <div className="grid gap-6 lg:grid-cols-2">
        <Breakdown title="Payroll by country" groups={byCountry} filter="country" nameOf={countryName} />
        <Breakdown title="Payroll by department" groups={byDepartment} filter="department" nameOf={(name) => name} />
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Latest salary changes</CardTitle>
        </CardHeader>
        <CardContent>
          <ul className="divide-y">
            {recentChanges.map((change) => (
              <li
                key={`${change.employeeId}-${change.effectiveDate}-${change.annualAmount}`}
                className="flex flex-wrap justify-between gap-x-6 py-2.5"
              >
                <span>
                  <Link to={`/employees/${change.employeeId}`} className="font-medium hover:underline">
                    {change.fullName}
                  </Link>
                  <span className="text-muted-foreground">
                    {' '}
                    · {REASONS[change.reason]}, from {date(change.effectiveDate)}
                  </span>
                </span>
                <span className="tabular-nums">{money(change.annualAmount, change.currency)}</span>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  )
}

function Figure({ label, children }: { label: string; children: ReactNode }) {
  return (
    <Card>
      <CardContent>
        <dt className="text-sm text-muted-foreground">{label}</dt>
        <dd className="mt-1 text-xl font-semibold tabular-nums sm:text-2xl">{children}</dd>
      </CardContent>
    </Card>
  )
}

function Breakdown({
  title,
  groups,
  filter,
  nameOf,
}: {
  title: string
  groups: PayGroup[]
  filter: string
  nameOf: (name: string) => string
}) {
  const largest = Math.max(...groups.map((group) => group.payrollUsd))
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
      </CardHeader>
      <CardContent>
        <ul className="grid gap-4">
          {groups.map((group) => (
            <li key={group.name}>
              <div className="flex justify-between gap-4 text-sm">
                <Link
                  to={`/employees?active=true&${filter}=${encodeURIComponent(group.name)}`}
                  className="font-medium hover:underline"
                >
                  {nameOf(group.name)}
                </Link>
                <span className="tabular-nums">{wholeDollars(group.payrollUsd)}</span>
              </div>
              <div className="mt-1.5 h-2 rounded-full bg-muted" aria-hidden>
                <div
                  className="h-2 rounded-full bg-chart-1"
                  style={{ width: `${(group.payrollUsd / largest) * 100}%` }}
                />
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                {group.employees.toLocaleString('en-US')} {group.employees === 1 ? 'person' : 'people'}, median{' '}
                {wholeDollars(group.medianUsd)}
              </p>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}

function Empty() {
  return (
    <div className="grid place-items-center gap-4 rounded-2xl border border-dashed bg-background px-6 py-20 text-center">
      <div>
        <h1 className="text-xl font-semibold">No employees yet</h1>
        <p className="mt-1 text-muted-foreground">Payroll figures appear here once you hire people.</p>
      </div>
      <LinkButton to="/employees/new">Hire the first employee</LinkButton>
    </div>
  )
}
