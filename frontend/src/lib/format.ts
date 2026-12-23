import type { SalaryReason } from './types'

export function money(amount: number, currency: string) {
  const digits = Number.isInteger(amount) ? 0 : 2
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  }).format(amount)
}

export function wholeDollars(amount: number) {
  return money(Math.round(amount), 'USD')
}

/** Short enough for a chart or a headline: $678.9M. */
export function shortDollars(amount: number) {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    notation: 'compact',
    maximumFractionDigits: 1,
  }).format(amount)
}

export const count = (value: number) => value.toLocaleString('en-US')

export const people = (value: number) => `${count(value)} ${value === 1 ? 'person' : 'people'}`

export const month = (value: string) =>
  new Intl.DateTimeFormat('en-GB', { month: 'short', year: 'numeric', timeZone: 'UTC' }).format(new Date(value))

/** Dates arrive as yyyy-mm-dd and have no time zone, so they are shown as UTC. */
export function date(value: string) {
  return new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeZone: 'UTC' }).format(new Date(value))
}

export const REASONS: Record<SalaryReason, string> = {
  HIRE: 'Hired',
  MERIT: 'Merit raise',
  PROMOTION: 'Promotion',
  MARKET_ADJUSTMENT: 'Market adjustment',
  CORRECTION: 'Correction',
}

export const toOptions = (values: string[]) => values.map((value) => ({ value, label: value }))
