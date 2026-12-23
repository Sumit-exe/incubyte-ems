/** Saves a file through the browser. A plain link cannot, because the API needs the sign-in token. */
export function saveFile(file: Blob, name: string) {
  const link = document.createElement('a')
  link.href = URL.createObjectURL(file)
  link.download = name
  link.click()
  // Later, because some browsers read the file only after this function has ended.
  setTimeout(() => URL.revokeObjectURL(link.href), 60_000)
}
