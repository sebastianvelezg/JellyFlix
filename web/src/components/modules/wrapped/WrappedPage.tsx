import { useCallback, useState } from 'react'
import type { Session } from '../../../core'
import { getWrapped, hasWrapped, wrappedPeriod, wrappedYears, type CardLine, type Wrapped, type WrappedRank, type WrappedScope } from '../../../core/modules'
import { getLanguage, t } from '../../../i18n'
import { renderCard } from '../../../platform/web/wrappedCard'
import { StateMessage } from '../../StateMessage'
import type { Navigate } from '../../route'
import { showToast } from '../../toast'
import { useAsync } from '../../useAsync'
import { useModulesClient } from '../ModulesProvider'

const ACCENT = '#7c5cff'

/** The words on the picture to share: the figures, in the language of the app. */
export function cardLines(w: Wrapped, label: string): CardLine[] {
  const lines: CardLine[] = [
    { text: label, style: 'title' },
    { text: t('{hours} hours', { hours: w.hours }), style: 'number' },
    { text: `${t('{count} movies', { count: w.movies })} · ${t('{count} episodes', { count: w.episodes })}`, style: 'text' },
  ]
  const top = (title: string, ranks: WrappedRank[]) => {
    if (ranks.length === 0) return
    lines.push({ text: title, style: 'title' })
    for (const r of ranks.slice(0, 3)) lines.push({ text: `${r.name} · ${r.count}`, style: 'text' })
  }
  top(t('Top genres'), w.topGenres)
  top(t('Top series'), w.topSeries)
  top(t('Most watched movies'), w.topMovies)
  return lines
}

function Ranking({ title, ranks, go, kind }: { title: string; ranks: WrappedRank[]; go: Navigate; kind: 'movie' | 'show' | 'none' }) {
  if (ranks.length === 0) return null
  return (
    <section aria-label={title} className="glass rounded-2xl p-4">
      <h2 className="text-base font-semibold text-white">{title}</h2>
      <ol className="mt-2 space-y-1">
        {ranks.map((r, i) => (
          <li key={`${r.name}-${i}`} className="flex items-baseline justify-between gap-3 text-sm text-neutral-100">
            {r.id && kind !== 'none' ? (
              <button type="button" className="truncate text-left hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/70" onClick={() => go(kind === 'show' ? { page: 'show', id: r.id! } : { page: 'movie', id: r.id! })}>
                {i + 1}. {r.name}
              </button>
            ) : (
              <span className="truncate">
                {i + 1}. {r.name}
              </span>
            )}
            <span className="shrink-0 text-xs text-neutral-400">{r.count}</span>
          </li>
        ))}
      </ol>
    </section>
  )
}

