import { expect, test } from 'vitest'
import { addDays, weekday, weeksOf } from './calendar'

test('moves across months and leap days', () => {
  expect(addDays('2024-02-28', 1)).toBe('2024-02-29')
  expect(addDays('2026-01-01', -1)).toBe('2025-12-31')
})

test('lays out a month in weeks from Monday', () => {
  expect(weekday('2026-06-01')).toBe(0)
  const june = weeksOf('2026-06-15')
  expect(june).toHaveLength(5)
  expect(june[0][0]).toBe('2026-06-01')
  expect(june[4]).toEqual(['2026-06-29', '2026-06-30', null, null, null, null, null])
  expect(weeksOf('2026-02-10').flat().filter(Boolean)).toHaveLength(28)
  expect(weeksOf('2026-08-10')).toHaveLength(6)
})
