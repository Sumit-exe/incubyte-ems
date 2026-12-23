import { useMutation, useQueryClient } from '@tanstack/react-query'

/** Saves, refreshes everything on screen, then continues. Failures are announced by Providers. */
export function useSave<Input, Result>(save: (input: Input) => Promise<Result>, onSaved: (result: Result) => void) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: save,
    onSuccess: async (result) => {
      await queryClient.invalidateQueries()
      onSaved(result)
    },
  })
}
