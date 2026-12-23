import { useMutation } from '@tanstack/react-query'
import { Link, Navigate, useLocation } from 'react-router'
import { AuthLayout } from '@/components/AuthLayout'
import { TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { useForm } from '@/lib/useForm'
import { loginRules } from '@/lib/validation'

export function Login() {
  const { user, signIn } = useAuth()
  const from = (useLocation().state as { from?: string } | null)?.from
  const login = useMutation({ mutationFn: api.login, onSuccess: signIn })
  const { errors, formProps } = useForm(loginRules, login.mutate)

  if (user) return <Navigate to={from ?? '/dashboard'} replace />

  return (
    <AuthLayout title="Sign in" intro="Use the account the HR Manager approved.">
      <form className="grid gap-4" {...formProps}>
        <Problem error={login.error} />
        <TextField label="Email or username" name="username" autoComplete="username" autoFocus errors={errors} />
        <TextField label="Password" name="password" type="password" autoComplete="current-password" errors={errors} />
        <Button type="submit" size="lg" disabled={login.isPending}>
          {login.isPending ? 'Signing in…' : 'Sign in'}
        </Button>
      </form>
      <p className="mt-6 text-sm text-muted-foreground">
        No account yet?{' '}
        <Link to="/register" className="font-medium text-primary underline-offset-4 hover:underline">
          Request access
        </Link>
      </p>
    </AuthLayout>
  )
}
