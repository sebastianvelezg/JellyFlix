import { SLOW_REQUEST_TIMEOUT_MS, type ModulesClient } from './client'
import type { Wrapped } from './contract'

export type WrappedScope = 'me' | 'household'

/** `period` is a year ("2026") or a month ("2026-11"). Reading a long history can take a while. */
export const getWrapped = (client: ModulesClient, period: string, scope: WrappedScope) =>
  client.get<Wrapped>(`/v1/wrapped?period=${encodeURIComponent(period)}&scope=${scope}`, SLOW_REQUEST_TIMEOUT_MS)

/** "2026-11", or "2026" for a whole year (month 0). */
export const wrappedPeriod = (year: number, month: number): string => (month >= 1 && month <= 12 ? `${year}-${String(month).padStart(2, '0')}` : String(year))

/** The years offered: this one and the three before. */
export const wrappedYears = (now: Date = new Date()): number[] => [0, 1, 2, 3].map((back) => now.getFullYear() - back)

/** Whether there is anything to show for the period. */
export const hasWrapped = (w: Wrapped): boolean => w.movies + w.episodes > 0

/** The picture to share, as lines of text (the words come from the screen, so they are in the language of the app). */
export interface CardLine {
  text: string
  /** "title" is the big line, "number" a big figure, "text" a normal line. */
  style: 'title' | 'number' | 'text'
}
