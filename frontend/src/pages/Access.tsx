import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { DataTable } from '@/components/DataTable'
import type { Column } from '@/components/DataTable'
import { PersonName } from '@/components/PersonName'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { date } from '@/lib/format'
import { notify } from '@/lib/notify'
import type { User } from '@/lib/types'

const STATUS: Record<User['status'], string> = { PENDING: 'Waiting', ACTIVE: 'Has access', REVOKED: 'No access' }

type Action = 'Approve' | 'Decline' | 'Give access' | 'Remove access'

/** What the HR Manager is asked before an action is carried out. */
const QUESTIONS: Record<Action, { allowed: boolean; title: (name: string) => string; text: string }> = {
  Approve: {
    allowed: true,
    title: (name) => `Approve ${name}?`,
    text: 'They will be able to see and change every salary.',
  },
  Decline: {
    allowed: false,
    title: (name) => `Decline ${name}?`,
    text: 'They will not be able to sign in. You can still give them access later.',
  },
  'Give access': {
    allowed: true,
    title: (name) => `Give ${name} access?`,
    text: 'They will be able to see and change every salary.',
  },
  'Remove access': {
    allowed: false,
    title: (name) => `Remove access for ${name}?`,
    text: 'They lose access immediately, even if they are signed in now. You can give it back later.',
  },
}

/** Where the HR Manager decides who can see salaries. */
export function Access() {
  const queryClient = useQueryClient()
  const [asked, setAsked] = useState<{ user: User; action: Action } | null>(null)
  const users = useQuery({ queryKey: ['users'], queryFn: api.users })
  const change = useMutation({
    mutationFn: ({ id, allowed }: { id: number; allowed: boolean }) => api.setAccess(id, allowed),
    onSuccess: (user) => {
      notify.success(user.status === 'ACTIVE' ? `${user.fullName} now has access` : `${user.fullName} has no access`)
      return queryClient.invalidateQueries({ queryKey: ['users'] })
    },
  })

  const waitingFirst = users.data?.toSorted(
    (a, b) => Number(b.status === 'PENDING') - Number(a.status === 'PENDING'),
  )

  const button = (user: User, action: Action) => (
    <Button
      size="sm"
      variant={action === 'Approve' ? 'default' : 'outline'}
      disabled={change.isPending}
      aria-label={`${action} ${user.fullName}`}
      onClick={() => setAsked({ user, action })}
    >
      {action}
    </Button>
  )

  const status = (user: User) => (
    <Badge variant={user.status === 'PENDING' ? 'default' : 'secondary'}>{STATUS[user.status]}</Badge>
  )
  const actions = (user: User) => {
    if (user.role === 'ADMIN') return <span className="text-muted-foreground">HR Manager</span>
    return (
      <div className="flex justify-end gap-2">
        {user.status === 'PENDING' && button(user, 'Decline')}
        {user.status === 'PENDING' && button(user, 'Approve')}
        {user.status === 'ACTIVE' && button(user, 'Remove access')}
        {user.status === 'REVOKED' && button(user, 'Give access')}
      </div>
    )
  }
  const columns: Column<User>[] = [
    { header: 'Name', cell: (user) => <PersonName name={user.fullName} detail={user.username} /> },
    { header: 'Requested', cell: (user) => date(user.createdAt) },
    { header: 'Status', cell: status },
    { header: 'Actions', hideHeader: true, cell: actions, className: 'text-right' },
  ]

  return (
    <div className="grid grid-cols-1 gap-5">
      <div>
        <h1 className="text-2xl font-semibold">Access</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          People with access can see and change every salary. Removing access takes effect immediately.
        </p>
      </div>
      <Problem error={users.error} />
      {!waitingFirst && !users.error && <Skeleton className="h-60" />}
      {waitingFirst && (
        <DataTable
          label="Accounts"
          columns={columns}
          rows={waitingFirst}
          rowKey={(user) => user.id}
          empty="No accounts yet."
          card={(user) => (
            <div className="grid gap-3">
              <div className="flex items-start justify-between gap-3">
                <PersonName name={user.fullName} detail={user.username} />
                {status(user)}
              </div>
              <div className="flex flex-wrap items-center justify-between gap-2 border-t pt-3">
                <span className="text-muted-foreground">Asked {date(user.createdAt)}</span>
                {actions(user)}
              </div>
            </div>
          )}
        />
      )}
      {asked && (
        <ConfirmDialog
          open
          title={QUESTIONS[asked.action].title(asked.user.fullName)}
          text={QUESTIONS[asked.action].text}
          action={asked.action}
          onClose={() => setAsked(null)}
          onConfirm={() => {
            change.mutate({ id: asked.user.id, allowed: QUESTIONS[asked.action].allowed })
            setAsked(null)
          }}
        />
      )}
    </div>
  )
}
