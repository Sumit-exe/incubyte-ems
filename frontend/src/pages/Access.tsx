import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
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

/** Where the HR Manager decides who can see salaries. */
export function Access() {
  const queryClient = useQueryClient()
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

  const button = (user: User, allowed: boolean, label: string) => (
    <Button
      size="sm"
      variant={allowed && user.status === 'PENDING' ? 'default' : 'outline'}
      disabled={change.isPending}
      aria-label={`${label} ${user.fullName}`}
      onClick={() => change.mutate({ id: user.id, allowed })}
    >
      {label}
    </Button>
  )

  const status = (user: User) => (
    <Badge variant={user.status === 'PENDING' ? 'default' : 'secondary'}>{STATUS[user.status]}</Badge>
  )
  const actions = (user: User) => {
    if (user.role === 'ADMIN') return <span className="text-muted-foreground">HR Manager</span>
    return (
      <div className="flex justify-end gap-2">
        {user.status === 'PENDING' && button(user, false, 'Decline')}
        {user.status === 'PENDING' && button(user, true, 'Approve')}
        {user.status === 'ACTIVE' && button(user, false, 'Remove access')}
        {user.status === 'REVOKED' && button(user, true, 'Give access')}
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
    </div>
  )
}
