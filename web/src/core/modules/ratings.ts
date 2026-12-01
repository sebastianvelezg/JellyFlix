import type { RatingSource, Ratings, SeerrMediaType } from './contract'
import type { ModulesClient } from './client'

export const getRatings = (client: ModulesClient, type: SeerrMediaType, tmdbId: number) => client.get<Ratings>(`/v1/ratings/${type}/${tmdbId}`)

/** The sites' names (brand names: the same in every language), in the order they are shown. */
export const RATING_LABELS: Readonly<Record<RatingSource, string>> = {
  imdb: 'IMDb',
  rottenTomatoes: 'Rotten Tomatoes',
  metacritic: 'Metacritic',
  letterboxd: 'Letterboxd',
  trakt: 'Trakt',
  tmdb: 'TMDb',
}

const ORDER: readonly RatingSource[] = ['imdb', 'rottenTomatoes', 'metacritic', 'letterboxd', 'trakt', 'tmdb']

/** Sorted the way they are shown, and only the ones that are sensible. */
export function sortRatings(ratings: Ratings['ratings']): Ratings['ratings'] {
  return ratings.filter((r) => ORDER.includes(r.source) && r.score >= 1 && r.score <= 100).sort((a, b) => ORDER.indexOf(a.source) - ORDER.indexOf(b.source))
}
