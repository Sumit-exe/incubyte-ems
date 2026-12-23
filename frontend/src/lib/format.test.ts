import { expect, test } from 'vitest'
import { timeSince } from './format'

test('counts whole years and months', () => {
  const now = new Date('2026-06-15T10:00:00Z')
  expect(timeSince('2024-12-15', now)).toBe('1 year 6 months')
  expect(timeSince('2024-12-16', now)).toBe('1 year 5 months')
  expect(timeSince('2024-06-15', now)).toBe('2 years')
  expect(timeSince('2026-05-15', now)).toBe('1 month')
  expect(timeSince('2026-06-01', now)).toBe('less than a month')
})
