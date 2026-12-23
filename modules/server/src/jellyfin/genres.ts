import type { AuthUser } from '../http/router.ts'
import type { JellyfinClient } from './client.ts'

/**
 * The genres of the films and series a person can see, in order. Jellyfin does not answer the same on every version: some give the genres
 * only from /Genres, others (12.2) only from the query filters, and without a library the filters can be empty (seen on 12.4). Both are
 * asked and joined; it only fails when both do.
 */
export async function genreNames(jellyfin: JellyfinClient, user: AuthUser): Promise<string[]> {
  const ask = { userId: user.id, includeItemTypes: ['Movie', 'Series'] }
  const [list, filters] = await Promise.allSettled([
    jellyfin.get<{ Items?: Array<{ Name?: string }> }>('/Genres', user.token, ask),
    jellyfin.get<{ Genres?: string[] }>('/Items/Filters', user.token, ask),
  ])
  if (list.status === 'rejected' && filters.status === 'rejected') throw list.reason
  const names = new Set<string>()
  if (list.status === 'fulfilled') for (const g of list.value.Items ?? []) if (g.Name) names.add(g.Name)
  if (filters.status === 'fulfilled') for (const g of filters.value.Genres ?? []) if (g) names.add(g)
  return [...names].sort((a, b) => a.localeCompare(b))
}
