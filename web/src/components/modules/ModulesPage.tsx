import { lazy, Suspense, useCallback, useEffect, type ReactNode } from 'react'
import { itemImageUrl, type Session } from '../../core'
import { listChannels, myRooms, type ModuleInfo } from '../../core/modules'
import { t, tr } from '../../i18n'
import { BackIcon, ChartIcon, HealthIcon, PeopleIcon, SearchIcon, TvIcon } from '../icons'
import { Img } from '../Img'
import { StateMessage } from '../StateMessage'
import type { Navigate, ModuleKey, Route } from '../route'
import { useAsync } from '../useAsync'
import { useModules, useModulesClient } from './ModulesProvider'
import { PosterFan } from './PosterFan'

const ChannelsPage = lazy(() => import('./channels/ChannelsPage').then((m) => ({ default: m.ChannelsPage })))
const MatchPage = lazy(() => import('./match/MatchPage').then((m) => ({ default: m.MatchPage })))
const WrappedPage = lazy(() => import('./wrapped/WrappedPage').then((m) => ({ default: m.WrappedPage })))
const HealthPage = lazy(() => import('./health/HealthPage').then((m) => ({ default: m.HealthPage })))
const SeerrPage = lazy(() => import('./seerr/SeerrPage').then((m) => ({ default: m.SeerrPage })))

const MODULE_ICON: Record<ModuleKey, () => ReactNode> = { channels: TvIcon, match: PeopleIcon, wrapped: ChartIcon, health: HealthIcon, seerr: SearchIcon }

/** The two that are something to watch or to play tonight: they get a big card with a picture. The others are tools, in smaller ones. */
const FEATURED: readonly string[] = ['channels', 'match']

const MODULE_TEXT: Record<ModuleKey, { title: string; description: string; action: string }> = {
  channels: {
    title: tr('Retro TV'),
    description: tr('Channels made from your own library, with a guide: a marathon of one anime, Saturdays of Marvel, horror at midnight. Tune in and it is already running, at the right minute.'),
    action: tr('Open the channels'),
  },
  match: {
    title: tr('Match'),
    description: tr('Swipe films with someone, each on your own phone, until you agree on one. Then press play.'),
    action: tr('Start a Match'),
  },
  wrapped: {
    title: tr('Wrapped'),
    description: tr('Your year or month in watching: how much, which kinds, which series. Worked out from what Jellyfin keeps, and you can keep it as a picture.'),
    action: tr('See my Wrapped'),
  },
  health: {
    title: tr('Library health'),
    description: tr('For administrators: covers, subtitles, duplicates, missing episodes and files that get converted, found by reading the library. It changes nothing.'),
    action: tr('Check the library'),
  },
  seerr: {
    title: tr('Seerr'),
    description: tr('Look up movies and series that your library does not have yet and ask for them, with your own Seerr account and its limits.'),
    action: tr('Search and request'),
  },
}

/**
 * The page of extra modules: what the modules container offers, as cards. Each module opens in its own page below it. This page only
 * exists when a modules container answered; without one the address leads back to the main page.
 */
