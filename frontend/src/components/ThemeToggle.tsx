import { Moon, Sun } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { setDark, useIsDark } from '@/lib/theme'

export function ThemeToggle() {
  const dark = useIsDark()
  const label = dark ? 'Switch to light mode' : 'Switch to dark mode'
  return (
    <Button variant="ghost" size="icon" aria-label={label} title={label} onClick={() => setDark(!dark)}>
      {dark ? <Sun aria-hidden /> : <Moon aria-hidden />}
    </Button>
  )
}
