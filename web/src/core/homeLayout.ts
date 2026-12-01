/**
 * Which rows the home page shows, and in what order. The banner at the top always stays on top (it can be turned off); every row
 * below it can be hidden and moved. Rows that need a kind of library the account does not have are left out by the page itself,
 * whatever is chosen here.
 */

export const HOME_ROW_IDS = ['discover', 'continue', 'nextUp', 'upcoming', 'nowOnTv', 'newSinceVisit', 'watchLater', 'because', 'latestMovies', 'collections', 'pinned', 'playlists', 'newSeries', 'newAnime', 'newMusicVideos', 'newBooks', 'music'] as const
export type HomeRowId = (typeof HOME_ROW_IDS)[number]

/** English names (the interface translates them). */
export const HOME_ROW_LABEL: Record<HomeRowId, string> = {
  discover: 'Discover',
  continue: 'Continue watching',
  nextUp: 'Next up',
  upcoming: 'Coming up',
  nowOnTv: 'Now on Retro TV',
  newSinceVisit: 'New since your last visit',
  watchLater: 'Watch later',
  because: 'Because you watched',
  latestMovies: 'Latest movies',
  collections: 'Collections',
  pinned: 'Pinned collections',
  playlists: 'Your playlists',
  newSeries: 'New series',
  newAnime: 'New anime',
  newMusicVideos: 'New music videos',
  newBooks: 'New books',
  music: 'Music',
}

export interface HomeLayout {
  /** The big featured banner at the top. */
  banner: boolean
  /** Every row, in the order they appear. */
  order: HomeRowId[]
  /** The rows that are turned off. */
  hidden: HomeRowId[]
  /** "Continue watching" and "Next up" as one row: what is half-watched first, then the next episodes. The "Next up" row is then not drawn. */
  mergeContinue: boolean
  /** The collections pinned to the home page (their ids): each is a row of its own, where the "Pinned collections" row is. */
  pinned: string[]
}

/** How many collections can be pinned: each is a row, and the page has to stay light. */
export const MAX_PINNED_COLLECTIONS = 6

export const DEFAULT_HOME_LAYOUT: HomeLayout = { banner: true, order: [...HOME_ROW_IDS], hidden: [], mergeContinue: false, pinned: [] }

/** An item id as Jellyfin writes it (letters, digits, dashes). Anything else is not kept: it will be put in a request. */
const isItemId = (value: unknown): value is string => typeof value === 'string' && /^[A-Za-z0-9_-]{4,64}$/.test(value)

const isRowId = (value: unknown): value is HomeRowId => typeof value === 'string' && (HOME_ROW_IDS as readonly string[]).includes(value)

/**
 * Cleans up whatever was saved: unknown and repeated rows are dropped, rows the saved copy has never heard of (added in a later
 * version) are appended after the ones it knows, and nothing else changes.
 */
export function sanitizeHomeLayout(value: unknown): HomeLayout {
  const saved = (value && typeof value === 'object' ? value : {}) as Partial<Record<keyof HomeLayout, unknown>>
  const order: HomeRowId[] = []
  for (const id of Array.isArray(saved.order) ? saved.order : []) if (isRowId(id) && !order.includes(id)) order.push(id)
  for (const id of HOME_ROW_IDS) if (!order.includes(id)) order.push(id)
  const hidden = [...new Set((Array.isArray(saved.hidden) ? saved.hidden : []).filter(isRowId))]
  const pinned = [...new Set((Array.isArray(saved.pinned) ? saved.pinned : []).filter(isItemId))].slice(0, MAX_PINNED_COLLECTIONS)
  return { banner: saved.banner !== false, order, hidden, mergeContinue: saved.mergeContinue === true, pinned }
}

/** The rows to draw, in order. */
export function visibleRows(layout: HomeLayout): HomeRowId[] {
  return layout.order.filter((id) => !layout.hidden.includes(id))
}

export function isRowVisible(layout: HomeLayout, id: HomeRowId): boolean {
  return !layout.hidden.includes(id)
}

export function toggleRow(layout: HomeLayout, id: HomeRowId): HomeLayout {
  return { ...layout, hidden: layout.hidden.includes(id) ? layout.hidden.filter((h) => h !== id) : [...layout.hidden, id] }
}

/** Moves a row one place up (-1) or down (+1); a row at the end stays where it is. */
export function moveRow(layout: HomeLayout, id: HomeRowId, direction: -1 | 1): HomeLayout {
  const from = layout.order.indexOf(id)
  const to = from + direction
  if (from < 0 || to < 0 || to >= layout.order.length) return layout
  const order = [...layout.order]
  ;[order[from], order[to]] = [order[to] as HomeRowId, order[from] as HomeRowId]
  return { ...layout, order }
}

export function isPinned(layout: HomeLayout, collectionId: string): boolean {
  return layout.pinned.includes(collectionId)
}

/** Pins a collection to the home page, or takes it off. A collection past the limit is not pinned (the page says so). */
export function togglePinned(layout: HomeLayout, collectionId: string): HomeLayout {
  if (isPinned(layout, collectionId)) return { ...layout, pinned: layout.pinned.filter((id) => id !== collectionId) }
  if (!isItemId(collectionId) || layout.pinned.length >= MAX_PINNED_COLLECTIONS) return layout
  return { ...layout, pinned: [...layout.pinned, collectionId] }
}

export function isDefaultHomeLayout(layout: HomeLayout): boolean {
  return layout.banner && layout.hidden.length === 0 && !layout.mergeContinue && layout.pinned.length === 0 && layout.order.every((id, i) => id === HOME_ROW_IDS[i])
}
