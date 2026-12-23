import type { SalaryEntry } from './types'

/** The server decides "today" in UTC, so forms suggest the same day. */
export const today = () => new Date().toISOString().slice(0, 10)

/** The salary in force on a date. The history is newest first, and dates compare as text. */
export const salaryOn = (history: SalaryEntry[], date: string) =>
  history.find((entry) => entry.state !== 'REPLACED' && entry.effectiveDate <= date)

/** Rounded to cents. Empty while the percentage is not a number. */
export function raisedBy(amount: number, percent: string) {
  if (percent.trim() === '' || Number.isNaN(Number(percent))) return ''
  return String(Math.round(amount * (100 + Number(percent))) / 100)
}

/** Rounded to two decimals. Empty while the new amount is not a number. */
export function percentBetween(before: number, after: string) {
  if (after.trim() === '' || Number.isNaN(Number(after))) return ''
  return String(Math.round(((Number(after) - before) / before) * 10_000) / 100)
}

/** How much an entry changed pay, compared with the one before it. */
export function changeFromPrevious(history: SalaryEntry[], entry: SalaryEntry) {
  if (entry.state === 'REPLACED') return undefined
  const previous = history.find(
    (other) => other.state !== 'REPLACED' && other.effectiveDate < entry.effectiveDate,
  )
  if (!previous || previous.currency !== entry.currency) return undefined
  return ((entry.annualAmount - previous.annualAmount) / previous.annualAmount) * 100
}
