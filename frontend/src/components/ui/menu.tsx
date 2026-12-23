import { Menu as MenuPrimitive } from '@base-ui/react/menu'
import { cn } from 'cn'

const itemStyle =
  "flex min-h-8 cursor-default items-center gap-2 rounded-md px-2 py-1.5 text-sm outline-none select-none data-highlighted:bg-muted max-md:min-h-11 max-md:px-3 [&_svg]:size-4 [&_svg]:shrink-0 [&_svg]:text-muted-foreground"

const Menu = MenuPrimitive.Root
const MenuTrigger = MenuPrimitive.Trigger

function MenuContent({ className, children, ...props }: MenuPrimitive.Popup.Props) {
  return (
    <MenuPrimitive.Portal>
      <MenuPrimitive.Positioner className="z-40 outline-none" align="end" sideOffset={6}>
        <MenuPrimitive.Popup
          className={cn(
            'min-w-48 rounded-xl bg-popover p-1 text-popover-foreground shadow-lg ring-1 ring-foreground/10 outline-none data-open:animate-in data-open:fade-in-0 data-open:zoom-in-95',
            className,
          )}
          {...props}
        >
          {children}
        </MenuPrimitive.Popup>
      </MenuPrimitive.Positioner>
    </MenuPrimitive.Portal>
  )
}

function MenuItem({ className, ...props }: Omit<MenuPrimitive.Item.Props, 'className'> & { className?: string }) {
  return <MenuPrimitive.Item className={cn(itemStyle, className)} {...props} />
}

function MenuLink({ className, ...props }: Omit<MenuPrimitive.LinkItem.Props, 'className'> & { className?: string }) {
  return <MenuPrimitive.LinkItem closeOnClick className={cn(itemStyle, className)} {...props} />
}

function MenuSeparator() {
  return <MenuPrimitive.Separator className="mx-1 my-1 h-px bg-border" />
}

export { Menu, MenuContent, MenuItem, MenuLink, MenuSeparator, MenuTrigger }
