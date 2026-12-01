/**
 * A report for when something does not work, that the person can read, copy and paste where they ask for help. It is made on this device, from
 * what is already here, and it is never sent anywhere by the app. It leaves out what is private: no server address, no account name, no token and no
 * title of anything watched.
 */

/** How many of the latest errors are kept (in memory only: closing the page forgets them). */
const KEEP = 20
const MAX_LENGTH = 300

export interface RecordedError {
  at: number
  kind: 'error' | 'promise' | 'render'
  message: string
}

const recorded: RecordedError[] = []

/**
 * A message made safe to show to somebody else: an address loses its host (the server's) and its query and hash (where a token or an id
 * would be), a token in any of the shapes the app and Jellyfin use is hidden, and it is cut to a reasonable length.
 */
export function cleanMessage(message: string): string {
  return message
    .replace(/(https?:\/\/)[^\s"'<>/?#]+/g, '$1<server>')
    .replace(/(https?:\/\/<server>[^\s"'<>?#]*)[?#][^\s"'<>]*/g, '$1')
    .replace(/(api_?key|access_?token|token)(=|":\s*")[^&\s"']+/gi, '$1$2***')
    .replace(/Token="[^"]*"/gi, 'Token="***"')
    .replace(/Bearer\s+[A-Za-z0-9._~+/-]+=*/g, 'Bearer ***')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, MAX_LENGTH)
}

export function recordError(kind: RecordedError['kind'], message: unknown, at = Date.now()): void {
  const text = cleanMessage(message instanceof Error ? `${message.name}: ${message.message}` : String(message))
  if (!text) return
  recorded.push({ at, kind, message: text })
  if (recorded.length > KEEP) recorded.shift()
}

export function recentErrors(): readonly RecordedError[] {
  return recorded
}

export function clearRecordedErrors(): void {
  recorded.length = 0
}

/** Starts listening for the errors the page does not catch. */
export function captureErrors(target: Window = window): void {
  target.addEventListener('error', (event) => recordError('error', event.error ?? event.message))
  target.addEventListener('unhandledrejection', (event) => recordError('promise', event.reason))
}

export interface ReportInput {
  appVersion: string
  language: string
  userAgent: string
  screen: string
  online: boolean
  installed: boolean
  serviceWorker: boolean
  /** The server's product name and version (not its address). */
  server: string
  /** Settings that change what plays and how, by name (nothing private). */
  settings: Record<string, string | number | boolean>
  errors: readonly RecordedError[]
  now: number
}

/** The report, as plain text. */
export function buildReport(input: ReportInput): string {
  const lines = [
    'Jellyflix diagnostic report',
    `Made: ${new Date(input.now).toISOString()}`,
    '',
    `App: Jellyflix Web ${input.appVersion}`,
    `Server: ${input.server || 'unknown'}`,
    `Language: ${input.language}`,
    `Browser: ${input.userAgent}`,
    `Screen: ${input.screen}`,
    `Online: ${input.online ? 'yes' : 'no'}`,
    `Installed as an app: ${input.installed ? 'yes' : 'no'}`,
    `Offline copy (service worker): ${input.serviceWorker ? 'active' : 'none'}`,
    '',
    'Settings:',
    ...Object.entries(input.settings).map(([name, value]) => `  ${name}: ${String(value)}`),
    '',
    input.errors.length === 0 ? 'Errors since the page was opened: none' : `Errors since the page was opened (${input.errors.length}, newest last):`,
    ...input.errors.map((e) => `  ${new Date(e.at).toISOString().slice(11, 19)} ${e.kind}: ${e.message}`),
    '',
    'Nothing in this report leaves this device unless you send it yourself. It has no server address, account name, token or title.',
  ]
  return lines.join('\n')
}
