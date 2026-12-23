import { useEffect, useState } from 'react'
import type { Session } from '../../../core'
import { getLibraryHealth, HEALTH_ORDER, HEALTH_POLL_MS, isScanning, type HealthCheck, type HealthCheckId, type HealthIssue, type LibraryHealth } from '../../../core/modules'
import { getLanguage, getLocale, t, tr } from '../../../i18n'
import { CheckIcon } from '../../icons'
import { StateMessage } from '../../StateMessage'
import type { Navigate } from '../../route'
import { errorText } from '../../useAsync'
import { useModulesClient } from '../ModulesProvider'

const TEXT: Record<HealthCheckId, { title: string; hint: string }> = {
  noPoster: { title: tr('No cover'), hint: tr('Movies and series that have no picture. Identify them or add one in the editor.') },
  noSubtitles: { title: tr('No subtitles in your language'), hint: tr('Movies, and series with any episode, that have no subtitle track in the language of this app.') },
  duplicates: { title: tr('Duplicates'), hint: tr('The same movie or series twice (same TMDb number, or same name and year).') },
  missingEpisodes: { title: tr('Missing episodes'), hint: tr('Episodes Jellyfin knows about and the library does not have.') },
  likelyConverted: { title: tr('Likely to be converted'), hint: tr('Files that most players cannot play as they are (an old video codec, 10-bit H.264, DTS or TrueHD sound). A guess from the codecs: what a given player does can differ.') },
}

function Issue({ issue, go }: { issue: HealthIssue; go: Navigate }) {
  const label = [issue.name, issue.year].filter(Boolean).join(' · ')
  return (
    <li>
      <button type="button" className="flex w-full items-baseline justify-between gap-3 rounded-lg px-2 py-1.5 text-left text-sm text-neutral-100 hover:bg-white/5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/70" onClick={() => go(issue.kind === 'Series' ? { page: 'show', id: issue.id } : { page: 'movie', id: issue.id })}>
        <span className="truncate">{label}</span>
        {issue.detail && <span className="shrink-0 text-xs text-neutral-400">{t(issue.detail)}</span>}
      </button>
    </li>
  )
}

function Check({ check, go }: { check: HealthCheck; go: Navigate }) {
  const text = TEXT[check.id]
  return (
    <section aria-label={t(text.title)} className="glass rounded-2xl p-5">
      <h2 className="flex items-center gap-3 text-lg font-semibold text-white">
        <span className={`flex h-8 min-w-8 items-center justify-center rounded-full px-2.5 text-sm font-semibold tabular-nums ${check.count === 0 ? 'bg-emerald-500/15 text-emerald-300' : 'bg-amber-500/15 text-amber-300'}`}>
          {check.count === 0 ? <CheckIcon /> : check.count}
        </span>
        {t(text.title)}
      </h2>
      <p className="mt-2 text-sm leading-relaxed text-neutral-400">{t(text.hint)}</p>
      {check.count === 0 ? (
        <p className="mt-3 text-sm text-neutral-300">{t('Nothing found.')}</p>
      ) : (
        <ul className="mt-2 max-h-72 overflow-y-auto">
          {check.samples.map((issue) => (
            <Issue key={`${issue.kind}:${issue.id}`} issue={issue} go={go} />
          ))}
          {check.count > check.samples.length && <li className="px-2 py-1.5 text-xs text-neutral-400">{t('and {count} more', { count: check.count - check.samples.length })}</li>}
        </ul>
      )}
    </section>
  )
}

/** For administrators: what a scan of the library found (covers, subtitles, duplicates, missing episodes, files that get converted). It only reads. */
export function HealthPage({ go }: { session: Session; go: Navigate }) {
  const { client } = useModulesClient()
  const language = getLanguage()
  const [round, setRound] = useState(0)
  const [scan, setScan] = useState<{ status: 'scanning'; scanned: number } | { status: 'error'; message: string } | { status: 'ready'; data: LibraryHealth }>({ status: 'scanning', scanned: 0 })
  // A scan of a big library takes minutes: it is started, and asked about every few seconds until it is done.
  useEffect(() => {
    let cancelled = false
    let timer: ReturnType<typeof setTimeout> | undefined
    const ask = () =>
      getLibraryHealth(client, language)
        .then((answer) => {
          if (cancelled) return
          if (isScanning(answer)) {
            setScan({ status: 'scanning', scanned: answer.scanned })
            timer = setTimeout(ask, HEALTH_POLL_MS)
          } else setScan({ status: 'ready', data: answer })
        })
        .catch((e: unknown) => {
          if (!cancelled) setScan({ status: 'error', message: errorText(e) })
        })
    void ask()
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
  }, [client, language, round])
  const retry = () => {
    setScan({ status: 'scanning', scanned: 0 })
    setRound((n) => n + 1)
  }
  if (scan.status === 'scanning') {
    return (
      <p role="status" className="flex flex-col items-center gap-5 py-20 text-center text-neutral-300">
        <span aria-hidden="true" className="skeleton h-1.5 w-56 rounded-full" />
        {scan.scanned > 0 ? t('Scanning the library… {count} items read.', { count: scan.scanned.toLocaleString(getLocale()) }) : t('Scanning the library…')}
      </p>
    )
  }
  if (scan.status === 'error') {
    return (
      <StateMessage kind="error" message={scan.message}>
        <button type="button" className="btn" onClick={retry}>
          {t('Try again')}
        </button>
      </StateMessage>
    )
  }
  const { data } = scan
  const ordered = HEALTH_ORDER.map((id) => data.checks.find((c) => c.id === id)).filter((c): c is HealthCheck => !!c)
  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 text-sm text-neutral-300">
        <span>{t('Scanned {count} items.', { count: data.scanned.toLocaleString(getLocale()) })}</span>
        <button type="button" className="btn" onClick={retry}>
          {t('Scan again')}
        </button>
      </div>
      {data.truncated && <p role="status" className="text-sm text-amber-300">{t('The library is bigger than one scan reads: only the first items were checked.')}</p>}
      <div className="grid items-start gap-4 lg:grid-cols-2">
        {ordered.map((check) => (
          <Check key={check.id} check={check} go={go} />
        ))}
      </div>
    </div>
  )
}
