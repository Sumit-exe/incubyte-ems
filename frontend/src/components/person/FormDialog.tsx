import type { ReactNode } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'

/** A dialog that exists only while it is open, so every opening starts fresh. */
export function FormDialog({
  title,
  text,
  onClose,
  children,
}: {
  title: string
  text: string
  onClose: () => void
  children: ReactNode
}) {
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-md sm:p-5">
        <DialogHeader className="pr-8">
          <DialogTitle className="text-lg leading-snug">{title}</DialogTitle>
          <DialogDescription>{text}</DialogDescription>
        </DialogHeader>
        {children}
      </DialogContent>
    </Dialog>
  )
}

export function FormButtons({ action, saving, onCancel }: { action: string; saving: boolean; onCancel: () => void }) {
  return (
    <div className="flex justify-end gap-2 max-md:*:flex-1">
      <Button variant="outline" onClick={onCancel}>
        Cancel
      </Button>
      <Button type="submit" disabled={saving}>
        {saving ? 'Saving…' : action}
      </Button>
    </div>
  )
}
