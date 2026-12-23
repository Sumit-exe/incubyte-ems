import { ArrowDown, ArrowUp, ChevronsUpDown } from 'lucide-react'
import type { ReactNode } from 'react'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { useIsPhone } from '@/lib/useIsPhone'
import { cn } from '@/lib/utils'

export type Column<T> = {
  header: string
  cell: (row: T) => ReactNode
  /** The name to sort by, when the column can be sorted. */
  sort?: string
  className?: string
  /** Read out, but not shown. */
  hideHeader?: boolean
}

export type Sort = { by: string; descending: boolean; onChange: (by: string, descending: boolean) => void }

type Props<T> = {
  label: string
  columns: Column<T>[]
  rows: T[]
  rowKey: (row: T) => string | number
  /** Replaces the table on phones, where columns do not fit. */
  card: (row: T) => ReactNode
  empty: string
  sort?: Sort
  /** Showing earlier rows while newer ones load. */
  updating?: boolean
}

export function DataTable<T>({ label, columns, rows, rowKey, card, empty, sort, updating }: Props<T>) {
  const isPhone = useIsPhone()
  const fade = updating ? 'opacity-60 transition-opacity' : 'transition-opacity'

  if (rows.length === 0) {
    return (
      <p className="rounded-xl border border-dashed bg-background px-6 py-14 text-center text-sm text-muted-foreground">
        {empty}
      </p>
    )
  }

  if (isPhone) {
    return (
      <ul aria-label={label} aria-busy={updating} className={cn('grid grid-cols-1 gap-3', fade)}>
        {rows.map((row) => (
          <li key={rowKey(row)} className="rounded-xl border bg-background p-4 text-sm shadow-xs">
            {card(row)}
          </li>
        ))}
      </ul>
    )
  }

  return (
    <div className={cn('overflow-hidden rounded-xl border bg-background shadow-xs', fade)} aria-busy={updating}>
      <Table aria-label={label}>
        <TableHeader className="bg-muted/60">
          <TableRow className="hover:bg-transparent">
            {columns.map((column) => (
              <TableHead
                key={column.header}
                className={cn('h-11 px-4 text-xs text-muted-foreground', column.className)}
                aria-sort={
                  column.sort && sort?.by === column.sort ? (sort.descending ? 'descending' : 'ascending') : undefined
                }
              >
                {column.hideHeader ? (
                  <span className="sr-only">{column.header}</span>
                ) : column.sort && sort ? (
                  <SortButton name={column.sort} sort={sort}>
                    {column.header}
                  </SortButton>
                ) : (
                  column.header
                )}
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((row) => (
            <TableRow key={rowKey(row)}>
              {columns.map((column) => (
                <TableCell key={column.header} className={cn('px-4 py-3', column.className)}>
                  {column.cell(row)}
                </TableCell>
              ))}
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}

function SortButton({ name, sort, children }: { name: string; sort: Sort; children: ReactNode }) {
  const active = sort.by === name
  const Icon = !active ? ChevronsUpDown : sort.descending ? ArrowDown : ArrowUp
  return (
    <button
      type="button"
      className={cn(
        '-mx-2 inline-flex h-8 items-center gap-1 rounded-md px-2 outline-none hover:bg-muted hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50',
        active && 'text-foreground',
      )}
      onClick={() => sort.onChange(name, active && !sort.descending)}
    >
      {children}
      <Icon aria-hidden className="size-3.5" />
    </button>
  )
}
