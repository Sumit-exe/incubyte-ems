import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { TextField } from '@/components/Field'
import { PersonName } from '@/components/PersonName'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { date } from '@/lib/format'
import { notify } from '@/lib/notify'
import type { User } from '@/lib/types'
import { useForm } from '@/lib/useForm'
import { useSave } from '@/lib/useSave'
import { profileRules } from '@/lib/validation'

const ROLES: Record<User['role'], { name: string; can: string }> = {
  ADMIN: { name: 'HR Manager', can: 'See and change every salary, and decide who has access.' },
  USER: { name: 'Team member', can: 'See and change every salary.' },
}

/** The signed-in person's own account. */
export function Profile() {
  const profile = useQuery({ queryKey: ['profile'], queryFn: api.profile })
  if (profile.error) return <Problem error={profile.error} />
  if (!profile.data) return <Skeleton className="h-96" />
  const user = profile.data
  const role = ROLES[user.role]

  return (
    <div className="grid max-w-3xl grid-cols-1 gap-5">
      <h1 className="text-2xl font-semibold">Your profile</h1>
      <Card>
        <CardContent className="grid gap-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <PersonName name={user.fullName} detail={user.username} />
            <Badge>{role.name}</Badge>
          </div>
          <dl className="grid gap-4 border-t pt-5 sm:grid-cols-2">
            <Fact label="Signs in with">{user.username}</Fact>
            <Fact label="Account created">{date(user.createdAt)}</Fact>
            <Fact label="What you can do" className="sm:col-span-2">
              {role.can}
            </Fact>
          </dl>
        </CardContent>
      </Card>
      <NameForm user={user} />
    </div>
  )
}

function NameForm({ user }: { user: User }) {
  const { updateUser } = useAuth()
  const save = useSave(api.updateProfile, (saved) => {
    updateUser(saved)
    notify.success('Name updated')
  })
  const { errors, formProps } = useForm(profileRules, save.mutate)
  return (
    <Card>
      <CardHeader>
        <CardTitle>Change your name</CardTitle>
        <CardDescription>Shown in the menu and on the Access page.</CardDescription>
      </CardHeader>
      <CardContent>
        <form className="flex items-start gap-3 max-sm:flex-col max-sm:items-stretch" {...formProps}>
          <div className="flex-1 sm:max-w-sm">
            <TextField label="Full name" name="fullName" autoComplete="name" defaultValue={user.fullName} errors={errors} />
          </div>
          <Button type="submit" className="sm:mt-5.5" disabled={save.isPending}>
            {save.isPending ? 'Saving…' : 'Save name'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}

function Fact({ label, className, children }: { label: string; className?: string; children: ReactNode }) {
  return (
    <div className={className}>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 font-medium break-words">{children}</dd>
    </div>
  )
}
