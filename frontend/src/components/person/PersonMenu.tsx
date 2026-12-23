import { Ellipsis, Pencil, TrendingUp, Undo2, UserMinus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { Button } from '@/components/ui/button'
import { Menu, MenuContent, MenuItem, MenuLink, MenuTrigger } from '@/components/ui/menu'
import { api } from '@/lib/api'
import { notify } from '@/lib/notify'
import { withLastDay } from '@/lib/person'
import type { Employee } from '@/lib/types'
import { useSave } from '@/lib/useSave'
import { LeaveDialog } from './LeaveDialog'
import { RaiseDialog } from './RaiseDialog'

/** What can be done for one person, from the directory or their own page. */
export function PersonMenu({ person }: { person: Employee }) {
  const [doing, setDoing] = useState<'raise' | 'leave' | 'stay' | null>(null)
  const close = () => setDoing(null)
  const stay = useSave(
    () => api.updateEmployee(String(person.id), withLastDay(person, null)),
    (saved) => notify.success(`${saved.fullName} is staying`),
  )

  return (
    <>
      <Menu>
        <MenuTrigger
          render={<Button variant="ghost" size="icon" aria-label={`Actions for ${person.fullName}`} />}
        >
          <Ellipsis aria-hidden />
        </MenuTrigger>
        <MenuContent>
          {person.active && (
            <MenuItem onClick={() => setDoing('raise')}>
              <TrendingUp aria-hidden />
              Give raise
            </MenuItem>
          )}
          <MenuLink render={<Link to={`/employees/${person.id}/edit`} />}>
            <Pencil aria-hidden />
            Edit details
          </MenuLink>
          {person.terminationDate ? (
            <MenuItem onClick={() => setDoing('stay')}>
              <Undo2 aria-hidden />
              Undo leaving
            </MenuItem>
          ) : (
            <MenuItem onClick={() => setDoing('leave')}>
              <UserMinus aria-hidden />
              Mark as leaving
            </MenuItem>
          )}
        </MenuContent>
      </Menu>
      {doing === 'raise' && <RaiseDialog person={person} onClose={close} />}
      {doing === 'leave' && <LeaveDialog person={person} onClose={close} />}
      <ConfirmDialog
        open={doing === 'stay'}
        title={`Undo leaving for ${person.fullName}?`}
        text="Their last day is removed, as if they had never left. They count towards payroll again."
        action="Undo leaving"
        onConfirm={() => {
          stay.mutate(undefined)
          close()
        }}
        onClose={close}
      />
    </>
  )
}
