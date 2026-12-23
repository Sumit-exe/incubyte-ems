import { Popover } from '@base-ui/react/popover'
import { Info } from 'lucide-react'

export type Help = { about: string; calculation: string }

/** Explains a figure. Opens on hover, and by click, tap or keyboard for those who cannot hover. */
export function HelpLabel({ title, about, calculation }: Help & { title: string }) {
  return (
    <Popover.Root>
      <Popover.Trigger
        openOnHover
        delay={150}
        aria-label={`About ${title}`}
        className="-my-1 inline-grid size-6 shrink-0 cursor-help place-items-center rounded-full text-muted-foreground outline-none hover:text-primary focus-visible:ring-3 focus-visible:ring-ring/50 data-popup-open:text-primary"
      >
        <Info aria-hidden className="size-3.5" />
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Positioner className="z-40" sideOffset={6} collisionPadding={12}>
          <Popover.Popup className="w-72 max-w-[calc(100vw-1.5rem)] rounded-xl bg-popover p-3.5 text-sm text-popover-foreground shadow-lg ring-1 ring-foreground/10 outline-none data-open:animate-in data-open:fade-in-0">
            <Popover.Title className="font-semibold text-primary">{title}</Popover.Title>
            <p className="mt-1">{about}</p>
            <p className="mt-2.5 text-xs font-medium text-muted-foreground">How it is calculated</p>
            <p className="mt-0.5 text-muted-foreground">{calculation}</p>
          </Popover.Popup>
        </Popover.Positioner>
      </Popover.Portal>
    </Popover.Root>
  )
}
