import { Popover } from '@base-ui/react/popover'
import { cn } from 'cn'
import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react'
import { useRef, useState } from 'react'
import type { KeyboardEvent, Ref } from 'react'
import { flushSync } from 'react-dom'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/select'
import { addDays, weekday, weeksOf } from '@/lib/calendar'
import { date } from '@/lib/format'
import { monthsBefore } from '@/lib/period'
import { today } from '@/lib/salary'
import { pickerPopup, pickerTrigger } from './styles'

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
const MONTHS = Array.from({ length: 12 }, (_, index) => ({
  value: String(index + 1).padStart(2, '0'),
  label: new Intl.DateTimeFormat('en-GB', { month: 'long', timeZone: 'UTC' }).format(Date.UTC(2024, index)),
}))
const FIRST_YEAR = 1970
const YEARS_AHEAD = 10

export type DatePickerProps = {
  /** yyyy-mm-dd, or empty. */
  value: string
  onChange: (value: string) => void
  /** The last day that can be chosen. */
  max?: string
  /** Offers to remove the date again. */
  clearable?: boolean
  className?: string
  triggerRef?: Ref<HTMLButtonElement>
  id?: string
  'aria-label'?: string
  'aria-invalid'?: true
  'aria-describedby'?: string
}

export function DatePicker({ value, onChange, max, clearable, className, triggerRef, ...aria }: DatePickerProps) {
  const [open, setOpen] = useState(false)
  const popup = useRef<HTMLDivElement>(null)

  function choose(day: string) {
    onChange(day)
    setOpen(false)
  }

  return (
    <Popover.Root open={open} onOpenChange={setOpen}>
      <Popover.Trigger ref={triggerRef} className={cn(pickerTrigger, className)} {...aria}>
        <span className={cn('truncate', !value && 'text-muted-foreground')}>{value ? date(value) : 'Choose a date'}</span>
        <CalendarDays aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Positioner className="z-55 outline-none" align="start" sideOffset={6} collisionPadding={8}>
          <Popover.Popup
            ref={popup}
            aria-label="Choose a date"
            className={cn(pickerPopup, 'p-3')}
            initialFocus={() => popup.current?.querySelector<HTMLElement>('[data-day][tabindex="0"]') ?? true}
          >
            <Calendar value={value} max={max} onChoose={choose} />
            <div className="mt-2 flex justify-between border-t pt-2">
              <Button variant="ghost" size="sm" onClick={() => choose(today())}>
                Today
              </Button>
              {clearable && value && (
                <Button variant="ghost" size="sm" onClick={() => choose('')}>
                  Clear date
                </Button>
              )}
            </div>
          </Popover.Popup>
        </Popover.Positioner>
      </Popover.Portal>
    </Popover.Root>
  )
}

/** One month. The arrow keys move by day and week, Page Up and Page Down by month. */
function Calendar({ value, max, onChoose }: { value: string; max?: string; onChoose: (day: string) => void }) {
  const grid = useRef<HTMLTableElement>(null)
  const now = today()
  const [current, setCurrent] = useState(value || now) // the day the keyboard is on; its month is shown
  const [year, month, day] = current.split('-')

  const show = (next: string) => setCurrent(max && next > max ? max : next)

  const lastYear = max ? Number(max.slice(0, 4)) : Number(now.slice(0, 4)) + YEARS_AHEAD
  const firstYear = Math.min(FIRST_YEAR, Number(year))
  const years = Array.from({ length: Math.max(lastYear, Number(year)) - firstYear + 1 }, (_, index) => {
    const label = String(Math.max(lastYear, Number(year)) - index)
    return { value: label, label }
  })
  const months = max && year === max.slice(0, 4) ? MONTHS.filter((one) => one.value <= max.slice(5, 7)) : MONTHS

  /** Keeps the day when the new month is long enough. */
  const showMonth = (toYear: string, toMonth: string) => {
    const from = Number(year) * 12 + Number(month)
    show(monthsBefore(`${year}-${month}-${day}`, from - (Number(toYear) * 12 + Number(toMonth))))
  }

  function moveWithKeys(event: KeyboardEvent) {
    const next = {
      ArrowLeft: () => addDays(current, -1),
      ArrowRight: () => addDays(current, 1),
      ArrowUp: () => addDays(current, -7),
      ArrowDown: () => addDays(current, 7),
      Home: () => addDays(current, -weekday(current)),
      End: () => addDays(current, 6 - weekday(current)),
      PageUp: () => monthsBefore(current, 1),
      PageDown: () => monthsBefore(current, -1),
    }[event.key]
    if (!next) return
    event.preventDefault()
    flushSync(() => show(next()))
    grid.current?.querySelector<HTMLElement>('[tabindex="0"]')?.focus()
  }

  return (
    <>
      <div className="flex items-center gap-1">
        <Button variant="ghost" size="icon-sm" aria-label="Previous month" onClick={() => show(monthsBefore(current, 1))}>
          <ChevronLeft aria-hidden />
        </Button>
        <Select
          aria-label="Month"
          size="sm"
          className="flex-1"
          options={months}
          value={month}
          onChange={(next) => showMonth(year, next)}
        />
        <Select aria-label="Year" size="sm" options={years} value={year} onChange={(next) => showMonth(next, month)} />
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="Next month"
          disabled={max !== undefined && current.slice(0, 7) >= max.slice(0, 7)}
          onClick={() => show(monthsBefore(current, -1))}
        >
          <ChevronRight aria-hidden />
        </Button>
      </div>
      <table ref={grid} role="grid" className="mt-2 w-full border-collapse" onKeyDown={moveWithKeys}>
        <thead>
          <tr>
            {WEEKDAYS.map((name) => (
              <th key={name} scope="col" className="h-8 text-xs font-medium text-muted-foreground">
                {name}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {weeksOf(current).map((week, index) => (
            <tr key={index}>
              {week.map((one, position) => (
                <td key={one ?? position} aria-selected={one !== null && one === value} className="p-0.5 text-center">
                  {one && (
                    <button
                      type="button"
                      data-day={one}
                      tabIndex={one === current ? 0 : -1}
                      disabled={max !== undefined && one > max}
                      aria-label={date(one)}
                      aria-current={one === now ? 'date' : undefined}
                      onClick={() => onChoose(one)}
                      className={cn(
                        'size-8 cursor-pointer rounded-md tabular-nums outline-none hover:bg-primary/10 focus-visible:ring-3 focus-visible:ring-ring/50 disabled:pointer-events-none disabled:opacity-35 max-md:size-10',
                        one === now && 'font-semibold text-primary',
                        one === value && 'bg-primary font-semibold text-primary-foreground hover:bg-primary/90',
                      )}
                    >
                      {Number(one.slice(8))}
                    </button>
                  )}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </>
  )
}
