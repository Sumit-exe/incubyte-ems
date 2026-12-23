/** Days are yyyy-mm-dd and counted in UTC, so a time zone can never move one. */

export function addDays(day: string, amount: number) {
  const next = new Date(day)
  next.setUTCDate(next.getUTCDate() + amount)
  return next.toISOString().slice(0, 10)
}

/** 0 for Monday to 6 for Sunday. */
export const weekday = (day: string) => (new Date(day).getUTCDay() + 6) % 7

/** The weeks that show a day's month, from Monday, with null for days of other months. */
export function weeksOf(day: string): (string | null)[][] {
  const month = day.slice(0, 7)
  const weeks = []
  let monday = addDays(`${month}-01`, -weekday(`${month}-01`))
  do {
    weeks.push(
      Array.from({ length: 7 }, (_, index) => {
        const date = addDays(monday, index)
        return date.startsWith(month) ? date : null
      }),
    )
    monday = addDays(monday, 7)
  } while (monday.startsWith(month))
  return weeks
}
