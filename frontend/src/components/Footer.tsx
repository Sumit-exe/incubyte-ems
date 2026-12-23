import { AUTHOR, LINKS } from '@/lib/links'

export function Footer() {
  return (
    <footer className="border-t bg-background">
      <div className="mx-auto flex max-w-6xl flex-col gap-3 px-4 py-6 text-sm text-muted-foreground sm:flex-row sm:items-center sm:justify-between">
        <p>
          Built by <span className="font-medium text-foreground">{AUTHOR}</span>. All people shown are synthetic.
        </p>
        <nav aria-label="Project links" className="flex flex-wrap gap-x-5 gap-y-1">
          {LINKS.map((link) => (
            <a
              key={link.label}
              href={link.href}
              target="_blank"
              rel="noreferrer"
              className="py-1 underline-offset-4 hover:text-foreground hover:underline"
            >
              {link.label}
            </a>
          ))}
        </nav>
      </div>
    </footer>
  )
}
