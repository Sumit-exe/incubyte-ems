import { useState } from 'react'
import type { KeyboardEvent, PointerEvent } from 'react'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { count, date, month, people, shortDollars, wholeDollars } from '@/lib/format'
import { niceScale } from '@/lib/scale'
import type { PayrollPoint } from '@/lib/types'

/** Yearly payroll month by month. Point at the chart, or use the arrow keys, to read each value. */
export function PayrollTrend({ history }: { history: PayrollPoint[] }) {
  const [asTable, setAsTable] = useState(false)
  return (
    <Card>
      <CardHeader>
        <CardTitle>Payroll over the last 12 months</CardTitle>
        <CardDescription>Yearly cost of everyone employed on that day</CardDescription>
        <CardAction>
          <Button variant="ghost" size="sm" onClick={() => setAsTable(!asTable)}>
            {asTable ? 'Show chart' : 'Show table'}
          </Button>
        </CardAction>
      </CardHeader>
      <CardContent>{asTable ? <HistoryTable history={history} /> : <Chart history={history} />}</CardContent>
    </Card>
  )
}

function Chart({ history }: { history: PayrollPoint[] }) {
  const [selected, setSelected] = useState<number>()
  const lines = niceScale(history.map((point) => point.payrollUsd))
  const bottom = lines[0]
  const range = lines[lines.length - 1] - bottom
  const last = history.length - 1

  // Positions are percentages, so the chart fits any width without measuring it.
  const x = (index: number) => (index / last) * 100
  const y = (value: number) => 100 - ((value - bottom) / range) * 100
  const path = history.map((point, index) => `${index === 0 ? 'M' : 'L'}${x(index)} ${y(point.payrollUsd)}`).join('')

  function pointAt(event: PointerEvent<HTMLDivElement>) {
    const box = event.currentTarget.getBoundingClientRect()
    const index = Math.round(((event.clientX - box.left) / box.width) * last)
    setSelected(Math.min(last, Math.max(0, index)))
  }

  function moveWithKeys(event: KeyboardEvent) {
    const step = { ArrowLeft: -1, ArrowRight: 1 }[event.key]
    if (!step) return
    event.preventDefault()
    setSelected(Math.min(last, Math.max(0, (selected ?? last) + step)))
  }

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
          aria-label="Payroll by month"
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
      <div aria-hidden className="mt-3 mr-2 ml-15 flex justify-between text-xs text-muted-foreground">
        {[0, last / 2, last].map((index) => (
          <span key={index}>{month(history[index].date)}</span>
        ))}
      </div>
    </div>
  )
}

function HistoryTable({ history }: { history: PayrollPoint[] }) {
  return (
    <div className="max-h-80 overflow-y-auto">
      <Table aria-label="Payroll by month">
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
              <TableCell className="text-right tabular-nums">{wholeDollars(point.payrollUsd)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}
