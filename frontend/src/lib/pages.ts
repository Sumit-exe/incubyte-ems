/** Page numbers to offer: the ends, the current page and its neighbours. 'gap' marks skipped pages. */
export function pagesToShow(current: number, last: number): (number | 'gap')[] {
  // Near an end the window widens, so the row of buttons keeps its length.
  const from = Math.max(1, Math.min(current - 1, last - 4))
  const to = Math.min(last - 1, Math.max(current + 1, 4))
  const pages: (number | 'gap')[] = [0]
  if (from > 1) pages.push(from === 2 ? 1 : 'gap')
  for (let page = from; page <= to; page++) pages.push(page)
  if (to < last - 1) pages.push(to === last - 2 ? last - 1 : 'gap')
  if (last > 0) pages.push(last)
  return pages
}
