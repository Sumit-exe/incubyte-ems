import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'

type Props = {
  open: boolean
  title: string
  text: string
  /** Names what will happen, so the button makes sense on its own. */
  action: string
  onConfirm: () => void
  onClose: () => void
}

export function ConfirmDialog({ open, title, text, action, onConfirm, onClose }: Props) {
  return (
    <Dialog open={open} onOpenChange={(next) => !next && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{text}</DialogDescription>
        </DialogHeader>
        <div className="flex justify-end gap-2 max-md:*:flex-1">
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={onConfirm}>{action}</Button>
        </div>
      </DialogContent>
    </Dialog>
  )
}
