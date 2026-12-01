import type { ModulesClient } from './client'
import type { HealthCheckId, LibraryHealth, LibraryHealthPending } from './contract'

/** The scan of the library: the result, or `{ scanning: true }` while it is being made (ask again a few seconds later). */
export const getLibraryHealth = (client: ModulesClient, language: string) => client.get<LibraryHealth | LibraryHealthPending>(`/v1/library-health?language=${encodeURIComponent(language)}`)

/** How long to wait between two asks while a scan runs. */
export const HEALTH_POLL_MS = 3000

export const isScanning = (answer: LibraryHealth | LibraryHealthPending): answer is LibraryHealthPending => 'scanning' in answer

/** The checks in the order they are shown. */
export const HEALTH_ORDER: readonly HealthCheckId[] = ['noPoster', 'noSubtitles', 'duplicates', 'missingEpisodes', 'likelyConverted']
