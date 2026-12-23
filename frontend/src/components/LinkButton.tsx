import type { VariantProps } from 'class-variance-authority'
import { Link } from 'react-router'
import type { LinkProps } from 'react-router'
import { buttonVariants } from '@/components/ui/button'
import { cn } from '@/lib/utils'

/** A link that looks like a button. */
export function LinkButton({
  variant,
  size,
  className,
  ...link
}: Omit<LinkProps, 'className'> & VariantProps<typeof buttonVariants> & { className?: string }) {
  return <Link className={cn(buttonVariants({ variant, size }), className)} {...link} />
}
