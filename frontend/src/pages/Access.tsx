import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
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
        <div className="rounded-xl border bg-background">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Requested</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="text-right">
                  <span className="sr-only">Actions</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {waitingFirst.map((user) => (
                <TableRow key={user.id}>
                  <TableCell>
                    <span className="font-medium">{user.fullName}</span>
                    <div className="text-xs text-muted-foreground">{user.username}</div>
                  </TableCell>
                  <TableCell>{date(user.createdAt)}</TableCell>
                  <TableCell>
                    <Badge variant={user.status === 'PENDING' ? 'default' : 'secondary'}>{STATUS[user.status]}</Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex justify-end gap-2">
                      {user.role === 'ADMIN' && <span className="text-sm text-muted-foreground">HR Manager</span>}
                      {user.role === 'USER' && user.status === 'PENDING' && button(user, false, 'Decline')}
                      {user.role === 'USER' && user.status === 'PENDING' && button(user, true, 'Approve')}
                      {user.role === 'USER' && user.status === 'ACTIVE' && button(user, false, 'Remove access')}
                      {user.role === 'USER' && user.status === 'REVOKED' && button(user, true, 'Give access')}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}
    </div>
  )
}
