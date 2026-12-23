import { toast } from 'sonner'
import { ApiError } from './api'

/**
 * Green: it worked. Amber: the person can put it right. Red: something failed.
 * An id keeps repeats of one message from piling up.
 */
export const notify = {
  success: (message: string) => toast.success(message),

  /** Takes down earlier complaints, once the person tries again. */
  clearProblems() {
    toast.dismiss('fields')
    toast.dismiss('error')
  },

  checkFields: () => toast.warning('Check the highlighted fields.', { id: 'fields' }),

  sessionEnded: () => toast.warning('Your session has ended. Sign in again.', { id: 'session' }),

  error(error: Error) {
    if (!(error instanceof ApiError)) toast.error('Something went wrong. Try again in a moment.', { id: 'error' })
    else if (error.sessionEnded) return // already announced
    else if (Object.keys(error.fields).length > 0) notify.checkFields()
    else if (error.status === 403) toast.warning(error.message, { id: 'error' })
    else toast.error(error.message, { id: 'error' })
  },
}