function Report({ data, label, go }: { data: Wrapped; label: string; go: Navigate }) {
  const [saving, setSaving] = useState(false)
  async function download() {
    setSaving(true)
    const blob = await renderCard(cardLines(data, label), ACCENT)
    setSaving(false)
    if (!blob) return showToast({ message: t('This browser cannot make the picture.') })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `wrapped-${data.period.replace(/[^0-9-]/g, '')}.png`
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 10_000)
  }
  if (!hasWrapped(data)) return <p className="py-10 text-center text-neutral-400">{t('Nothing was played in this period.')}</p>
  const busiest = data.months ? Math.max(1, ...data.months.map((m) => m.count)) : 1
  return (
    <div className="space-y-4">
      <section aria-label={label} className="glass rounded-2xl p-6 text-center">
        <p className="text-sm uppercase tracking-[.25em] text-[var(--color-accent)]">{label}</p>
        <p className="mt-2 text-5xl font-extrabold text-white">{t('{hours} hours', { hours: data.hours })}</p>
        <p className="mt-2 text-sm text-neutral-300">
          {t('{count} movies', { count: data.movies })} · {t('{count} episodes', { count: data.episodes })}
        </p>
        <button type="button" className="btn mt-4" disabled={saving} onClick={() => void download()}>
          {t('Download as a picture')}
        </button>
      </section>
      <div className="grid gap-4 lg:grid-cols-3">
        <Ranking title={t('Top genres')} ranks={data.topGenres} go={go} kind="none" />
        <Ranking title={t('Top series')} ranks={data.topSeries} go={go} kind="show" />
        <Ranking title={t('Most watched movies')} ranks={data.topMovies} go={go} kind="movie" />
      </div>
      {data.months && (
        <section aria-label={t('Titles per month')} className="glass rounded-2xl p-4">
          <h2 className="text-base font-semibold text-white">{t('Titles per month')}</h2>
          <ul className="mt-3 flex h-28 gap-1.5">
            {data.months.map((m) => (
              <li key={m.month} className="flex h-full flex-1 flex-col items-center gap-1" title={`${m.month}: ${m.count}`}>
                <span aria-hidden="true" className="flex w-full flex-1 items-end">
                  <span className="w-full rounded-t bg-[var(--color-accent)]" style={{ height: `${Math.round((m.count / busiest) * 100)}%`, minHeight: m.count ? 4 : 1 }} />
                </span>
                <span className="text-[10px] text-neutral-400">{m.month.slice(5)}</span>
                <span className="sr-only">{m.count}</span>
              </li>
            ))}
          </ul>
        </section>
      )}
      {data.people && data.people.length > 0 && (
        <section aria-label={t('Who watched what')} className="glass rounded-2xl p-4">
          <h2 className="text-base font-semibold text-white">{t('Who watched what')}</h2>
          <ul className="mt-2 space-y-1 text-sm text-neutral-100">
            {data.people.map((p) => (
              <li key={p.name} className="flex justify-between gap-3">
                <span className="truncate">{p.name}</span>
                <span className="shrink-0 text-xs text-neutral-400">
                  {t('{count} titles', { count: p.titles })} · {t('{hours} hours', { hours: p.hours })}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}
      <p className="text-xs text-neutral-500">{t('A title counts in the month or year it was last played, and its hours once: Jellyfin does not keep more.')}</p>
      {data.truncated && <p role="status" className="text-xs text-amber-300">{t('Only the latest titles were read: the figures may be lower than the real ones.')}</p>}
    </div>
  )
}

function Result({ period, scope, label, go }: { period: string; scope: WrappedScope; label: string; go: Navigate }) {
  const { client } = useModulesClient()
  const load = useCallback(() => getWrapped(client, period, scope), [client, period, scope])
  const found = useAsync(load)
  if (found.state.status === 'loading') return <p role="status" className="py-16 text-center text-neutral-400">{t('Loading your Wrapped…')}</p>
  if (found.state.status === 'error') {
    return (
      <StateMessage kind="error" message={found.state.message}>
        <button type="button" className="btn" onClick={found.retry}>
          {t('Try again')}
        </button>
      </StateMessage>
    )
  }
  return <Report data={found.state.data} label={label} go={go} />
}

/** Your year or month in watching (and, for administrators, the household's), from what Jellyfin keeps. Read-only. */
export function WrappedPage({ go }: { session: Session; go: Navigate }) {
  const { isAdmin } = useModulesClient()
  const years = wrappedYears()
  const [year, setYear] = useState(years[0]!)
  const [month, setMonth] = useState(0)
  const [scope, setScope] = useState<WrappedScope>('me')
  const months = Array.from({ length: 12 }, (_, i) => new Intl.DateTimeFormat(getLanguage(), { month: 'long' }).format(new Date(2000, i, 1)))
  const label = month ? `${months[month - 1]} ${year}` : String(year)
  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end gap-3">
        <label className="text-sm text-neutral-300">
          {t('Year')}
          <select className="input mt-1 block" value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {years.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm text-neutral-300">
          {t('Month')}
          <select className="input mt-1 block" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
            <option value={0}>{t('The whole year')}</option>
            {months.map((m, i) => (
              <option key={m} value={i + 1}>
                {m}
              </option>
            ))}
          </select>
        </label>
        {isAdmin && (
          <label className="text-sm text-neutral-300">
            {t('Whose')}
            <select className="input mt-1 block" value={scope} onChange={(e) => setScope(e.target.value as WrappedScope)}>
              <option value="me">{t('Just me')}</option>
              <option value="household">{t('Everybody together')}</option>
            </select>
          </label>
        )}
      </div>
      <Result key={`${year}-${month}-${scope}`} period={wrappedPeriod(year, month)} scope={scope} label={label} go={go} />
    </div>
  )
}
