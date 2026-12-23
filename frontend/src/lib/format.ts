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
