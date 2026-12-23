import { useSearchParams } from 'react-router'

/** Filters, sorting and the page number live in the address, so a view can be bookmarked. */
export function useAddressFilters() {
  const [params, setParams] = useSearchParams()

  /** An empty value removes the setting. Anything but a page change returns to the first page. */
  function change(settings: Record<string, string>) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        next.delete('page')
        for (const [name, value] of Object.entries(settings)) {
          if (value) next.set(name, value)
          else next.delete(name)
        }
        return next
      },
      { replace: true },
    )
  }

  function goToPage(page: number) {
    change({ page: page === 0 ? '' : String(page) })
    window.scrollTo({ top: 0 })
  }

  return { params, change, goToPage }
}