export function ModulesPage({
  session,
  module,
  join,
  query,
  go,
  back,
  homeRoute,
}: {
  session: Session
  module?: ModuleKey
  /** The code in an invitation link: Match joins that room. */
  join?: string
  /** The text a search was handed over with (the Seerr module starts with it searched). */
  query?: string
  go: Navigate
  back: (fallback: Route) => void
  homeRoute: Route
}) {
  const { state } = useModules()

  if (state.status === 'checking') {
    return (
      <p role="status" className="py-24 text-center text-neutral-400">
        {t('Loading…')}
      </p>
    )
  }
  if (state.status === 'incompatible') {
    return (
      <StateMessage kind="error" message={t('The modules container (version {version}) and this app do not speak the same version. Update both to the latest release.', { version: state.version || '?' })}>
        <button type="button" className="btn" onClick={() => back(homeRoute)}>
          {t('Back')}
        </button>
      </StateMessage>
    )
  }
  if (state.status !== 'ready') return <Gone go={go} homeRoute={homeRoute} />

  // Library health reads the whole library: it is for administrators, and nobody else is offered it.
  const on = state.manifest.modules.filter((m) => m.id in MODULE_TEXT && (m.id !== 'health' || state.manifest.user.isAdmin))

  if (module) {
    const info = on.find((m) => m.id === module)
    if (!info) {
      return (
        <StateMessage kind="empty" message={t('That module is not turned on in the modules container.')}>
          <button type="button" className="btn" onClick={() => go({ page: 'modules' })}>
            {t('Modules')}
          </button>
        </StateMessage>
      )
    }
    return (
      <div className="mx-auto max-w-6xl space-y-6 py-6">
        <div>
          <button type="button" className="btn-ghost -ml-3 text-neutral-400 [&>svg]:h-4 [&>svg]:w-4" onClick={() => go({ page: 'modules' })}>
            <BackIcon />
            {t('Modules')}
          </button>
          <h1 className="mt-1 text-2xl font-semibold tracking-tight text-white sm:text-3xl">{t(MODULE_TEXT[module].title)}</h1>
        </div>
        <Suspense fallback={<p role="status" className="py-16 text-center text-neutral-400">{t('Loading…')}</p>}>
          {module === 'channels' && <ChannelsPage session={session} go={go} />}
          {module === 'match' && <MatchPage session={session} go={go} join={join} />}
          {module === 'wrapped' && <WrappedPage session={session} go={go} />}
          {module === 'health' && <HealthPage session={session} go={go} />}
          {module === 'seerr' &&
            (info.state === 'ready' ? (
              <SeerrPage session={session} go={go} {...(query ? { initialQuery: query } : {})} />
            ) : (
              <StateMessage kind="error" message={info.detail ? t(info.detail) : t('This module needs setup.')} />
            ))}
        </Suspense>
      </div>
    )
  }

  const open = (id: string) => go({ page: 'modules', module: id as ModuleKey })
  const big = on.filter((m) => FEATURED.includes(m.id))
  const small = on.filter((m) => !FEATURED.includes(m.id))
  return (
    <div className="mx-auto max-w-6xl space-y-6 py-6">
      <header>
        <h1 className="text-2xl font-semibold tracking-tight text-white sm:text-3xl">{t('Modules')}</h1>
        <p className="mt-1 text-sm text-neutral-400">{t('Extras that run on your own modules container. Nothing here changes the rest of the app.')}</p>
      </header>
      {on.length === 0 && <StateMessage kind="empty" message={t('No module is turned on. Turn them on in the modules container (JELLYFLIX_MODULES).')} size="section" />}
      {big.length > 0 && (
        <ul className="grid gap-4 sm:grid-cols-2 sm:[&>li:only-child]:col-span-2">
          {big.map((m) => (m.id === 'channels' ? <RetroCard key={m.id} session={session} info={m} onOpen={() => open(m.id)} /> : <MatchModuleCard key={m.id} session={session} info={m} onOpen={() => open(m.id)} />))}
        </ul>
      )}
      {small.length > 0 && (
        <ul className="grid gap-4 md:grid-cols-[repeat(auto-fit,minmax(18rem,1fr))]">
          {small.map((m) => (
            <ToolCard key={m.id} info={m} onOpen={() => open(m.id)} />
          ))}
        </ul>
      )}
    </div>
  )
}

const CARD = 'group relative overflow-hidden rounded-2xl border border-white/10 bg-[var(--color-surface)] transition duration-200 hover:border-white/25 focus-within:border-white/30 motion-reduce:transition-none'

/** Why a module that is turned on cannot be used yet. */
function NotReady({ info }: { info: ModuleInfo }) {
  return info.state === 'ready' ? null : <p className="text-sm text-amber-300">{info.detail ? t(info.detail) : t('This module needs setup.')}</p>
}

/** A module with a picture on top that melts into the card, what it is, and what is going on in it right now. The whole card opens it. */
function FeatureCard({ info, picture, now, onOpen }: { info: ModuleInfo; picture: ReactNode; now: string | null; onOpen: () => void }) {
  const text = MODULE_TEXT[info.id as ModuleKey]
  const Icon = MODULE_ICON[info.id as ModuleKey]
  return (
    <li className={`${CARD} flex flex-col`}>
      <div aria-hidden="true" className="relative h-44 overflow-hidden sm:h-56">
        {picture}
        <div className="absolute inset-0 z-20 bg-gradient-to-t from-[var(--color-surface)] via-[var(--color-surface)]/30 to-transparent" />
      </div>
      <div className="flex flex-1 flex-col gap-2 px-5 pb-5 sm:px-6 sm:pb-6">
        <h2 className="flex items-center gap-2.5 text-xl font-semibold tracking-tight text-white">
          <Icon />
          {t(text.title)}
        </h2>
        <p className="text-sm leading-relaxed text-neutral-400">{t(text.description)}</p>
        <NotReady info={info} />
        <div className="mt-auto flex flex-wrap items-center justify-between gap-x-4 gap-y-3 pt-3">
          <button type="button" className="btn-primary after:absolute after:inset-0 after:content-['']" onClick={onOpen}>
            {t(text.action)}
          </button>
          {now && <p className="min-w-0 max-w-full truncate text-sm font-medium text-[var(--color-accent)]">{now}</p>}
        </div>
      </div>
    </li>
  )
}

