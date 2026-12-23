import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import { Download, Search, SlidersHorizontal, UserPlus, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { DataTable } from '@/components/DataTable'
import type { Column } from '@/components/DataTable'
import { LinkButton } from '@/components/LinkButton'
import { Pagination } from '@/components/Pagination'
import { PersonMenu } from '@/components/person/PersonMenu'
import { PersonName } from '@/components/PersonName'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { saveFile } from '@/lib/download'
import { date, money, people, toOptions } from '@/lib/format'
import { notify } from '@/lib/notify'
import { statusOf } from '@/lib/person'
import { today } from '@/lib/salary'
import type { Employee } from '@/lib/types'
import { useIsPhone } from '@/lib/useIsPhone'
import { useReference } from '@/lib/useReference'

const TYPING_PAUSE_MS = 300

type Option = { value: string; label: string }
type Filter = { name: string; label: string; options: Option[] }

/** On phones there are no column headers to sort by. */
const SORTS: Option[] = [
  { value: 'name', label: 'Name, A to Z' },
  { value: 'name-desc', label: 'Name, Z to A' },
  { value: 'hireDate-desc', label: 'Newest first' },
  { value: 'hireDate', label: 'Longest serving first' },
  { value: 'department', label: 'Department' },
  { value: 'code', label: 'Employee code' },
]

/** Filters live in the address, so a view can be bookmarked and the back button works. */
export function Employees() {
  const [params, setParams] = useSearchParams()
  const { countryOptions, departments, levels, countryName } = useReference()
  const isPhone = useIsPhone()
  const employees = useQuery({
    queryKey: ['employees', params.toString()],
    queryFn: () => api.employees(params),
    placeholderData: keepPreviousData,
  })

  const exporting = useMutation({
    mutationFn: () => api.exportEmployees(params),
    onSuccess: (file) => {
      saveFile(file, `employees-${today()}.csv`)
      notify.success('Employees exported')
    },
  })

  /** An empty value removes the setting. Anything but a page change returns to the first page. */
  function change(settings: Record<string, string>) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        next.delete('page')
        for (const [name, value] of Object.entries(settings)) {
          if (value) next.set(name, value)
          else next.delete(name)
        }
        return next
      },
      { replace: true },
    )
  }

  function goToPage(page: number) {
    change({ page: page === 0 ? '' : String(page) })
    window.scrollTo({ top: 0 })
  }

  const filters: Filter[] = [
    { name: 'country', label: 'Country', options: countryOptions },
    { name: 'department', label: 'Department', options: toOptions(departments) },
    { name: 'level', label: 'Level', options: toOptions(levels) },
    {
      name: 'active',
      label: 'Status',
      options: [
        { value: 'true', label: 'Active' },
        { value: 'false', label: 'Left' },
      ],
    },
  ]
  const used = filters.filter((filter) => params.get(filter.name))
  const clearFilters = () => change(Object.fromEntries(filters.map((filter) => [filter.name, ''])))

  const sort = {
    by: params.get('sort') ?? 'name',
    descending: params.get('descending') === 'true',
    onChange: (by: string, descending: boolean) =>
      change({ sort: by === 'name' ? '' : by, descending: descending ? 'true' : '' }),
  }

  const select = (filter: Filter) => (
    <NativeSelect
      key={filter.name}
      aria-label={filter.label}
      className="max-md:w-full"
      value={params.get(filter.name) ?? ''}
      onChange={(event) => change({ [filter.name]: event.target.value })}
    >
      <NativeSelectOption value="">{filter.label}: all</NativeSelectOption>
      {filter.options.map((option) => (
        <NativeSelectOption key={option.value} value={option.value}>
          {option.label}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  )

  const name = (person: Employee) => (
    <PersonName name={person.fullName} detail={person.employeeCode}>
      <Link to={`/employees/${person.id}`} className="font-medium hover:underline">
        {person.fullName}
      </Link>
      <Status person={person} />
    </PersonName>
  )

  const columns: Column<Employee>[] = [
    { header: 'Name', sort: 'name', cell: name },
    {
      header: 'Job',
      cell: (person) => (
        <>
          {person.jobTitle} <span className="text-muted-foreground">{person.level}</span>
        </>
      ),
    },
    { header: 'Department', sort: 'department', cell: (person) => person.department, className: 'max-lg:hidden' },
    { header: 'Country', cell: (person) => countryName(person.countryCode), className: 'max-lg:hidden' },
    { header: 'Hired', sort: 'hireDate', cell: (person) => date(person.hireDate), className: 'max-lg:hidden' },
    { header: 'Yearly salary', cell: salary, className: 'text-right font-medium tabular-nums' },
    {
      header: 'Actions',
      hideHeader: true,
      cell: (person) => <PersonMenu person={person} />,
      className: 'w-0 pl-0! text-right',
    },
  ]

  const data = employees.data
  const total = data?.total ?? 0

  return (
    <div className="grid grid-cols-1 gap-4 md:gap-5">
      <div className="flex items-center justify-between gap-4">
        <h1 className="text-2xl font-semibold">Employees</h1>
        <div className="flex gap-2">
          <Button
            variant="outline"
            disabled={total === 0 || exporting.isPending}
            title={`Download ${people(total)} as a CSV file`}
            onClick={() => exporting.mutate()}
          >
            <Download aria-hidden />
            {exporting.isPending ? 'Exporting…' : isPhone ? 'CSV' : 'Export CSV'}
          </Button>
          <LinkButton to="/employees/new">
            <UserPlus aria-hidden />
            {isPhone ? 'Hire' : 'Hire employee'}
          </LinkButton>
        </div>
      </div>

      <div className="flex gap-2 md:flex-wrap">
        <SearchBox value={params.get('search') ?? ''} onChange={(value) => change({ search: value })} />
        {isPhone ? (
          <PhoneFilters
            used={used.length}
            total={total}
            onClear={clearFilters}
            sort={
              <NativeSelect
                aria-label="Sort"
                className="w-full"
                value={sort.by + (sort.descending ? '-desc' : '')}
                onChange={(event) => {
                  const [by, order] = event.target.value.split('-')
                  sort.onChange(by, order === 'desc')
                }}
              >
                {SORTS.map((option) => (
                  <NativeSelectOption key={option.value} value={option.value}>
                    {option.label}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            }
          >
            {filters.map(select)}
          </PhoneFilters>
        ) : (
          <>
            {filters.map(select)}
            {used.length > 0 && (
              <Button variant="ghost" onClick={clearFilters}>
                Clear filters
              </Button>
            )}
          </>
        )}
      </div>

      {isPhone && used.length > 0 && (
        <ul aria-label="Filters in use" className="flex flex-wrap gap-2">
          {used.map((filter) => {
            const value = params.get(filter.name)
            const label = filter.options.find((option) => option.value === value)?.label ?? value
            return (
              <li key={filter.name}>
                <button
                  type="button"
                  aria-label={`Remove filter ${label}`}
                  className="flex h-9 items-center gap-1.5 rounded-full bg-primary/10 px-3 text-sm font-medium text-primary"
                  onClick={() => change({ [filter.name]: '' })}
                >
                  {label}
                  <X aria-hidden className="size-3.5" />
                </button>
              </li>
            )
          })}
        </ul>
      )}

      <Problem error={employees.error} />
      {!data && !employees.error && <Skeleton className="h-96" />}
      {data && (
        <>
          <DataTable
            label="Employees"
            columns={columns}
            rows={data.items}
            rowKey={(person) => person.id}
            sort={sort}
            updating={employees.isPlaceholderData}
            empty="No employees match. Try fewer filters or a different search."
            card={(person) => (
              <>
                <div className="flex items-start justify-between gap-2">
                  {name(person)}
                  <PersonMenu person={person} />
                </div>
                <div className="mt-3 flex items-end justify-between gap-4 border-t pt-3">
                  <div className="min-w-0 text-muted-foreground">
                    <p>
                      {person.jobTitle}, {person.level}
                    </p>
                    <p>
                      {person.department} · {countryName(person.countryCode)}
                    </p>
                  </div>
                  <p className="shrink-0 text-base font-semibold tabular-nums">{salary(person)}</p>
                </div>
              </>
            )}
          />
          <Pagination
            page={data.page}
            size={data.size}
            total={data.total}
            onPage={goToPage}
            onSize={(size) => change({ size: String(size) })}
          />
        </>
      )}
    </div>
  )
}

function salary(person: Employee) {
  return person.annualAmount !== null && person.currency ? money(person.annualAmount, person.currency) : 'Not started'
}

function Status({ person }: { person: Employee }) {
  const status = statusOf(person)
  return status && <Badge variant="secondary">{status}</Badge>
}

/** Filters behind one button, so the list starts near the top of a small screen. */
function PhoneFilters({
  used,
  total,
  sort,
  onClear,
  children,
}: {
  used: number
  total: number
  sort: React.ReactNode
  onClear: () => void
  children: React.ReactNode
}) {
  const [open, setOpen] = useState(false)
  return (
    <>
      <Button variant="outline" onClick={() => setOpen(true)}>
        <SlidersHorizontal aria-hidden />
        Filters
        {used > 0 && <Badge aria-label={`${used} in use`}>{used}</Badge>}
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Filter and sort</DialogTitle>
          </DialogHeader>
          <div className="grid gap-3">
            {children}
            <p className="mt-1 font-medium">Sort by</p>
            {sort}
          </div>
          <div className="flex gap-2 *:flex-1">
            <Button variant="outline" disabled={used === 0} onClick={onClear}>
              Clear filters
            </Button>
            <Button onClick={() => setOpen(false)}>
              Show {people(total)}
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </>
  )
}

/** Waits for a pause in typing before searching. */
function SearchBox({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  const [text, setText] = useState(value)
  const [applied, setApplied] = useState(value)
  if (value !== applied) {
    // Changed elsewhere, for example by the back button.
    setApplied(value)
    setText(value)
  }

  useEffect(() => {
    if (text === value) return
    const timer = setTimeout(() => onChange(text), TYPING_PAUSE_MS)
    return () => clearTimeout(timer)
  }, [text, value, onChange])

  return (
    <div className="relative min-w-0 max-md:flex-1 md:w-64">
      <Search
        aria-hidden
        className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground"
      />
      <Input
        type="search"
        aria-label="Search employees"
        placeholder="Name, email or code"
        className="bg-background pl-8"
        value={text}
        onChange={(event) => setText(event.target.value)}
      />
    </div>
  )
}
