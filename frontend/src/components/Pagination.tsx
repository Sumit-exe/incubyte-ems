import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/select'
import { pagesToShow } from '@/lib/pages'

const SIZES = ['25', '50', '100'].map((size) => ({ value: size, label: size }))
const count = (value: number) => value.toLocaleString('en-US')

type Props = {
  /** Starts at 0, as in the API. */
  page: number
  size: number
  total: number
  onPage: (page: number) => void
  onSize: (size: number) => void
}

export function Pagination({ page, size, total, onPage, onSize }: Props) {
  if (total === 0) return null
  const last = Math.max(0, Math.ceil(total / size) - 1)

  return (
    <nav
      aria-label="Pages"
      className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 text-sm text-muted-foreground"
    >
      <p>
        <span className="font-medium text-foreground">
          {count(Math.min(page * size + 1, total))} to {count(Math.min((page + 1) * size, total))}
        </span>{' '}
        of {count(total)}
      </p>

      <div className="flex items-center gap-2">
        <span aria-hidden>Rows</span>
        <Select
          aria-label="Rows"
          size="sm"
          className="text-foreground"
          options={SIZES}
          value={String(size)}
          onChange={(value) => onSize(Number(value))}
        />
      </div>

      <div className="flex items-center gap-1 max-md:w-full max-md:justify-between">
        <Button variant="outline" disabled={page === 0} onClick={() => onPage(page - 1)}>
          <ChevronLeft aria-hidden />
          Previous
        </Button>
        <span className="md:hidden">
          Page {count(page + 1)} of {count(last + 1)}
        </span>
        <ol className="hidden items-center gap-1 px-1 md:flex">
          {pagesToShow(page, last).map((item, index) => (
            <li key={item === 'gap' ? `gap-${index}` : item}>
              {item === 'gap' ? (
                <span aria-hidden className="px-1.5">
                  …
                </span>
              ) : (
                <Button
                  variant={item === page ? 'default' : 'ghost'}
                  className="min-w-8 tabular-nums"
                  aria-label={`Page ${item + 1}`}
                  aria-current={item === page ? 'page' : undefined}
                  onClick={() => onPage(item)}
                >
                  {count(item + 1)}
                </Button>
              )}
            </li>
          ))}
        </ol>
        <Button variant="outline" disabled={page >= last} onClick={() => onPage(page + 1)}>
          Next
          <ChevronRight aria-hidden />
        </Button>
      </div>
    </nav>
  )
}