/** Retro TV, showing the picture of what is on right now on one of the channels. */
function RetroCard({ session, info, onOpen }: { session: Session; info: ModuleInfo; onOpen: () => void }) {
  const { client } = useModulesClient()
  const load = useCallback(() => listChannels(client), [client])
  const { state } = useAsync(load)
  const live = state.status === 'ready' ? state.data.filter((c) => c.enabled && c.now && !c.now.unavailable) : []
  const on = live.find((c) => c.favorite) ?? live[0]
  const show = on?.now
  return (
    <FeatureCard
      info={info}
      onOpen={onOpen}
      now={show ? t('On now: {title}', { title: show.title }) : null}
      picture={
        <>
          <div className="absolute inset-0" style={{ background: `radial-gradient(90% 120% at 70% 0%, color-mix(in srgb, ${on?.color ?? 'var(--color-accent)'} 55%, transparent), transparent 75%)` }} />
          {show && <Img session={session} src={itemImageUrl(session.serverUrl, show.seriesId ?? show.itemId, 'Backdrop', { width: 960 })} className="absolute inset-0 h-full w-full object-cover object-top" fallback={null} />}
        </>
      }
    />
  )
}

/** Match, with three posters of the library, and who is waiting when a Match was left halfway. */
function MatchModuleCard({ session, info, onOpen }: { session: Session; info: ModuleInfo; onOpen: () => void }) {
  const { client } = useModulesClient()
  const load = useCallback(() => myRooms(client), [client])
  const { state } = useAsync(load)
  const room = state.status === 'ready' ? state.data.find((r) => r.phase !== 'done' && r.members.length > 0) : undefined
  return (
    <FeatureCard
      info={info}
      onOpen={onOpen}
      now={room ? `${t('In progress')} \u00b7 ${room.members.join(', ')}` : null}
      picture={
        <>
          <div className="absolute inset-0 bg-[radial-gradient(80%_110%_at_50%_0%,color-mix(in_srgb,var(--color-accent)_38%,transparent),transparent_75%)]" />
          <PosterFan session={session} className="absolute inset-x-0 top-6 h-[15rem] transition duration-300 group-hover:-translate-y-1 motion-reduce:transition-none motion-reduce:group-hover:translate-y-0" />
        </>
      }
    />
  )
}

/** A module that is a tool: its icon, what it is and a way in. */
function ToolCard({ info, onOpen }: { info: ModuleInfo; onOpen: () => void }) {
  const text = MODULE_TEXT[info.id as ModuleKey]
  const Icon = MODULE_ICON[info.id as ModuleKey]
  return (
    <li className={`${CARD} flex gap-4 p-5 hover:bg-[var(--color-surface-2)]`}>
      <span aria-hidden="true" className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[var(--color-accent)]/15 text-[var(--color-accent)]">
        <Icon />
      </span>
      <div className="flex min-w-0 flex-1 flex-col gap-1.5">
        <h2 className="text-base font-semibold text-white">{t(text.title)}</h2>
        <p className="text-sm leading-relaxed text-neutral-400">{t(text.description)}</p>
        <NotReady info={info} />
        <button type="button" className="mt-auto self-start rounded pt-2 text-sm font-semibold text-[var(--color-accent)] after:absolute after:inset-0 after:content-[''] group-hover:underline" onClick={onOpen}>
          {t(text.action)}
        </button>
      </div>
    </li>
  )
}

/** The modules container is not there (any more): back to the main page. */
function Gone({ go, homeRoute }: { go: Navigate; homeRoute: Route }) {
  useEffect(() => {
    go(homeRoute, { replace: true })
  }, [go, homeRoute])
  return null
}
