import { useCallback } from 'react'
import { getRatings, RATING_LABELS, sortRatings } from '../../core/modules'
import { getLocale, t } from '../../i18n'
import { useAsync } from '../useAsync'
import { useModules } from './ModulesProvider'

function Scores({ type, tmdbId }: { type: 'movie' | 'tv'; tmdbId: number }) {
  const { state } = useModules()
  const client = state.status === 'ready' ? state.client : null
  const load = useCallback(() => (client ? getRatings(client, type, tmdbId) : Promise.reject(new Error('No container.'))), [client, type, tmdbId])
  const found = useAsync(load)
  // Nothing at all is shown while it loads, when it fails or when nobody has scored the title: the page is whole without it.
  if (found.state.status !== 'ready') return null
  const ratings = sortRatings(found.state.data.ratings)
  if (ratings.length === 0) return null
  return (
    <ul className="rise rise-2 mt-3 flex flex-wrap gap-1.5" aria-label={t('Ratings from other sites')}>
      {ratings.map((r) => (
        <li key={r.source} className="chip" title={r.votes ? t('{count} votes', { count: r.votes.toLocaleString(getLocale()) }) : undefined}>
          <span className="font-semibold text-white">{r.score}</span>
          <span className="ml-1 text-neutral-300">{RATING_LABELS[r.source]}</span>
        </li>
      ))}
    </ul>
  )
}

/**
 * Scores from other sites (IMDb, Rotten Tomatoes...) on a title's page, from the modules container's ratings module. Without that
 * module (or without a TMDb id for the title) it draws nothing and asks nothing.
 */
export function ExternalRatings({ tmdbId, isSeries }: { tmdbId: number | undefined; isSeries: boolean }) {
  const { state } = useModules()
  if (tmdbId === undefined || state.status !== 'ready') return null
  if (!state.manifest.modules.some((m) => m.id === 'ratings' && m.state === 'ready')) return null
  return <Scores type={isSeries ? 'tv' : 'movie'} tmdbId={tmdbId} />
}
