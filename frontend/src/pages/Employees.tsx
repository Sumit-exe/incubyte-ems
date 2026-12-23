import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { LinkButton } from '@/components/LinkButton'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { api } from '@/lib/api'
import { money, toOptions } from '@/lib/format'
import { useReference } from '@/lib/useReference'

const TYPING_PAUSE_MS = 300

/** Filters live in the address, so a view can be bookmarked and the back button works. */
export function Employees() {
  const [params, setParams] = useSearchParams()
  const { countryOptions, departments, levels, countryName } = useReference()
  const employees = useQuery({
    queryKey: ['employees', params.toString()],
    queryFn: () => api.employees(params),
    placeholderData: keepPreviousData,
  })

  function setFilter(name: string, value: string) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        if (value) next.set(name, value)
        else next.delete(name)
        if (name !== 'page') next.delete('page')
        return next
      },
      { replace: true },
    )
  }

  const filter = (label: string, name: string, options: { value: string; label: string }[]) => (
    <NativeSelect aria-label={label} value={params.get(name) ?? ''} onChange={(e) => setFilter(name, e.target.value)}>
      <NativeSelectOption value="">{label}: all</NativeSelectOption>
      {options.map((option) => (
        <NativeSelectOption key={option.value} value={option.value}>
          {option.label}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  )

  const data = employees.data
  const lastPage = data ? Math.max(0, Math.ceil(data.total / data.size) - 1) : 0

  return (
    <div className="grid grid-cols-1 gap-5">
      <div className="flex items-center justify-between gap-4">
        <h1 className="text-2xl font-semibold">Employees</h1>
        <LinkButton to="/employees/new">
          Add employee
        </LinkButton>
      </div>

      <div className="flex flex-wrap gap-2">
        <SearchBox value={params.get('search') ?? ''} onChange={(value) => setFilter('search', value)} />
        {filter('Country', 'country', countryOptions)}
        {filter('Department', 'department', toOptions(departments))}
        {filter('Level', 'level', toOptions(levels))}
        {filter('Status', 'active', [
          { value: 'true', label: 'Active' },
          { value: 'false', label: 'Left' },
        ])}
        <NativeSelect
          aria-label="Sort"
          value={params.get('sort') ?? 'name'}
          onChange={(e) => setFilter('sort', e.target.value)}
        >
          <NativeSelectOption value="name">Sort by name</NativeSelectOption>
          <NativeSelectOption value="code">Sort by code</NativeSelectOption>
          <NativeSelectOption value="department">Sort by department</NativeSelectOption>
          <NativeSelectOption value="hireDate">Sort by hire date</NativeSelectOption>
        </NativeSelect>
      </div>

      <Problem error={employees.error} />
      {!data && !employees.error && <Skeleton className="h-80" />}
      {data && (
        <>
          <div className="rounded-xl border bg-background">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Job</TableHead>
                  <TableHead>Department</TableHead>
                  <TableHead>Country</TableHead>
                  <TableHead className="text-right">Yearly salary</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {data.items.map((employee) => (
                  <TableRow key={employee.id}>
                    <TableCell>
                      <Link to={`/employees/${employee.id}`} className="font-medium hover:underline">
                        {employee.fullName}
                      </Link>{' '}
                      {!employee.active && <Badge variant="secondary">Left</Badge>}
                      <div className="text-xs text-muted-foreground">{employee.employeeCode}</div>
                    </TableCell>
                    <TableCell>
                      {employee.jobTitle} <span className="text-muted-foreground">{employee.level}</span>
                    </TableCell>
                    <TableCell>{employee.department}</TableCell>
                    <TableCell>{countryName(employee.countryCode)}</TableCell>
                    <TableCell className="text-right tabular-nums">
                      {employee.annualAmount !== null && employee.currency
                        ? money(employee.annualAmount, employee.currency)
                        : 'Not started'}
                    </TableCell>
                  </TableRow>
                ))}
                {data.items.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="py-12 text-center text-muted-foreground">
                      No employees match.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </div>

          <div className="flex items-center justify-between gap-4 text-sm text-muted-foreground">
            <span>
              {data.total === 0
                ? '0 employees'
                : `${(data.page * data.size + 1).toLocaleString('en-US')} to ${(
                    data.page * data.size +
                    data.items.length
                  ).toLocaleString('en-US')} of ${data.total.toLocaleString('en-US')}`}
            </span>
            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={data.page === 0}
                onClick={() => setFilter('page', String(data.page - 1))}
              >
                Previous
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={data.page >= lastPage}
                onClick={() => setFilter('page', String(data.page + 1))}
              >
                Next
              </Button>
            </div>
          </div>
        </>
      )}
    </div>
  )
}

/** Waits for a pause in typing before searching. */
function SearchBox({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  const [text, setText] = useState(value)

  useEffect(() => {
    if (text === value) return
    const timer = setTimeout(() => onChange(text), TYPING_PAUSE_MS)
    return () => clearTimeout(timer)
  }, [text, value, onChange])

  return (
    <Input
      type="search"
      aria-label="Search employees"
      placeholder="Search name, email or code"
      className="w-64"
      value={text}
      onChange={(event) => setText(event.target.value)}
    />
  )
}
