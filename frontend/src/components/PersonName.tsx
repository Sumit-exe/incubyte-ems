import type { ReactNode } from 'react'

const initials = (name: string) => {
  const words = name.trim().split(/\s+/)
  return (words[0][0] + (words.length > 1 ? words[words.length - 1][0] : '')).toUpperCase()
}

/** A name with initials beside it and a smaller line below. */
export function PersonName({ name, detail, children }: { name: string; detail: ReactNode; children?: ReactNode }) {
  return (
    <div className="flex min-w-0 items-center gap-3">
      <span
        aria-hidden
        className="grid size-9 shrink-0 place-items-center rounded-full bg-primary/10 text-xs font-semibold text-primary"
      >
        {initials(name)}
      </span>
      <div className="min-w-0">
        <div className="flex flex-wrap items-center gap-x-2">{children ?? <span className="font-medium">{name}</span>}</div>
        <div className="truncate text-xs text-muted-foreground">{detail}</div>
      </div>
    </div>
  )
}
