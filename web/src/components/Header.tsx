import { useEffect, useRef, useState, type ReactElement, type ReactNode, type RefObject } from 'react'
import type { Section, Session } from '../core'
import { AnimeIcon, BookIcon, CloseIcon, FilmIcon, HomeIcon, LiveTvIcon, LogoMark, ModulesIcon, MusicIcon, MusicVideoIcon, SearchIcon, SignOutIcon, TvIcon, Wordmark } from './icons'
import { t, tr } from '../i18n'
import { useAppearance, type NavStyle } from '../platform/web/appearance'
import { addRecentSearch, clearRecentSearches, readRecentSearches } from '../platform/web/recentSearches'
import { useLanguage } from './useLanguage'
import { PROFILES_CHANGED, switchAccount } from '../platform/web/profileEvents'
import { readProfiles } from '../platform/web/profiles'

const SEARCH_DELAY_MS = 300

/**
 * Search box. Typing updates the results after a short pause (and immediately on Enter); the text
 * follows the route, so the browser Back button also restores or clears it. Press "/" to focus.
 */
function SearchBox({ query, onSearch }: { query: string; onSearch: (text: string) => void }) {
  const [text, setText] = useState(query)
  const input = useRef<HTMLInputElement>(null)
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null)
  const lastSent = useRef(query)
  const [sent, setSent] = useState(query)
  const [seenQuery, setSeenQuery] = useState(query)
  // What you searched for before, offered while the box is empty and has the focus.
  const [focused, setFocused] = useState(false)
  const [recents, setRecents] = useState<string[]>([])

  // Handlers (timers, key presses) read the latest sent value from a ref.
  useEffect(() => {
    lastSent.current = sent
  }, [sent])

  // Follow external changes (Back/Forward, clearing from elsewhere) but never overwrite what the
  // user is typing: our own searches come back as `query === sent`.
  if (query !== seenQuery) {
    setSeenQuery(query)
    if (query !== sent) {
      setSent(query)
      setText(query)
    }
  }

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null
      const typing = target && (['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName) || target.isContentEditable)
      if (e.key === '/' && !typing && !e.metaKey && !e.ctrlKey) {
        e.preventDefault()
        input.current?.focus()
      }
    }
    window.addEventListener('keydown', onKey)
    return () => {
      window.removeEventListener('keydown', onKey)
      if (timer.current) clearTimeout(timer.current)
    }
  }, [])

  const send = (value: string) => {
    if (timer.current) clearTimeout(timer.current)
    if (value.trim() === lastSent.current.trim()) return
    lastSent.current = value
    setSent(value)
    onSearch(value)
  }

  return (
    <form
      role="search"
      className="group/search relative min-w-0 flex-1 transition-[width] duration-300 max-md:sm:max-w-xs md:w-44 md:flex-none md:focus-within:w-64 lg:w-52 lg:focus-within:w-72"
      onSubmit={(e) => {
        e.preventDefault()
        if (text.trim()) setRecents(addRecentSearch(text))
        send(text)
      }}
      onFocus={() => {
        setRecents(readRecentSearches())
        setFocused(true)
      }}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setFocused(false)
      }}
    >
      <label htmlFor="search" className="sr-only">
        {t('Search')}
      </label>
      <span className="pointer-events-none absolute left-3.5 top-1/2 z-10 -translate-y-1/2 text-neutral-400 transition group-focus-within/search:text-[var(--color-accent)]">
        <SearchIcon />
      </span>
      <input
        ref={input}
        id="search"
        type="search"
        className="field text-ellipsis rounded-full bg-black/40 py-2 pl-10 pr-12 backdrop-blur-md pointer-coarse:py-3"
        placeholder={t('Search movies, shows, music')}
        autoComplete="off"
        value={text}
        onChange={(e) => {
          const value = e.target.value
          setText(value)
          if (timer.current) clearTimeout(timer.current)
          timer.current = setTimeout(() => send(value), value.trim() ? SEARCH_DELAY_MS : 0)
        }}
        onKeyDown={(e) => {
          if (e.key === 'Escape') {
            setText('')
            send('')
            input.current?.blur()
          }
        }}
      />
      {!text && (
        <kbd
          aria-hidden="true"
          className="pointer-events-none absolute right-3 top-1/2 hidden -translate-y-1/2 rounded-md border border-white/15 px-1.5 text-[11px] leading-5 text-neutral-500 group-focus-within/search:hidden sm:block"
        >
          /
        </kbd>
      )}
      {focused && !text && recents.length > 0 && (
        <div className="absolute inset-x-0 top-full z-40 mt-2 overflow-hidden rounded-2xl border border-white/10 bg-[var(--color-surface-2)]/95 p-1.5 shadow-[0_18px_50px_-10px_rgba(0,0,0,0.85)] backdrop-blur-xl sm:min-w-72">
          <div className="flex items-center justify-between px-2.5 py-1">
            <span className="text-xs font-medium uppercase tracking-wider text-neutral-500">{t('Recent searches')}</span>
            <button type="button" className="rounded px-1 text-xs text-neutral-400 hover:text-white" onClick={() => setRecents(clearRecentSearches())}>
              {t('Clear')}
            </button>
          </div>
          <ul>
            {recents.map((recent) => (
              <li key={recent}>
                <button
                  type="button"
                  className="flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-left text-sm text-neutral-100 transition hover:bg-white/10 focus-visible:bg-white/10 pointer-coarse:py-3"
                  onClick={() => {
                    setText(recent)
                    setRecents(addRecentSearch(recent))
                    send(recent)
                    input.current?.blur()
                    setFocused(false)
                  }}
                >
                  <span aria-hidden="true" className="text-neutral-500">
                    <SearchIcon />
                  </span>
                  <span className="truncate">{recent}</span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
      {text && (
        <button
          type="button"
          aria-label={t('Clear search')}
          className="absolute right-2 top-1/2 -translate-y-1/2 rounded-full p-1 text-neutral-400 hover:bg-white/10 hover:text-white"
          onClick={() => {
            setText('')
            send('')
            input.current?.focus()
          }}
        >
          <CloseIcon />
        </button>
      )}
    </form>
  )
}

/** The main page, or one of the sections. */
export type NavTab = 'home' | Section | 'modules'

export const TAB_LABELS: Record<NavTab, string> = {
  home: tr('Home'),
  movies: tr('Movies'),
  series: tr('Series'),
  anime: tr('Anime'),
  musicvideos: tr('Music videos'),
  books: tr('Books'),
  livetv: tr('Live TV'),
  music: tr('Music'),
  modules: tr('Modules'),
}

const TAB_ICONS: Record<NavTab, () => ReactElement> = {
  home: HomeIcon,
  movies: FilmIcon,
  series: TvIcon,
  anime: AnimeIcon,
  musicvideos: MusicVideoIcon,
  books: BookIcon,
  livetv: LiveTvIcon,
  music: MusicIcon,
  modules: ModulesIcon,
}

/**
 * Whether the names of the buttons fit. Looks at the bar (a row that must not wrap): when the names do not fit, the pictures are
 * kept and the names go (that is `tight`); when even that does not fit, or the names alone are too wide, the bar scrolls
 * (`overflowing`). The width with the names is remembered while they are hidden, so they come back once there is room again.
 */
function useFit(bar: RefObject<HTMLElement | null>, active: boolean) {
  const [fit, setFit] = useState({ tight: false, overflowing: false })
  useEffect(() => {
    const el = bar.current
    if (!el || typeof ResizeObserver === 'undefined') return
    let full = 0
    let tight = false
    const measure = () => {
      if (!tight) full = el.scrollWidth
      const nextTight = active && full > el.clientWidth + 1
      const overflowing = el.scrollWidth > el.clientWidth + 1
      tight = nextTight
      setFit((now) => (now.tight === nextTight && now.overflowing === overflowing ? now : { tight: nextTight, overflowing }))
    }
    const observer = new ResizeObserver(measure)
    observer.observe(el)
    return () => observer.disconnect()
  }, [bar, active])
  return fit
}

/** A mask that fades the end of a bar that scrolls, so it is clear there is more. */
const FADE_END = '[mask-image:linear-gradient(to_right,black_calc(100%-2.5rem),transparent)]'

/** Brings the current button into view when the bar scrolls. */
function useShowCurrent(bar: RefObject<HTMLElement | null>, current: NavTab | null) {
  useEffect(() => {
    const target = bar.current?.querySelector('[aria-current="page"]')
    if (target && typeof target.scrollIntoView === 'function') target.scrollIntoView({ inline: 'nearest', block: 'nearest' })
  }, [bar, current])
}

function Tabs({
  sections,
  current,
  onSelect,
  className,
  style,
}: {
  sections: NavTab[]
  current: NavTab | null
  onSelect: (tab: NavTab) => void
  className: string
  style: NavStyle
}) {
  const bar = useRef<HTMLElement>(null)
  const { tight, overflowing } = useFit(bar, style === 'full')
  useShowCurrent(bar, current)
  const showName = style === 'text' || (style === 'full' && !tight)
  const showIcon = style !== 'text'
  return (
    <nav
      ref={bar}
      aria-label={t('Sections')}
      className={`no-scrollbar min-w-0 flex-1 items-center gap-0.5 overflow-x-auto ${overflowing ? FADE_END : ''} ${className}`}
    >
      {sections.map((section) => {
        const Pic = TAB_ICONS[section]
        const label = t(TAB_LABELS[section])
        return (
          <button
            key={section}
            type="button"
            aria-label={label}
            title={showName ? undefined : label}
            aria-current={section === current ? 'page' : undefined}
            onClick={() => onSelect(section)}
            className={`relative flex shrink-0 items-center gap-2 whitespace-nowrap rounded-full py-1.5 text-sm font-medium transition pointer-coarse:py-3 ${
              showName ? 'px-3' : 'px-3.5'
            } ${section === current ? 'text-white' : 'text-neutral-400 hover:text-white'}`}
          >
            {showIcon && <Pic />}
            {showName && <span>{label}</span>}
            {section === current && (
              <span
                aria-hidden="true"
                className="absolute inset-x-3 -bottom-px h-0.5 rounded-full bg-[var(--color-accent)]"
              />
            )}
          </button>
        )
      })}
    </nav>
  )
}

/**
 * Home / Movies / Series / Anime / Music videos / Books / Live TV / Music. Only sections that have a library are offered, and nothing is
 * shown if there is just one. What the buttons show (the picture, the name or both) is Settings → Appearance → Menu buttons; with both,
 * the names make way for the pictures when there is not room for them.
 */
export function SectionTabs({
  sections,
  current,
  onSelect,
  className = '',
}: {
  sections: NavTab[]
  current: NavTab | null
  onSelect: (tab: NavTab) => void
  className?: string
}) {
  const { nav } = useAppearance()
  const language = useLanguage()
  if (sections.length < 2) return null
  // The measure starts over when what is measured changes.
  return <Tabs key={`${nav}:${language}:${sections.join()}`} sections={sections} current={current} onSelect={onSelect} className={className} style={nav} />
}

function BottomTabs({
  sections,
  current,
  onSelect,
  style,
}: {
  sections: NavTab[]
  current: NavTab | null
  onSelect: (tab: NavTab) => void
  style: NavStyle
}) {
  const bar = useRef<HTMLElement>(null)
  const { tight, overflowing } = useFit(bar, style === 'full')
  useShowCurrent(bar, current)
  const showName = style === 'text' || (style === 'full' && !tight)
  const showIcon = style !== 'text'
  return (
    <nav
      ref={bar}
      aria-label={t('Sections')}
      className={`no-scrollbar fixed inset-x-0 bottom-0 z-40 flex overflow-x-auto border-t border-white/10 bg-[var(--color-bg)]/90 pb-[var(--safe-bottom)] pl-[var(--safe-x)] pr-[var(--safe-x)] backdrop-blur-xl md:hidden ${
        overflowing ? FADE_END : ''
      }`}
    >
      {sections.map((section) => {
        const Pic = TAB_ICONS[section]
        const active = section === current
        const label = t(TAB_LABELS[section])
        return (
          <button
            key={section}
            type="button"
            aria-label={label}
            title={showName ? undefined : label}
            aria-current={active ? 'page' : undefined}
            onClick={() => onSelect(section)}
            className={`relative flex h-14 shrink-0 flex-auto flex-col items-center justify-center gap-0.5 whitespace-nowrap px-3 font-medium transition ${
              showIcon ? 'text-[11px]' : 'text-sm'
            } ${active ? 'text-[var(--color-accent)]' : 'text-neutral-400 active:text-white'}`}
          >
            {active && <span aria-hidden="true" className="absolute inset-x-4 top-0 h-0.5 rounded-full bg-[var(--color-accent)]" />}
            {showIcon && <Pic />}
            {showName && <span>{label}</span>}
          </button>
        )
      })}
    </nav>
  )
}

/**
 * The same sections as a bar at the bottom of a phone, where a thumb reaches. It takes the room of the second header row the
 * tabs used to have there; `--nav-h` (index.css) tells the pages and the floating bars how much room it needs.
 */
export function BottomNav({ sections, current, onSelect }: { sections: NavTab[]; current: NavTab | null; onSelect: (tab: NavTab) => void }) {
  const { nav } = useAppearance()
  const language = useLanguage()
  if (sections.length < 2) return null
  return <BottomTabs key={`${nav}:${language}:${sections.join()}`} sections={sections} current={current} onSelect={onSelect} style={nav} />
}

export function Header({
  session,
  query,
  sections,
  current,
  onSection,
  onSearch,
  onHome,
  onSettings,
  onSignOut,
  kids = false,
  together,
}: {
  session: Session
  query: string
  /** Tabs to offer (Home plus the sections that have a library); hidden unless there are at least two. */
  sections: NavTab[]
  /** The tab being viewed (null on search results and other pages). */
  current: NavTab | null
  onSection: (tab: NavTab) => void
  onSearch: (text: string) => void
  onHome: () => void
  onSettings: () => void
  onSignOut: () => void
  /** Kids mode is on: the round button leaves it (with the PIN) instead of opening Settings, and there is no Sign out. */
  kids?: boolean
  /** The button for watching together (the page decides when it is offered). */
  together?: ReactNode
}) {
  // Transparent over the hero at the top of the page, frosted black once you scroll.
  const [scrolled, setScrolled] = useState(() => window.scrollY > 12)
  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 12)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  // With two or more accounts kept on this browser, the header offers going to another one.
  const [several, setSeveral] = useState(() => readProfiles().profiles.length > 1)
  useEffect(() => {
    const reread = () => setSeveral(readProfiles().profiles.length > 1)
    window.addEventListener(PROFILES_CHANGED, reread)
    return () => window.removeEventListener(PROFILES_CHANGED, reread)
  }, [])

  const initial = (session.userName.trim()[0] ?? '?').toUpperCase()

  return (
    <header
      className={`fixed inset-x-0 top-0 z-30 border-b pt-[var(--safe-top)] transition-colors duration-300 before:pointer-events-none before:absolute before:inset-x-0 before:top-0 before:-z-10 before:h-28 before:bg-gradient-to-b before:from-[var(--color-bg)]/85 before:to-transparent before:transition-opacity before:duration-300 ${
        scrolled
          ? 'border-white/[.07] bg-[var(--color-bg)]/75 backdrop-blur-xl before:opacity-0'
          : 'border-transparent bg-transparent before:opacity-100'
      }`}
    >
      <div className="gutter-x flex h-16 items-center gap-3 sm:gap-5">
        <button
          type="button"
          onClick={onHome}
          className="group flex shrink-0 items-center gap-2.5 rounded-lg py-1 pr-1 text-base font-semibold tracking-tight pointer-coarse:min-h-11 pointer-coarse:min-w-11"
        >
          <span className="transition group-hover:scale-105">
            <LogoMark size={36} />
          </span>
          <span className="hidden sm:inline">
            <Wordmark height={20} />
          </span>
          <span className="sr-only sm:hidden">{t('Jellyflix, home')}</span>
        </button>
        <SectionTabs sections={sections} current={current} onSelect={onSection} className="hidden md:flex" />
        <SearchBox query={query} onSearch={onSearch} />
        <div className="flex shrink-0 items-center gap-2 max-md:ml-auto sm:gap-3">
          <div className="hidden min-w-0 text-right text-xs leading-tight 2xl:block">
            <p className="max-w-40 truncate font-medium text-neutral-100">{session.userName}</p>
            <p className="max-w-40 truncate text-neutral-500">{session.serverName}</p>
          </div>
          {together}
          <button
            type="button"
            onClick={onSettings}
            aria-label={kids ? t('Leave Kids mode') : t('Settings')}
            title={kids ? t('Leave Kids mode') : t('Settings')}
            className="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-[var(--color-accent)] to-[var(--color-accent-deep)] text-sm font-semibold text-[var(--color-accent-ink)] ring-1 ring-white/20 transition hover:scale-105 pointer-coarse:h-11 pointer-coarse:w-11"
          >
            <span aria-hidden="true">{initial}</span>
          </button>
          {/* On a phone the search box needs the room; signing out is in Settings (the round button). */}
          {!kids && several && (
            <button type="button" className="btn-ghost max-lg:hidden" onClick={switchAccount}>
              {t('Switch account')}
            </button>
          )}
          {!kids && (
            <button type="button" className="btn-ghost px-2.5 py-2.5 text-neutral-400 max-lg:hidden" aria-label={t('Sign out')} title={t('Sign out')} onClick={onSignOut}>
              <SignOutIcon />
            </button>
          )}
        </div>
      </div>
    </header>
  )
}
