/** Round values that cover the data, for the lines behind a chart. */
export function niceScale(values: number[], lines = 4) {
  const low = Math.min(...values)
  const high = Math.max(...values)
  const rough = (high - low || high || 1) / (lines - 1)
  const power = 10 ** Math.floor(Math.log10(rough))
  const step = [1, 2, 5, 10].map((multiple) => multiple * power).find((candidate) => candidate >= rough) ?? rough
  const first = Math.floor(low / step)
  const last = Math.max(Math.ceil(high / step), first + 1)
  return Array.from({ length: last - first + 1 }, (_, index) => (first + index) * step)
}
