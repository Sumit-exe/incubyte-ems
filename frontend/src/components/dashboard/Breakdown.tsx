import { Link } from 'react-router'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { people, shortDollars, wholeDollars } from '@/lib/format'
import type { PayGroup } from '@/lib/types'

type Props = {
  title: string
  description: string
  groups: PayGroup[]
  /** The employee list's filter that each row opens. */
  filter: 'country' | 'department' | 'level'
  measure: 'payrollUsd' | 'medianUsd'
  nameOf?: (name: string) => string
}

/** Groups compared by one figure, with the other figures as text. Each opens the people behind it. */
export function Breakdown({ title, description, groups, filter, measure, nameOf = (name) => name }: Props) {
  const largest = Math.max(...groups.map((group) => group[measure]))
  const all = groups.reduce((sum, group) => sum + group.payrollUsd, 0)
  const detail = (group: PayGroup) =>
    measure === 'medianUsd'
      ? `${wholeDollars(group.minUsd)} to ${wholeDollars(group.maxUsd)}`
      : `${Math.round((group.payrollUsd / all) * 100)}% of payroll · median ${wholeDollars(group.medianUsd)}, from ${shortDollars(group.minUsd)} to ${shortDollars(group.maxUsd)}`

  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent>
        <ul className="-mx-2 grid">
          {groups.map((group) => (
            <li key={group.name}>
              <Link
                to={`/employees?active=true&${filter}=${encodeURIComponent(group.name)}`}
                className="block rounded-lg px-2 py-2 outline-none hover:bg-muted/60 focus-visible:ring-3 focus-visible:ring-ring/50"
              >
                <span className="flex justify-between gap-4 text-sm">
                  <span className="font-medium">{nameOf(group.name)}</span>
                  <span className="tabular-nums">{wholeDollars(group[measure])}</span>
                </span>
                <span aria-hidden className="mt-1.5 block h-2">
                  <span
                    className="block h-2 rounded-r-sm bg-chart-1"
                    style={{ width: `${(group[measure] / largest) * 100}%` }}
                  />
                </span>
                <span className="mt-1.5 block text-xs text-muted-foreground">
                  {people(group.employees)} · {detail(group)}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}
