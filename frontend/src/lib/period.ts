import { today } from './salary'

export type Period = { from: string; to: string }

/** The same day some months earlier, or that month's last day when it is shorter. */
export function monthsBefore(day: string, months: number) {
  const [year, month, date] = day.split('-').map(Number)
  const lastOfMonth = new Date(Date.UTC(year, month - months, 0)).getUTCDate()
  return new Date(Date.UTC(year, month - 1 - months, Math.min(date, lastOfMonth))).toISOString().slice(0, 10)
}

export const DEFAULT_MONTHS = '12'

const MAX_YEARS = 10

/** Says what is wrong with a period. The server checks the same. */
export function problemWith({ from, to }: Period, now = today()) {
  if (!from || !to) return 'Choose both dates.'
  if (to > now) return 'The end date cannot be in the future.'
  if (from >= to) return 'The start date must be before the end date.'
  if (from < monthsBefore(to, MAX_YEARS * 12)) return `Choose a period of at most ${MAX_YEARS} years.`
}
