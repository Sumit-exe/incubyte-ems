import { useQuery } from '@tanstack/react-query'
import { Problem } from '@/components/Problem'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { api } from '@/lib/api'
import { money, people, toOptions } from '@/lib/format'
import type { RolePay } from '@/lib/types'
import { useAddressFilters } from '@/lib/useAddressFilters'
import { useReference } from '@/lib/useReference'
import { FilterSelect } from '@/components/FilterSelect'

const FIRST_COUNTRY = 'US'

/** What is usual for a job title and level in a country. */
export function RolePayView() {
  const { params, change } = useAddressFilters()
  const { countryOptions, countryName, levels } = useReference()
  const country = params.get('country') || FIRST_COUNTRY
  const pay = useQuery({ queryKey: ['insights', 'roles', country], queryFn: () => api.rolePay(country) })

  const titles = [...new Set(pay.data?.map((role) => role.jobTitle))]
  const asked = params.get('role') ?? ''
  const title = titles.includes(asked) ? asked : titles[0]

  return (
    <div className="grid grid-cols-1 gap-4">
      <p className="max-w-2xl text-sm text-pretty text-muted-foreground">
        What active employees earn today, before tax. The median is the middle salary: half earn more, half earn less.
      </p>
      <div className="grid gap-2 sm:grid-cols-2 md:flex">
        <FilterSelect
          label="Country"
          options={countryOptions}
          value={country}
          onChange={(value) => change({ country: value })}
        />
        {title && (
          <FilterSelect
            label="Job title"
            options={toOptions(titles)}
            value={title}
            onChange={(role) => change({ role })}
          />
        )}
      </div>

      <Problem error={pay.error} />
      {!pay.data && !pay.error && <Skeleton className="h-96" />}
      {pay.data && !title && (
        <p className="rounded-xl border border-dashed bg-card px-6 py-14 text-center text-sm text-muted-foreground">
          Nobody is employed in {countryName(country)} today.
        </p>
      )}
      {pay.data && title && (
        <>
          <Ranges
            title={title}
            country={countryName(country)}
            roles={pay.data.filter((role) => role.jobTitle === title)}
          />
          <Medians
            roles={pay.data}
            titles={titles}
            levels={levels}
            selected={title}
            country={countryName(country)}
            onSelect={(role) => change({ role })}
          />
        </>
      )}
    </div>
  )
}

/** Lowest to highest pay at each level, on one scale, with the median marked. */
function Ranges({ title, country, roles }: { title: string; country: string; roles: RolePay[] }) {
  // Levels can be paid in different currencies; one scale would then compare unlike amounts.
  const largest = (currency: string) =>
    Math.max(...roles.filter((role) => role.currency === currency).map((role) => role.maximum))

  return (
    <Card>
      <CardHeader>
        <CardTitle>
          {title}, {country}
        </CardTitle>
        <CardDescription>The bar runs from the lowest to the highest salary. The line marks the median.</CardDescription>
      </CardHeader>
      <CardContent>
        <ul className="grid gap-5">
          {roles.map((role) => {
            const at = (amount: number) => `${(amount / largest(role.currency)) * 100}%`
            return (
              <li key={role.level}>
                <div className="flex items-baseline justify-between gap-4">
                  <p>
                    <span className="font-medium">{role.level}</span>{' '}
                    <span className="text-muted-foreground">{people(role.employees)}</span>
                  </p>
                  <p className="font-semibold tabular-nums">{money(role.median, role.currency)}</p>
                </div>
                <div aria-hidden className="relative mt-2 h-3 border-b">
                  <span
                    className="absolute inset-y-0.5 min-w-1 rounded-sm bg-chart-1/35"
                    style={{ left: at(role.minimum), width: at(role.maximum - role.minimum) }}
                  />
                  <span
                    className="absolute inset-y-0 w-1 -translate-x-1/2 rounded-full bg-chart-1"
                    style={{ left: at(role.median) }}
                  />
                </div>
                <p className="mt-1.5 text-xs text-muted-foreground tabular-nums">
                  {money(role.minimum, role.currency)} to {money(role.maximum, role.currency)}
                </p>
              </li>
            )
          })}
        </ul>
      </CardContent>
    </Card>
  )
}

/** Every role at a glance. Too wide for a phone, where the job title is chosen above instead. */
function Medians({
  roles,
  titles,
  levels,
  selected,
  country,
  onSelect,
}: {
  roles: RolePay[]
  titles: string[]
  levels: string[]
  selected: string
  country: string
  onSelect: (title: string) => void
}) {
  const median = (title: string, level: string) => {
    const role = roles.find((one) => one.jobTitle === title && one.level === level)
    return role ? money(Math.round(role.median), role.currency) : '–'
  }
  return (
    <Card className="max-md:hidden">
      <CardHeader>
        <CardTitle>Median salary for every role</CardTitle>
        <CardDescription>{country}. Select a job title to see its range above.</CardDescription>
      </CardHeader>
      <CardContent>
        <Table aria-label="Median salary by job title and level">
          <TableHeader>
            <TableRow>
              <TableHead>Job title</TableHead>
              {levels.map((level) => (
                <TableHead key={level} className="text-right">
                  {level}
                </TableHead>
              ))}
            </TableRow>
          </TableHeader>
          <TableBody>
            {titles.map((title) => (
              <TableRow key={title} data-state={title === selected ? 'selected' : undefined}>
                <TableCell>
                  <Button
                    variant="link"
                    size="sm"
                    className="px-0"
                    aria-pressed={title === selected}
                    onClick={() => onSelect(title)}
                  >
                    {title}
                  </Button>
                </TableCell>
                {levels.map((level) => (
                  <TableCell key={level} className="text-right tabular-nums">
                    {median(title, level)}
                  </TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  )
}
