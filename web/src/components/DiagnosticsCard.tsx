import { useState } from 'react'
import { CLIENT_VERSION, type Session } from '../core'
import { getLanguage, t } from '../i18n'
import { buildReport, recentErrors } from '../platform/web/diagnostics'
import { readPlayerPrefs } from '../platform/web/prefs'
import { Card } from './SettingsParts'
import { showToast } from './toast'

/** The report as text, from what is on this device now. */
function collect(session: Session): string {
  const prefs = readPlayerPrefs()
  return buildReport({
    appVersion: CLIENT_VERSION,
    language: getLanguage(),
    userAgent: navigator.userAgent,
    screen: `${window.screen.width}x${window.screen.height} @${window.devicePixelRatio}x`,
    online: navigator.onLine,
    installed: window.matchMedia?.('(display-mode: standalone)').matches === true,
    serviceWorker: !!navigator.serviceWorker?.controller,
    server: [session.serverName, session.serverVersion].filter(Boolean).join(' '),
    settings: {
      gapless: prefs.gapless,
      crossfadeSeconds: prefs.crossfadeSeconds,
      maxBitrateMbps: prefs.maxBitrateMbps,
      styledSubtitles: prefs.styledSubtitles,
      eqPreset: prefs.eqPreset,
      volumeLeveling: prefs.volumeLeveling,
      autoplayNext: prefs.autoplayNext,
      cinemaMode: prefs.cinemaMode,
    },
    errors: recentErrors(),
    now: Date.now(),
  })
}

/**
 * Settings > About: a report to copy and paste when asking for help. It is made here, from what is already on this device, and never sent
 * anywhere; it has no server address, account name, token or title.
 */
export function DiagnosticsCard({ session }: { session: Session }) {
  const [text, setText] = useState<string | null>(null)

  const make = async () => {
    const report = collect(session)
    setText(report)
    try {
      await navigator.clipboard.writeText(report)
      showToast({ message: t('Copied.') })
    } catch {
      // No clipboard (an address that is not secure): the text is there to select.
    }
  }

  return (
    <Card title={t('Diagnostic info')} description={t('A report to paste where you ask for help. It is made on this device and is not sent anywhere; it has no server address, account name or title.')}>
      <button type="button" className="btn" onClick={() => void make()}>
        {t('Copy diagnostic info')}
      </button>
      {text !== null && (
        <textarea
          readOnly
          aria-label={t('Diagnostic info')}
          value={text}
          rows={12}
          onFocus={(e) => e.currentTarget.select()}
          className="w-full rounded-xl border border-white/10 bg-black/40 p-3 font-mono text-xs text-neutral-200"
        />
      )}
    </Card>
  )
}
