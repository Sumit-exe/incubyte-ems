import { Select as SelectPrimitive } from '@base-ui/react/select'
import { cn } from 'cn'
import { Check, ChevronDown } from 'lucide-react'
import type { Ref } from 'react'
import { pickerPopup, pickerTrigger } from './styles'

export type Option = { value: string; label: string }

export type SelectProps = {
  value: string
  onChange: (value: string) => void
  options: Option[]
  /** Shown while no option is chosen. */
  placeholder?: string
  size?: 'sm' | 'default'
  className?: string
  disabled?: boolean
  triggerRef?: Ref<HTMLButtonElement>
  id?: string
  'aria-label'?: string
  'aria-invalid'?: true
  'aria-describedby'?: string
}

export function Select({
  value,
  onChange,
  options,
  placeholder,
  size = 'default',
  className,
  disabled,
  triggerRef,
  ...aria
}: SelectProps) {
  const chosen = options.find((option) => option.value === value)
  return (
    <SelectPrimitive.Root
      items={options}
      value={value}
      onValueChange={(next) => next !== null && onChange(next)}
      disabled={disabled}
      modal={false}
    >
      <SelectPrimitive.Trigger
        ref={triggerRef}
        className={cn(pickerTrigger, size === 'sm' && 'md:h-7', className)}
        {...aria}
      >
        <SelectPrimitive.Value className={cn('truncate', !chosen && 'text-muted-foreground')}>
          {chosen?.label ?? placeholder ?? ''}
        </SelectPrimitive.Value>
        <SelectPrimitive.Icon className="shrink-0 text-muted-foreground transition-transform data-popup-open:rotate-180">
          <ChevronDown aria-hidden className="size-4" />
        </SelectPrimitive.Icon>
      </SelectPrimitive.Trigger>
      <SelectPrimitive.Portal>
        <SelectPrimitive.Positioner
          className="z-60 outline-none"
          align="start"
          sideOffset={6}
          collisionPadding={8}
          alignItemWithTrigger={false}
        >
          <SelectPrimitive.Popup
            className={cn(
              pickerPopup,
              'max-h-[min(20rem,var(--available-height))] max-w-(--available-width) min-w-(--anchor-width) overflow-y-auto',
            )}
          >
            <SelectPrimitive.List>
              {options.map((option) => (
                <SelectPrimitive.Item
                  key={option.value}
                  value={option.value}
                  className="flex min-h-8 cursor-pointer items-center justify-between gap-4 rounded-md px-2 py-1.5 outline-none select-none data-highlighted:bg-primary/10 data-selected:font-medium data-selected:text-primary max-md:min-h-11 max-md:px-3"
                >
                  <SelectPrimitive.ItemText>{option.label}</SelectPrimitive.ItemText>
                  <SelectPrimitive.ItemIndicator>
                    <Check aria-hidden className="size-4" />
                  </SelectPrimitive.ItemIndicator>
                </SelectPrimitive.Item>
              ))}
            </SelectPrimitive.List>
          </SelectPrimitive.Popup>
        </SelectPrimitive.Positioner>
      </SelectPrimitive.Portal>
    </SelectPrimitive.Root>
  )
}
