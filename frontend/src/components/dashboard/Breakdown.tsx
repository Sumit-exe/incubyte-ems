import { useState } from 'react'
import { Link } from 'react-router'
import { HelpLabel } from '@/components/HelpLabel'
import type { Help } from '@/components/HelpLabel'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { count, people, shortDollars, wholeDollars } from '@/lib/format'
import type { PayGroup } from '@/lib/types'

type Props = {
  title: string
  description: string
  help: Help
  groups: PayGroup[]
  /** The employee list's filter that each row opens. */
  filter: 'country' | 'department' | 'level'
  /** Each group's part of the payroll, or its median salary. */
  show: 'share' | 'median'
  nameOf?: (name: string) => string
}

/** Groups compared by one figure. Each opens the people behind it; the rest is in a table. */
export function Breakdown({ title, description, help, groups, filter, show, nameOf = (name) => name }: Props) {
  const [detailed, setDetailed] = useState(false)
  const payroll = groups.reduce((sum, group) => sum + group.payrollUsd, 0)
  const highest = Math.max(...groups.map((group) => group.medianUsd))

  const row = (group: PayGroup) => {
    if (show === 'median') {
      return {
        value: wholeDollars(group.medianUsd),
        length: group.medianUsd / highest,
        text: people(group.employees),
      }
    }
    const share = group.payrollUsd / payroll
    return {
      value: share < 0.01 ? 'under 1%' : `${Math.round(share * 100)}%`,
      length: share,
      text: `${shortDollars(group.payrollUsd)} a year for ${people(group.employees)}`,
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-1">
          {title}
          <HelpLabel title={title} {...help} />
        </CardTitle>
        <CardDescription>{description}</CardDescription>
        <CardAction>
          <Button variant="ghost" size="sm" aria-label={`${detailed ? 'Hide' : 'Show'} details: ${title}`} onClick={() => setDetailed(!detailed)}>
            {detailed ? 'Hide details' : 'Show details'}
          </Button>
        </CardAction>
      </CardHeader>
      <CardContent>
        {detailed ? (
          <Details title={title} groups={groups} nameOf={nameOf} />
        ) : (
          <ul className="-mx-2 grid">
            {groups.map((group) => {
              const { value, length, text } = row(group)
              return (
                <li key={group.name}>
                  <Link
                    to={`/employees?active=true&${filter}=${encodeURIComponent(group.name)}`}
                    className="block rounded-lg px-2 py-2 outline-none hover:bg-muted/60 focus-visible:ring-3 focus-visible:ring-ring/50"
                  >
                    <span className="flex justify-between gap-4 text-sm">
                      <span className="font-medium">{nameOf(group.name)}</span>
                      <span className="font-semibold text-primary tabular-nums">{value}</span>
                    </span>
                    {/* For a share, the full track is the whole payroll. */}
                    <span
                      aria-hidden
                      className={`mt-1.5 block h-2 overflow-hidden rounded-sm ${show === 'share' ? 'bg-muted' : ''}`}
                    >
                      <span className="block h-2 rounded-r-sm bg-chart-1" style={{ width: `${length * 100}%` }} />
                    </span>
                    <span className="mt-1.5 block text-xs text-muted-foreground">{text}</span>
                  </Link>
                </li>
              )
            })}
          </ul>
        )}
      </CardContent>
    </Card>
  )
}

function Details({ title, groups, nameOf }: { title: string; groups: PayGroup[]; nameOf: (name: string) => string }) {
  const amount = 'text-right tabular-nums'
  return (
    <Table aria-label={title}>
      <TableHeader>
        <TableRow>
          <TableHead>Name</TableHead>
          <TableHead className="text-right">People</TableHead>
          <TableHead className="text-right">Payroll</TableHead>
          <TableHead className="text-right">Lowest</TableHead>
          <TableHead className="text-right">Median</TableHead>
          <TableHead className="text-right">Highest</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {groups.map((group) => (
          <TableRow key={group.name}>
            <TableCell className="font-medium">{nameOf(group.name)}</TableCell>
            <TableCell className={amount}>{count(group.employees)}</TableCell>
            <TableCell className={amount}>{shortDollars(group.payrollUsd)}</TableCell>
            <TableCell className={amount}>{shortDollars(group.minUsd)}</TableCell>
            <TableCell className={amount}>{shortDollars(group.medianUsd)}</TableCell>
            <TableCell className={amount}>{shortDollars(group.maxUsd)}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}
