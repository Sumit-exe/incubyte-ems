import { useQuery } from '@tanstack/react-query'
import { ArrowDownRight, ArrowUpRight, UserPlus } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Breakdown } from '@/components/dashboard/Breakdown'
import { PayrollTrend } from '@/components/dashboard/PayrollTrend'
import { LinkButton } from '@/components/LinkButton'
import { PersonName } from '@/components/PersonName'
import { Problem } from '@/components/Problem'
import { Card, CardAction, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { count, date, money, REASONS, shortDollars, wholeDollars } from '@/lib/format'
import type { Summary } from '@/lib/types'
import { useReference } from '@/lib/useReference'

export function Dashboard() {
  const summary = useQuery({ queryKey: ['summary'], queryFn: api.summary })
  const { countryName } = useReference()

  if (summary.error) return <Problem error={summary.error} />
  if (!summary.data) return <Loading />

  const { totals, byCountry, byDepartment, byLevel, history, lastYear, recentChanges, ratesAsOf } = summary.data
  if (totals.employees === 0 && recentChanges.length === 0) return <Empty />

  return (
    <div className="grid grid-cols-1 gap-4 md:gap-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold">Dashboard</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Active employees and their pay today, in US dollars at fixed rates from {date(ratesAsOf)}.
          </p>
        </div>
        <LinkButton to="/employees/new">
          <UserPlus aria-hidden />
          Hire employee
        </LinkButton>
      </div>

      <dl className="grid grid-cols-2 gap-3 md:gap-4 lg:grid-cols-4">
        <Figure label="Yearly payroll" value={shortDollars(totals.payrollUsd)}>
          <Growth before={history[0].payrollUsd} now={totals.payrollUsd} />
        </Figure>
        <Figure label="Employees" value={count(totals.employees)}>
          {count(lastYear.joined)} joined, {count(lastYear.departed)} left in 12 months
        </Figure>
        <Figure label="Median salary" value={totals.medianUsd === null ? '–' : wholeDollars(totals.medianUsd)}>
          Half earn more, half earn less
        </Figure>
        <Figure label="Raises given" value={count(lastYear.raises)}>
          In the last 12 months
        </Figure>
      </dl>

      {totals.employees > 0 && (
        <>
          <div className="grid gap-4 *:min-w-0 md:gap-6 lg:grid-cols-[1.7fr_1fr]">
            <PayrollTrend history={history} />
            <Breakdown
              title="Median salary by level"
              description="From junior (L1) to most senior (L5)"
              groups={byLevel}
              filter="level"
              measure="medianUsd"
            />
          </div>
          <div className="grid items-start gap-4 *:min-w-0 md:gap-6 lg:grid-cols-2">
            <Breakdown
              title="Payroll by country"
              description="Select a country to see its people"
              groups={byCountry}
              filter="country"
              measure="payrollUsd"
              nameOf={countryName}
            />
            <Breakdown
              title="Payroll by department"
              description="Select a department to see its people"
              groups={byDepartment}
              filter="department"
              measure="payrollUsd"
            />
          </div>
        </>
      )}

      <RecentChanges changes={recentChanges} />
    </div>
  )
}

/** A headline number, with a line of context below. */
function Figure({ label, value, children }: { label: string; value: string; children: ReactNode }) {
  return (
    <Card>
      <CardContent>
        <dt className="text-sm text-muted-foreground">{label}</dt>
        <dd className="mt-1 text-2xl font-semibold tracking-tight md:text-3xl">{value}</dd>
        <dd className="mt-1.5 text-xs text-muted-foreground">{children}</dd>
      </CardContent>
    </Card>
  )
}

/** Not coloured: a larger payroll is neither good nor bad in itself. */
function Growth({ before, now }: { before: number; now: number }) {
  if (before === 0) return 'Nobody was employed a year ago'
  const percent = ((now - before) / before) * 100
  const Icon = percent < 0 ? ArrowDownRight : ArrowUpRight
  return (
    <>
      <Icon aria-hidden className="mr-0.5 inline size-3.5 align-[-3px]" />
      <span className="font-medium text-foreground">
        {percent < 0 ? '−' : '+'}
        {Math.abs(percent).toFixed(1)}%
      </span>{' '}
      in 12 months
    </>
  )
}

function RecentChanges({ changes }: { changes: Summary['recentChanges'] }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Latest salary changes</CardTitle>
        <CardAction>
          <Link to="/employees" className="text-sm font-medium text-primary underline-offset-4 hover:underline">
            All employees
          </Link>
        </CardAction>
      </CardHeader>
      <CardContent>
        <ul className="grid gap-x-10 lg:grid-cols-2">
          {changes.map((change) => (
            <li
              key={`${change.employeeId}-${change.effectiveDate}-${change.annualAmount}`}
              className="flex items-center justify-between gap-4 border-t py-3 first:border-t-0 lg:nth-2:border-t-0"
            >
              <PersonName
                name={change.fullName}
                detail={`${REASONS[change.reason]}, from ${date(change.effectiveDate)}`}
              >
                <Link to={`/employees/${change.employeeId}`} className="font-medium hover:underline">
                  {change.fullName}
                </Link>
              </PersonName>
              <span className="shrink-0 font-medium tabular-nums">{money(change.annualAmount, change.currency)}</span>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}

/** The same shape as the page, so nothing jumps when the figures arrive. */
function Loading() {
  return (
    <div role="status" aria-label="Loading the dashboard" className="grid gap-4 md:gap-6">
      <Skeleton className="h-14 w-72" />
      <div className="grid grid-cols-2 gap-3 md:gap-4 lg:grid-cols-4">
        {[1, 2, 3, 4].map((tile) => (
          <Skeleton key={tile} className="h-28 rounded-xl" />
        ))}
      </div>
      <div className="grid gap-4 md:gap-6 lg:grid-cols-[1.7fr_1fr]">
        <Skeleton className="h-90 rounded-xl" />
        <Skeleton className="h-90 rounded-xl" />
      </div>
    </div>
  )
}

function Empty() {
  return (
    <div className="grid place-items-center gap-4 rounded-2xl border border-dashed bg-card px-6 py-20 text-center">
      <div>
        <h1 className="text-xl font-semibold">No employees yet</h1>
        <p className="mt-1 text-muted-foreground">Payroll figures appear here once you hire people.</p>
      </div>
      <LinkButton to="/employees/new">Hire the first employee</LinkButton>
    </div>
  )
}
