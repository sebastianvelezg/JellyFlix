import { useCallback, useState } from 'react'
import { itemImageUrl, type Session } from '../../../core'
import { getWrapped, hasWrapped, wrappedPeriod, wrappedYears, type CardLine, type Wrapped, type WrappedRank, type WrappedScope } from '../../../core/modules'
import { getLocale, t } from '../../../i18n'
import { renderCard } from '../../../platform/web/wrappedCard'
import { DownloadIcon } from '../../icons'
import { Img } from '../../Img'
import { StateMessage } from '../../StateMessage'
import type { Navigate } from '../../route'
import { showToast } from '../../toast'
import { useAsync } from '../../useAsync'
import { useModulesClient } from '../ModulesProvider'

/** Only for a page without the app's own colours. */
const ACCENT = '#4d8dff'

const figure = (n: number): string => n.toLocaleString(getLocale())

/** The words on the picture to share: the figures, in the language of the app. */
export function cardLines(w: Wrapped, label: string): CardLine[] {
  const lines: CardLine[] = [
    { text: label, style: 'title' },
    { text: t('{hours} hours', { hours: figure(w.hours) }), style: 'number' },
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

/** The colour of the picture to share: the accent the person chose for the app. */
const accentNow = (): string => getComputedStyle(document.documentElement).getPropertyValue('--color-accent').trim() || ACCENT

const PANEL = 'glass rounded-2xl p-5'

/** The kinds watched most, each with a bar as long as its share of the first one. */
function Genres({ ranks }: { ranks: WrappedRank[] }) {
  if (ranks.length === 0) return null
  const most = Math.max(1, ...ranks.map((r) => r.count))
  return (
    <section aria-label={t('Top genres')} className={PANEL}>
      <h2 className="text-lg font-semibold text-white">{t('Top genres')}</h2>
      <ol className="mt-4 space-y-3">
        {ranks.map((r) => (
          <li key={r.name} className="text-sm">
            <span className="flex justify-between gap-3">
              <span className="truncate text-neutral-100">{r.name}</span>
              <span className="shrink-0 tabular-nums text-neutral-400">{r.count}</span>
            </span>
            <span aria-hidden="true" className="mt-1.5 block h-1.5 overflow-hidden rounded-full bg-white/10">
              <span className="block h-full rounded-full bg-[var(--color-accent)]" style={{ width: `${(r.count / most) * 100}%` }} />
            </span>
          </li>
        ))}
      </ol>
    </section>
  )
}

/** The titles watched most, with their posters; each opens its page. */
function Ranking({ title, ranks, go, kind, session }: { title: string; ranks: WrappedRank[]; go: Navigate; kind: 'movie' | 'show'; session: Session }) {
  if (ranks.length === 0) return null
  const row = (r: WrappedRank, i: number) => (
    <>
      <span className="w-5 shrink-0 text-center text-base font-semibold tabular-nums text-neutral-400">{i + 1}</span>
      <span aria-hidden="true" className="h-14 w-[2.35rem] shrink-0 overflow-hidden rounded-md bg-[var(--color-surface-3)]">
        {r.id && <Img session={session} src={itemImageUrl(session.serverUrl, r.id, 'Primary', { width: 120 })} className="h-full w-full object-cover" fallback={null} />}
      </span>
      <span className="min-w-0 flex-1 truncate text-neutral-100">{r.name}</span>
      <span className="shrink-0 tabular-nums text-neutral-400">{r.count}</span>
    </>
  )
  const line = 'flex w-full items-center gap-3 rounded-xl p-1.5 text-left text-sm'
  return (
    <section aria-label={title} className={PANEL}>
      <h2 className="text-lg font-semibold text-white">{title}</h2>
      <ol className="-mx-1.5 mt-3 space-y-1">
        {ranks.map((r, i) => (
          <li key={`${r.name}-${i}`}>
            {r.id ? (
              <button type="button" className={`${line} transition hover:bg-white/[.07]`} onClick={() => go(kind === 'show' ? { page: 'show', id: r.id! } : { page: 'movie', id: r.id! })}>
                {row(r, i)}
              </button>
            ) : (
              <span className={line}>{row(r, i)}</span>
            )}
          </li>
        ))}
      </ol>
    </section>
  )
}

/** One bar for each month, with its number on top of it: nothing has to be pointed at to be read. */
function Months({ months }: { months: NonNullable<Wrapped['months']> }) {
  const busiest = Math.max(1, ...months.map((m) => m.count))
  const short = new Intl.DateTimeFormat(getLocale(), { month: 'short' })
  return (
    <section aria-label={t('Titles per month')} className={PANEL}>
      <h2 className="text-lg font-semibold text-white">{t('Titles per month')}</h2>
      <ul className="mt-4 flex h-44 gap-1.5 sm:gap-3">
        {months.map((m) => (
          <li key={m.month} className="flex h-full min-w-0 flex-1 flex-col items-center gap-1.5 text-xs">
            {/* The bars share the room above the names of the months; the number stands on its bar, inside that room (1.5rem of it). */}
            <span className="flex w-full flex-1 flex-col items-center justify-end gap-1.5">
              <span className={`tabular-nums ${m.count ? 'text-neutral-200' : 'text-neutral-500'}`}>{m.count}</span>
              <span aria-hidden="true" className="w-full max-w-10 rounded-t-md bg-[var(--color-accent)]" style={{ height: `calc((100% - 1.5rem) * ${m.count / busiest})`, minHeight: 2, opacity: m.count ? 1 : 0.25 }} />
            </span>
            <span className="w-full truncate text-center text-neutral-400">{short.format(new Date(2000, Number(m.month.slice(5)) - 1, 1)).replace('.', '')}</span>
          </li>
        ))}
      </ul>
    </section>
  )
}

function Report({ data, label, go, session }: { data: Wrapped; label: string; go: Navigate; session: Session }) {
  const [saving, setSaving] = useState(false)
  async function download() {
    setSaving(true)
    const blob = await renderCard(cardLines(data, label), accentNow())
    setSaving(false)
    if (!blob) return showToast({ message: t('This browser cannot make the picture.') })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `wrapped-${data.period.replace(/[^0-9-]/g, '')}.png`
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 10_000)
  }
  if (!hasWrapped(data)) return <StateMessage kind="empty" size="section" message={t('Nothing was played in this period.')} />
  return (
    <div className="space-y-4">
      <section aria-label={label} className="flex flex-wrap items-end justify-between gap-x-8 gap-y-5 rounded-2xl border border-white/10 bg-[radial-gradient(100%_180%_at_0%_0%,color-mix(in_srgb,var(--color-accent)_30%,transparent),transparent_70%)] bg-[var(--color-surface)] p-6 sm:p-8">
        <div>
          <p className="text-base font-medium text-neutral-200">{label}</p>
          <p className="mt-1 text-5xl font-bold tracking-tight text-white sm:text-7xl">{t('{hours} hours', { hours: figure(data.hours) })}</p>
          <p className="mt-3 text-base text-neutral-300">
            {t('{count} movies', { count: data.movies })} · {t('{count} episodes', { count: data.episodes })}
          </p>
        </div>
        <button type="button" className="btn-primary" disabled={saving} onClick={() => void download()}>
          <DownloadIcon />
          {t('Download as a picture')}
        </button>
      </section>
      <div className="grid items-start gap-4 lg:grid-cols-3">
        <Ranking title={t('Top series')} ranks={data.topSeries} go={go} kind="show" session={session} />
        <Ranking title={t('Most watched movies')} ranks={data.topMovies} go={go} kind="movie" session={session} />
        <Genres ranks={data.topGenres} />
      </div>
      {data.months && <Months months={data.months} />}
      {data.people && data.people.length > 0 && (
        <section aria-label={t('Who watched what')} className={PANEL}>
          <h2 className="text-lg font-semibold text-white">{t('Who watched what')}</h2>
          <ul className="mt-3 divide-y divide-white/[.07] text-sm text-neutral-100">
            {data.people.map((p) => (
              <li key={p.name} className="flex justify-between gap-3 py-2.5">
                <span className="truncate">{p.name}</span>
                <span className="shrink-0 text-neutral-400">
                  {t('{count} titles', { count: p.titles })} · {t('{hours} hours', { hours: figure(p.hours) })}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}
      <p className="text-xs text-neutral-500">{t('A title counts in the month or year it was last played, and its hours once: Jellyfin does not keep more.')}</p>
      {data.truncated && <p role="status" className="text-sm text-amber-300">{t('Only the latest titles were read: the figures may be lower than the real ones.')}</p>}
    </div>
  )
}

function Result({ period, scope, label, go, session }: { period: string; scope: WrappedScope; label: string; go: Navigate; session: Session }) {
  const { client } = useModulesClient()
  const load = useCallback(() => getWrapped(client, period, scope), [client, period, scope])
  const found = useAsync(load)
  if (found.state.status === 'loading') {
    return (
      <div role="status" aria-label={t('Loading your Wrapped…')} className="space-y-4">
        <div className="skeleton h-52" />
        <div className="grid gap-4 lg:grid-cols-3">
          <div className="skeleton h-72" />
          <div className="skeleton h-72" />
          <div className="skeleton h-72" />
        </div>
      </div>
    )
  }
  if (found.state.status === 'error') {
    return (
      <StateMessage kind="error" message={found.state.message}>
        <button type="button" className="btn" onClick={found.retry}>
          {t('Try again')}
        </button>
      </StateMessage>
    )
  }
  return <Report data={found.state.data} label={label} go={go} session={session} />
}

/** Your year or month in watching (and, for administrators, the household's), from what Jellyfin keeps. Read-only. */
export function WrappedPage({ session, go }: { session: Session; go: Navigate }) {
  const { isAdmin } = useModulesClient()
  const years = wrappedYears()
  const [year, setYear] = useState(years[0]!)
  const [month, setMonth] = useState(0)
  const [scope, setScope] = useState<WrappedScope>('me')
  const months = Array.from({ length: 12 }, (_, i) => new Intl.DateTimeFormat(getLocale(), { month: 'long' }).format(new Date(2000, i, 1)))
  const label = month ? `${months[month - 1]} ${year}` : String(year)
  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end gap-4">
        <label className="text-sm text-neutral-300">
          {t('Year')}
          <select className="select mt-1.5 block" value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {years.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm text-neutral-300">
          {t('Month')}
          <select className="select mt-1.5 block" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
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
            <select className="select mt-1.5 block" value={scope} onChange={(e) => setScope(e.target.value as WrappedScope)}>
              <option value="me">{t('Just me')}</option>
              <option value="household">{t('Everybody together')}</option>
            </select>
          </label>
        )}
      </div>
      <Result key={`${year}-${month}-${scope}`} period={wrappedPeriod(year, month)} scope={scope} label={label} go={go} session={session} />
    </div>
  )
}
