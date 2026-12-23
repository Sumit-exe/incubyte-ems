import { expect, test } from 'vitest'
import { niceScale } from './scale'

test('uses round steps that cover every value', () => {
  expect(niceScale([612, 640, 679])).toEqual([600, 650, 700])
  expect(niceScale([3, 98])).toEqual([0, 50, 100])
})

test('still has a range when every value is the same', () => {
  for (const value of [0, 500]) {
    const scale = niceScale([value, value])
    expect(scale[0]).toBeLessThanOrEqual(value)
    expect(scale[scale.length - 1]).toBeGreaterThan(scale[0])
  }
})
