import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { DataTable } from '@/components/DataTable'
import type { Column } from '@/components/DataTable'
import { Pagination } from '@/components/Pagination'
import { PersonName } from '@/components/PersonName'
import { Problem } from '@/components/Problem'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { money, people, toOptions } from '@/lib/format'
import type { Page, PayOutlier, UnchangedPay } from '@/lib/types'
import { useAddressFilters } from '@/lib/useAddressFilters'
import { useReference } from '@/lib/useReference'
import { FilterSelect } from '@/components/FilterSelect'

type Props<T> = {
  name: string
  label: string
  explanation: string
  empty: string
  load: (query: URLSearchParams) => Promise<Page<T>>
  /** What makes this list different: extra columns, and the same facts as one line on a phone. */
  columns: Column<T>[]
  highlight: (person: T) => ReactNode
  /** An extra filter, beside country and department. */
  filter?: { name: string; label: string; all: string; options: { value: string; label: string }[] }
}

/** People worth a look, each linked to their own page. */
export function AttentionList<T extends PayOutlier | UnchangedPay>({
  name,
  label,
  explanation,
  empty,
  load,
  columns,
  highlight,
  filter,
}: Props<T>) {
  const { params, change, goToPage } = useAddressFilters()
  const { countryOptions, departments, countryName } = useReference()
  const list = useQuery({
    queryKey: ['insights', name, params.toString()],
    queryFn: () => load(params),
    placeholderData: keepPreviousData,
  })
  const filters = ['country', 'department', ...(filter ? [filter.name] : [])]
  const filtered = filters.some((one) => params.get(one))

  const person = (row: T) => (
    <PersonName name={row.fullName} detail={row.employeeCode}>
      <Link to={`/employees/${row.employeeId}`} className="font-medium hover:underline">
        {row.fullName}
      </Link>
    </PersonName>
  )
  const salary = (row: T) => money(row.annualAmount, row.currency)

  const allColumns: Column<T>[] = [
    { header: 'Name', cell: person },
    {
      header: 'Job',
      cell: (row) => (
        <>
          {row.jobTitle} <span className="text-muted-foreground">{row.level}</span>
        </>
      ),
    },
    { header: 'Country', cell: (row) => countryName(row.countryCode), className: 'max-lg:hidden' },
    { header: 'Yearly salary', cell: salary, className: 'text-right font-medium tabular-nums' },
    ...columns,
  ]

  return (
    <div className="grid grid-cols-1 gap-4">
      <p className="max-w-2xl text-sm text-pretty text-muted-foreground">{explanation}</p>
      <div className="grid gap-2 sm:grid-cols-3 md:flex md:flex-wrap">
        {filter && (
          <FilterSelect
            label={filter.label}
            all={filter.all}
            options={filter.options}
            value={params.get(filter.name) ?? ''}
            onChange={(value) => change({ [filter.name]: value })}
          />
        )}
        <FilterSelect
          label="Country"
          all="Country: all"
          options={countryOptions}
          value={params.get('country') ?? ''}
          onChange={(country) => change({ country })}
        />
        <FilterSelect
          label="Department"
          all="Department: all"
          options={toOptions(departments)}
          value={params.get('department') ?? ''}
          onChange={(department) => change({ department })}
        />
        {filtered && (
          <Button variant="ghost" onClick={() => change(Object.fromEntries(filters.map((one) => [one, ''])))}>
            Clear filters
          </Button>
        )}
      </div>

      <Problem error={list.error} />
      {!list.data && !list.error && <Skeleton className="h-96" />}
      {list.data && (
        <>
          <p role="status" className="text-sm font-medium">
            {people(list.data.total)}
          </p>
          <DataTable
            label={label}
            columns={allColumns}
            rows={list.data.items}
            rowKey={(row) => row.employeeId}
            updating={list.isPlaceholderData}
            empty={filtered ? 'Nobody matches these filters.' : empty}
            card={(row) => (
              <>
                {person(row)}
                <div className="mt-3 flex items-end justify-between gap-4 border-t pt-3">
                  <div className="min-w-0 text-muted-foreground">
                    <p>
                      {row.jobTitle}, {row.level}
                    </p>
                    <p>{countryName(row.countryCode)}</p>
                  </div>
                  <div className="shrink-0 text-right">
                    <p className="text-base font-semibold tabular-nums">{salary(row)}</p>
                    <p>{highlight(row)}</p>
                  </div>
                </div>
              </>
            )}
          />
          <Pagination
            page={list.data.page}
            size={list.data.size}
            total={list.data.total}
            onPage={goToPage}
            onSize={(size) => change({ size: String(size) })}
          />
        </>
      )}
    </div>
  )
}
