export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-'
  return value.replace('T', ' ').substring(0, 19)
}

export function safeText(value: string | null | undefined): string {
  return value == null || value === '' ? '-' : value
}
