import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import type { KeyboardEvent, PointerEvent } from 'react'
import { HelpLabel } from '@/components/HelpLabel'
import { Problem } from '@/components/Problem'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { api } from '@/lib/api'
import { count, date, month, people, shortDollars, wholeDollars } from '@/lib/format'
import { DEFAULT_MONTHS, monthsBefore, problemWith } from '@/lib/period'
import type { Period } from '@/lib/period'
import { today } from '@/lib/salary'
import { niceScale } from '@/lib/scale'
import type { PayrollPoint } from '@/lib/types'
import { useAddressFilters } from '@/lib/useAddressFilters'

const CHOICES = [
  { value: '3', label: 'Last 3 months' },
  { value: '6', label: 'Last 6 months' },
  { value: '12', label: 'Last 12 months' },
  { value: '24', label: 'Last 2 years' },
  { value: '60', label: 'Last 5 years' },
  { value: 'custom', label: 'Custom dates' },
]

/**
 * Yearly payroll through time. Point at the chart, or use the arrow keys, to read each value.
 *
 * @param history the last 12 months, which arrive with the dashboard; other periods are asked for
 */
export function PayrollTrend({ history }: { history: PayrollPoint[] }) {
  const { params, change } = useAddressFilters()
  const [asTable, setAsTable] = useState(false)

  const custom = { from: params.get('from') ?? '', to: params.get('to') ?? '' }
  const isCustom = problemWith(custom) === undefined
  const asked = params.get('months') ?? ''
  const months = CHOICES.some(({ value }) => value === asked && value !== 'custom') ? asked : DEFAULT_MONTHS
  const isDefault = !isCustom && months === DEFAULT_MONTHS
  const period = isCustom ? custom : { from: monthsBefore(today(), Number(months)), to: today() }

  const other = useQuery({
    queryKey: ['payroll', period.from, period.to],
    queryFn: () => api.payroll(period),
    enabled: !isDefault,
    placeholderData: (previous) => previous ?? history,
  })
  const points = isDefault ? history : other.data

  function choose(value: string) {
    if (value === 'custom') change({ months: '', ...period })
    else change({ months: value === DEFAULT_MONTHS ? '' : value, from: '', to: '' })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-1">
          Payroll over time
          <HelpLabel
            title="Payroll over time"
            about="How the yearly cost of all salaries has grown or shrunk."
            calculation="For each day shown, the yearly salary of everyone employed on that day, added up. Today's fixed rates to US dollars are used throughout, so a change is never due to exchange rates."
          />
        </CardTitle>
        <CardDescription>
          {date(period.from)} to {date(period.to)}
        </CardDescription>
        <CardAction>
          <Button variant="ghost" size="sm" onClick={() => setAsTable(!asTable)}>
            {asTable ? 'Show chart' : 'Show table'}
          </Button>
        </CardAction>
      </CardHeader>
      <CardContent className="grid grid-cols-1 gap-4">
        <div className="flex flex-wrap items-start gap-2">
          <NativeSelect
            aria-label="Period"
            size="sm"
            value={isCustom ? 'custom' : months}
            onChange={(event) => choose(event.target.value)}
          >
            {CHOICES.map(({ value, label }) => (
              <NativeSelectOption key={value} value={value}>
                {label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          {isCustom && <CustomDates period={custom} onChange={change} />}
        </div>
        <Problem error={isDefault ? null : other.error} />
        {points && (
          <div className={!isDefault && other.isPlaceholderData ? 'opacity-50' : undefined}>
            {asTable ? <HistoryTable history={points} /> : <Chart key={points[0].date} history={points} />}
          </div>
        )}
      </CardContent>
    </Card>
  )
}

/** Applies a period once it makes sense, and until then says why not. */
function CustomDates({ period, onChange }: { period: Period; onChange: (period: Period) => void }) {
  const [draft, setDraft] = useState(period)
  const problem = problemWith(draft)

  function edit(changed: Partial<Period>) {
    const next = { ...draft, ...changed }
    setDraft(next)
    if (!problemWith(next)) onChange(next)
  }

  const input = (name: keyof Period, label: string) => (
    <label className="flex items-center gap-1.5 text-sm text-muted-foreground max-md:w-full">
      <span className="max-md:w-10">{label}</span>
      <Input
        type="date"
        className="w-auto text-foreground max-md:flex-1"
        value={draft[name]}
        max={today()}
        aria-invalid={problem ? true : undefined}
        onChange={(event) => edit({ [name]: event.target.value })}
      />
    </label>
  )
  return (
    <>
      {input('from', 'From')}
      {input('to', 'To')}
      {problem && (
        <p role="alert" className="w-full text-sm text-destructive">
          {problem}
        </p>
      )}
    </>
  )
}

function Chart({ history }: { history: PayrollPoint[] }) {
  const [selected, setSelected] = useState<number>()
  const lines = niceScale(history.map((point) => point.payrollUsd))
  const bottom = lines[0]
  const range = lines[lines.length - 1] - bottom
  const last = history.length - 1

  // Positions are percentages, so the chart fits any width without measuring it.
  // They follow the dates, because the first step of a custom period can be shorter.
  const times = history.map((point) => Date.parse(point.date))
  const x = (index: number) => ((times[index] - times[0]) / (times[last] - times[0])) * 100
  const y = (value: number) => 100 - ((value - bottom) / range) * 100
  const path = history.map((point, index) => `${index === 0 ? 'M' : 'L'}${x(index)} ${y(point.payrollUsd)}`).join('')

  function pointAt(event: PointerEvent<HTMLDivElement>) {
    const box = event.currentTarget.getBoundingClientRect()
    const position = ((event.clientX - box.left) / box.width) * 100
    const distance = (index: number) => Math.abs(x(index) - position)
    setSelected(history.reduce((nearest, _, index) => (distance(index) < distance(nearest) ? index : nearest), 0))
  }

  function moveWithKeys(event: KeyboardEvent) {
    const step = { ArrowLeft: -1, ArrowRight: 1 }[event.key]
    if (!step) return
    event.preventDefault()
    setSelected(Math.min(last, Math.max(0, (selected ?? last) + step)))
  }

  const middle = Math.round(last / 2)
  const isShort = times[last] - times[0] < 200 * 24 * 60 * 60 * 1000
  const label = (index: number) => (isShort ? date : month)(history[index].date)
  const shown = selected ?? last
  const point = history[shown]
  return (
    <div className="pt-2">
      <div className="flex gap-3">
        <div aria-hidden className="relative h-56 lg:h-72 w-12 shrink-0 text-right text-xs text-muted-foreground tabular-nums">
          {lines.map((line) => (
            <span key={line} className="absolute right-0 -translate-y-1/2" style={{ top: `${y(line)}%` }}>
              {shortDollars(line)}
            </span>
          ))}
        </div>
        <div
          role="slider"
          tabIndex={0}
          aria-label="Payroll over time"
          aria-valuemin={0}
          aria-valuemax={last}
          aria-valuenow={shown}
          aria-valuetext={`${date(point.date)}: ${wholeDollars(point.payrollUsd)}, ${people(point.employees)}`}
          className="relative mr-2 h-56 lg:h-72 min-w-0 flex-1 touch-pan-y rounded-sm outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
          onPointerMove={pointAt}
          onPointerDown={pointAt}
          onPointerLeave={() => setSelected(undefined)}
          onKeyDown={moveWithKeys}
          onFocus={() => setSelected((current) => current ?? last)}
          onBlur={() => setSelected(undefined)}
        >
          {lines.map((line) => (
            <div key={line} className="absolute inset-x-0 border-t" style={{ top: `${y(line)}%` }} />
          ))}
          <svg viewBox="0 0 100 100" preserveAspectRatio="none" className="absolute inset-0 size-full overflow-visible">
            <path
              d={path}
              fill="none"
              className="stroke-chart-1"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
              vectorEffect="non-scaling-stroke"
            />
          </svg>
          {selected !== undefined && (
            <div className="absolute inset-y-0 border-l border-muted-foreground/60" style={{ left: `${x(shown)}%` }} />
          )}
          <span
            className="absolute size-2.5 -translate-1/2 rounded-full bg-chart-1 ring-2 ring-card"
            style={{ left: `${x(shown)}%`, top: `${y(point.payrollUsd)}%` }}
          />
          {selected !== undefined && (
            <div
              className="pointer-events-none absolute top-0 z-10 rounded-lg bg-popover px-3 py-2 text-xs whitespace-nowrap text-popover-foreground shadow-md ring-1 ring-foreground/10"
              style={shown > last / 2 ? { right: `calc(${100 - x(shown)}% + 12px)` } : { left: `calc(${x(shown)}% + 12px)` }}
            >
              <p className="text-sm font-semibold">{wholeDollars(point.payrollUsd)}</p>
              <p className="mt-0.5 text-muted-foreground">
                {date(point.date)} · {people(point.employees)}
              </p>
            </div>
          )}
        </div>
      </div>
      <div aria-hidden className="relative mt-3 mr-2 ml-15 h-4 text-xs whitespace-nowrap text-muted-foreground">
        <span className="absolute left-0">{label(0)}</span>
        {last > 1 && (
          <span className="absolute -translate-x-1/2" style={{ left: `${x(middle)}%` }}>
            {label(middle)}
          </span>
        )}
        <span className="absolute right-0">{label(last)}</span>
      </div>
    </div>
  )
}

function HistoryTable({ history }: { history: PayrollPoint[] }) {
  return (
    <div className="max-h-80 overflow-y-auto">
      <Table aria-label="Payroll over time">
        <TableHeader>
          <TableRow>
            <TableHead>Date</TableHead>
            <TableHead className="text-right">Employees</TableHead>
            <TableHead className="text-right">Yearly payroll</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {history.toReversed().map((point) => (
            <TableRow key={point.date}>
              <TableCell>{date(point.date)}</TableCell>
              <TableCell className="text-right tabular-nums">{count(point.employees)}</TableCell>
              <TableCell className="text-right text-primary tabular-nums">{wholeDollars(point.payrollUsd)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}
